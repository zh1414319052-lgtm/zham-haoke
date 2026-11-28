#!/usr/bin/env python3
"""Generate all Android Adaptive, Monochrome, Fastlane, and Website icon assets
for Zham Haoke Optimized Edition (Option 1: Braun Ivory Minimalist Meridian Globe).

Uses 4x supersampling (4096x4096 -> target sizes with Lanczos downsampling) for
razor-sharp vector-grade anti-aliasing across every Android density and 512x512 web icon.
"""
from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

S = 4096

DENSITIES: dict[str, int] = {
    "mdpi": 108,
    "hdpi": 162,
    "xhdpi": 216,
    "xxhdpi": 324,
    "xxxhdpi": 432,
}


def linear_gradient(size: int, c_tl: tuple[int, int, int], c_br: tuple[int, int, int]) -> Image.Image:
    g = 256
    img = Image.new("RGB", (g, g))
    px = img.load()
    for y in range(g):
        for x in range(g):
            t = (x + y) / (2 * (g - 1))
            px[x, y] = tuple(round(c_tl[k] + (c_br[k] - c_tl[k]) * t) for k in range(3))
    return img.resize((size, size), Image.Resampling.BICUBIC).convert("RGBA")


def draw_capsule(draw: ImageDraw.ImageDraw, x1: float, y1: float, x2: float, y2: float, width: float, fill) -> None:
    draw.line([(x1, y1), (x2, y2)], fill=fill, width=int(round(width)))
    r = width / 2.0
    draw.ellipse([x1 - r, y1 - r, x1 + r, y1 + r], fill=fill)
    draw.ellipse([x2 - r, y2 - r, x2 + r, y2 + r], fill=fill)


def draw_hand(draw: ImageDraw.ImageDraw, cx: float, cy: float, angle_deg: float, length: float, width: float, fill) -> None:
    rad = math.radians(angle_deg - 90.0)
    x2 = cx + math.cos(rad) * length
    y2 = cy + math.sin(rad) * length
    draw_capsule(draw, cx, cy, x2, y2, width, fill)


def draw_clean_clipped_globe(
    cx: float,
    cy: float,
    radius: int,
    stroke_w: int,
    color: tuple[int, int, int, int],
    lat_angles: tuple[int, ...] = (-38, 0, 38),
    lon_scales: tuple[float, ...] = (0.0, 0.49),
) -> Image.Image:
    raw = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(raw)
    for lat in lat_angles:
        if lat == 0:
            d.line([(cx - radius, cy), (cx + radius, cy)], fill=color, width=stroke_w)
        else:
            sign = 1 if lat > 0 else -1
            y_edge = cy + sign * radius * math.sin(math.radians(abs(lat)))
            x_half = radius * 1.15
            chord = radius * math.cos(math.radians(abs(lat)))
            sag = sign * radius * 0.13
            pts = []
            for i in range(129):
                u = -1.0 + 2.0 * i / 128.0
                px = cx + u * x_half
                py = y_edge + sag * (1.0 - ((px - cx) / chord) ** 2)
                pts.append((px, py))
            d.line(pts, fill=color, width=stroke_w, joint="curve")
    for sc in lon_scales:
        if sc == 0.0:
            d.line([(cx, cy - radius), (cx, cy + radius)], fill=color, width=stroke_w)
        else:
            rx = radius * sc
            d.ellipse([cx - rx, cy - radius, cx + rx, cy + radius], outline=color, width=stroke_w)

    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=255)
    clipped = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    clipped.paste(raw, (0, 0), mask)
    ImageDraw.Draw(clipped).ellipse([cx - radius, cy - radius, cx + radius, cy + radius], outline=color, width=stroke_w)
    return clipped


def make_shadow(fg_rgba: Image.Image, offset: tuple[int, int], blur_radius: int, shadow_alpha: int) -> Image.Image:
    alpha = fg_rgba.split()[3]
    sh = Image.new("RGBA", fg_rgba.size, (16, 20, 28, 0))
    sh.putalpha(alpha.point(lambda a: int(a * (shadow_alpha / 255.0))))
    sh = sh.filter(ImageFilter.GaussianBlur(radius=blur_radius))
    out = Image.new("RGBA", fg_rgba.size, (0, 0, 0, 0))
    out.alpha_composite(sh, dest=offset)
    return out


