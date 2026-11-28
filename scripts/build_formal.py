#!/usr/bin/env python3
"""Build a formally signed Haoke release APK for Zham without storing secrets in source.

Reads nonsecret signing metadata from:
  %LOCALAPPDATA%/Haoke/AndroidSigning/zham-release/signing-identity.json
and resolves the protected password only in memory for the Gradle child process.
On Windows paths containing non-ASCII characters, temporarily maps an ASCII drive
with `subst` so Gradle TestWorker runs cleanly.
"""
from __future__ import annotations

import base64
import ctypes
from ctypes import wintypes
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import string
import subprocess
import sys


def _dpapi_unprotect(data: bytes) -> bytes:
    if os.name != "nt":
        raise RuntimeError("Windows DPAPI is only available on Windows; set ZHAM_KEYSTORE_* env vars directly.")

    class Blob(ctypes.Structure):
        _fields_ = [("size", wintypes.DWORD), ("data", ctypes.POINTER(ctypes.c_ubyte))]

    crypt = ctypes.WinDLL("crypt32", use_last_error=True)
    kernel = ctypes.WinDLL("kernel32", use_last_error=True)
    kernel.LocalFree.argtypes = [ctypes.c_void_p]
    kernel.LocalFree.restype = ctypes.c_void_p
    fn = crypt.CryptUnprotectData
    fn.restype = wintypes.BOOL
    fn.argtypes = [
        ctypes.POINTER(Blob), ctypes.c_void_p, ctypes.POINTER(Blob),
        ctypes.c_void_p, ctypes.c_void_p, wintypes.DWORD, ctypes.POINTER(Blob),
    ]
    buf = (ctypes.c_ubyte * len(data)).from_buffer_copy(data)
    src, dst = Blob(len(data), buf), Blob()
    if not fn(ctypes.byref(src), None, None, None, None, 1, ctypes.byref(dst)):
        raise RuntimeError("DPAPI CryptUnprotectData failed; run as the original Windows user.")
    try:
        return ctypes.string_at(dst.data, dst.size)
    finally:
        kernel.LocalFree(dst.data)


def _unseal_dpapi_json(path: Path) -> dict:
    raw = _dpapi_unprotect(base64.b64decode(path.read_bytes(), validate=True))
    obj = json.loads(raw.decode("utf-8"))
    if not isinstance(obj, dict):
        raise RuntimeError("Invalid protected credential payload")
    return obj


def _verify_cert_sha256(keystore: Path, alias: str, store_pass: str) -> str:
    env = os.environ.copy()
    env["ZHAM_CERT_CHECK_PASS"] = store_pass
    try:
        r = subprocess.run(
            ["keytool", "-exportcert", "-keystore", str(keystore), "-alias", alias,
             "-storepass:env", "ZHAM_CERT_CHECK_PASS"],
            env=env, capture_output=True, timeout=30,
        )
    finally:
        env.pop("ZHAM_CERT_CHECK_PASS", None)
    if r.returncode != 0 or not r.stdout:
        raise RuntimeError(f"keytool -exportcert failed (rc={r.returncode})")
    return hashlib.sha256(r.stdout).hexdigest().lower()


def _pick_free_drive() -> str:
    for letter in reversed(string.ascii_uppercase):
        if letter in {"A", "B", "C", "D"}:
            continue
        if not Path(f"{letter}:\\").exists():
            return f"{letter}:"
    raise RuntimeError("No free Windows drive letter available for subst")


def main() -> int:
    repo_root = Path(__file__).resolve().parents[1]
    local_appdata = os.environ.get("LOCALAPPDATA")
    if not local_appdata:
        raise RuntimeError("LOCALAPPDATA is not set")

    identity_dir = Path(local_appdata) / "Haoke" / "AndroidSigning" / "zham-release"
    meta_path = identity_dir / "signing-identity.json"
    if not meta_path.is_file():
        raise RuntimeError(f"Signing identity metadata missing: {meta_path}")

    meta = json.loads(meta_path.read_text(encoding="utf-8-sig"))
    keystore_path = identity_dir / meta["keystoreFile"]
    alias = meta["alias"]
    expected_fp = meta["certificateSha256"].lower()
    creds_ref = Path(os.path.expandvars(meta["credentialsRef"]))

    if not keystore_path.is_file():
        raise RuntimeError(f"Keystore missing: {keystore_path}")
    if not creds_ref.is_file():
        raise RuntimeError(f"Protected credential store missing: {creds_ref}")

    secret = _unseal_dpapi_json(creds_ref)
    drive = None
    env = os.environ.copy()
    try:
        store_pass = secret["store_pass"]
        key_pass = secret["key_pass"]

        actual_fp = _verify_cert_sha256(keystore_path, alias, store_pass)
        if actual_fp != expected_fp:
            raise RuntimeError(f"Certificate SHA-256 mismatch: expected {expected_fp}, got {actual_fp}")
        print(f"SIGNING_IDENTITY_VERIFIED={actual_fp}")

        env["ZHAM_KEYSTORE_FILE"] = str(keystore_path)
        env["ZHAM_KEYSTORE_PASSWORD"] = store_pass
        env["ZHAM_KEY_ALIAS"] = alias
        env["ZHAM_KEY_PASSWORD"] = key_pass

        work_dir = repo_root
        if os.name == "nt" and not str(repo_root).isascii():
            drive = _pick_free_drive()
            r_sub = subprocess.run(["subst", drive, str(repo_root)], capture_output=True, timeout=15)
            if r_sub.returncode != 0:
                raise RuntimeError(f"subst {drive} failed (rc={r_sub.returncode})")
            work_dir = Path(f"{drive}\\")
            print(f"ASCII_WORK_DIR={work_dir}")

        gradlew = str(work_dir / ("gradlew.bat" if os.name == "nt" else "gradlew"))
        tasks = [":app:testDebugUnitTest", ":app:testReleaseUnitTest", ":app:assembleRelease", ":app:lintRelease"]
        cmd = [gradlew, "--no-daemon", *tasks]
        print("RUNNING_GRADLE:", " ".join(tasks))
        proc = subprocess.run(cmd, cwd=str(work_dir), env=env)
        if proc.returncode != 0:
            return proc.returncode

        apk_src = repo_root / "app" / "build" / "outputs" / "apk" / "release" / "app-release.apk"
        if not apk_src.is_file():
            raise RuntimeError(f"Expected release APK not found: {apk_src}")

        gradle_kts = (repo_root / "app" / "build.gradle.kts").read_text(encoding="utf-8")
        m_ver = re.search(r'versionName\s*=\s*"([^"]+)"', gradle_kts)
        if not m_ver:
            raise RuntimeError("Could not parse versionName from app/build.gradle.kts")
        version_name = m_ver.group(1)

        out_apk = repo_root.parent / f"极简世界时钟_{version_name}_正式版.apk"
        shutil.copy2(apk_src, out_apk)
        digest = hashlib.sha256(out_apk.read_bytes()).hexdigest()
        print(f"FORMAL_APK={out_apk}")
        print(f"FORMAL_APK_BYTES={out_apk.stat().st_size}")
        print(f"FORMAL_APK_SHA256={digest}")
        return 0
    finally:
        for k in ("ZHAM_KEYSTORE_FILE", "ZHAM_KEYSTORE_PASSWORD", "ZHAM_KEY_ALIAS", "ZHAM_KEY_PASSWORD"):
            env.pop(k, None)
        secret.clear()
        if drive:
            subprocess.run(["subst", drive, "/D"], capture_output=True, timeout=15)


if __name__ == "__main__":
    sys.exit(main())