def render_layers() -> tuple[Image.Image, Image.Image, Image.Image]:
    """Return (background_4k, foreground_4k_transparent, monochrome_4k_transparent)."""
    cx = cy = S // 2
    radius = int(S * 0.282)  # 56.4% diameter -> safely inside Android 61.1%-66.7% adaptive circle

    # 1. Seamless full-bleed Braun aluminum-ivory background
    background = linear_gradient(S, (248, 249, 250), (233, 236, 241))

    # 2. Transparent adaptive foreground: charcoal-rimmed white globe + soft meridians + symmetrical 10:10 hands
    disc = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    dd = ImageDraw.Draw(disc)
    dd.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=(24, 28, 35, 255))
    r_face = int(radius * 0.925)
    dd.ellipse([cx - r_face, cy - r_face, cx + r_face, cy + r_face], fill=(252, 253, 254, 255))
    globe_lines = draw_clean_clipped_globe(
        cx, cy, int(r_face * 0.94), stroke_w=int(S * 0.015), color=(216, 221, 229, 255)
    )
    disc.alpha_composite(globe_lines)

    hands = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hands)
    # Charcoal hand outlines (zero counterweight tails -> 100% symmetrical pivot)
    draw_hand(hd, cx, cy, angle_deg=52.0, length=radius * 0.68, width=S * 0.046, fill=(24, 28, 35, 255))
    draw_hand(hd, cx, cy, angle_deg=302.0, length=radius * 0.48, width=S * 0.052, fill=(24, 28, 35, 255))
    pr_out = int(S * 0.044)
    hd.ellipse([cx - pr_out, cy - pr_out, cx + pr_out, cy + pr_out], fill=(24, 28, 35, 255))
    # Crisp white minute hand + Braun signal orange (#FF5A1F) hour hand
    draw_hand(hd, cx, cy, angle_deg=52.0, length=radius * 0.68, width=S * 0.030, fill=(255, 255, 255, 255))
    draw_hand(hd, cx, cy, angle_deg=302.0, length=radius * 0.48, width=S * 0.036, fill=(255, 90, 31, 255))
    pr = int(S * 0.034)
    hd.ellipse([cx - pr, cy - pr, cx + pr, cy + pr], fill=(255, 90, 31, 255))
    pr_in = int(S * 0.013)
    hd.ellipse([cx - pr_in, cy - pr_in, cx + pr_in, cy + pr_in], fill=(255, 255, 255, 255))

    foreground = make_shadow(disc, offset=(0, 42), blur_radius=64, shadow_alpha=52)
    foreground.alpha_composite(disc)
    foreground.alpha_composite(make_shadow(hands, offset=(0, 16), blur_radius=24, shadow_alpha=75))
    foreground.alpha_composite(hands)

    # 3. Android 13+ Monochrome themed icon (crisp solid white alpha silhouette with knockout around hands)
    mono = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    # Subtle translucent meridian grid + crisp solid outer globe ring + bold hands with clean knockout halo
    r_mono = int(S * 0.276)
    mono_grid = draw_clean_clipped_globe(
        cx, cy, r_mono, stroke_w=int(S * 0.015), color=(255, 255, 255, 165)
    )
    mono.alpha_composite(mono_grid)
    md = ImageDraw.Draw(mono)
    md.ellipse([cx - r_mono, cy - r_mono, cx + r_mono, cy + r_mono], outline=(255, 255, 255, 255), width=int(S * 0.024))

    # Knockout halo around hands so 10:10 hands read sharply over the meridian lines in Material You tinting
    knock = Image.new("L", (S, S), 0)
    kd = ImageDraw.Draw(knock)
    draw_hand(kd, cx, cy, angle_deg=52.0, length=r_mono * 0.68, width=S * 0.064, fill=255)
    draw_hand(kd, cx, cy, angle_deg=302.0, length=r_mono * 0.48, width=S * 0.070, fill=255)
    kr = int(S * 0.056)
    kd.ellipse([cx - kr, cy - kr, cx + kr, cy + kr], fill=255)
    # Erase knockout region from grid
    alpha_ch = mono.split()[3]
    alpha_ch = Image.composite(Image.new("L", (S, S), 0), alpha_ch, knock)
    mono.putalpha(alpha_ch)

    # Paint solid opaque white 10:10 hands + clean center pin
    draw_hand(md, cx, cy, angle_deg=52.0, length=r_mono * 0.68, width=S * 0.034, fill=(255, 255, 255, 255))
    draw_hand(md, cx, cy, angle_deg=302.0, length=r_mono * 0.48, width=S * 0.042, fill=(255, 255, 255, 255))
    hr = int(S * 0.036)
    md.ellipse([cx - hr, cy - hr, cx + hr, cy + hr], fill=(255, 255, 255, 255))

    return background, foreground, mono


def render_web_squircle(full_bleed_4k: Image.Image, out_size: int = 512) -> Image.Image:
    """Crop the standard 72/108 Android adaptive viewport into a crisp 512x512 squircle icon
    with a subtle 1px hairline border so the warm ivory surface stands cleanly on light or dark pages."""
    crop_w = round(S * (74.0 / 108.0))
    m0 = (S - crop_w) // 2
    vp = full_bleed_4k.crop((m0, m0, m0 + crop_w, m0 + crop_w)).resize((out_size * 2, out_size * 2), Image.Resampling.LANCZOS)

    w = out_size * 2
    pad = 8
    rad = round((w - 2 * pad) * 0.235)
    mask = Image.new("L", (w, w), 0)
    ImageDraw.Draw(mask).rounded_rectangle([pad, pad, w - pad - 1, w - pad - 1], radius=rad, fill=255)

    out = Image.new("RGBA", (w, w), (0, 0, 0, 0))
    out.paste(vp, (0, 0), mask)
    # Subtle architectural rim so ivory edge stays crisp on pure white websites
    ImageDraw.Draw(out).rounded_rectangle(
        [pad, pad, w - pad - 1, w - pad - 1], radius=rad, outline=(24, 28, 35, 34), width=3
    )
    return out.resize((out_size, out_size), Image.Resampling.LANCZOS)


def main() -> None:
    repo = Path(__file__).resolve().parents[1]
    res = repo / "app" / "src" / "main" / "res"

    bg_4k, fg_4k, mono_4k = render_layers()
    full_4k = bg_4k.copy()
    full_4k.alpha_composite(fg_4k)

    # Export Android adaptive & monochrome layers for all 5 densities
    for density, px in DENSITIES.items():
        bg_out = res / f"mipmap-{density}" / "ic_launcher_background.png"
        fg_out = res / f"mipmap-{density}" / "ic_launcher_foreground.png"
        mo_out = res / f"drawable-{density}" / "ic_launcher_monochrome.png"

        bg_4k.resize((px, px), Image.Resampling.LANCZOS).save(bg_out, "PNG", optimize=True)
        fg_4k.resize((px, px), Image.Resampling.LANCZOS).save(fg_out, "PNG", optimize=True)
        mono_4k.resize((px, px), Image.Resampling.LANCZOS).save(mo_out, "PNG", optimize=True)
        print(f"EXPORTED {density} ({px}x{px})")

    # Export 512x512 squircle icons for README, website, and fastlane metadata
    web_icon = render_web_squircle(full_4k, 512)
    for target in (
        repo / "screenshots" / "icon.png",
        repo / "fastlane" / "metadata" / "android" / "en-US" / "images" / "icon.png",
    ):
        target.parent.mkdir(parents=True, exist_ok=True)
        web_icon.save(target, "PNG", optimize=True)
        print(f"EXPORTED {target.relative_to(repo)} ({target.stat().st_size} bytes)")

    # Archive 1024x1024 full-bleed design master inside design/style_c/
    master_out = repo / "design" / "style_c" / "00_icon_master.png"
    full_4k.convert("RGB").resize((1024, 1024), Image.Resampling.LANCZOS).save(master_out, "PNG", optimize=True)
    print(f"ARCHIVED {master_out.relative_to(repo)} ({master_out.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
