"""Draws the Musicfy logo, an M made of equalizer bars, into every icon of the app.

It replaces tools/icons/make_launcher_icons.py, which draws Spotishit's artwork. File names stay the
same so that the code that uses them does not change.

Run from android/:  python tools/brand/make_icons.py
"""
import glob, os
from PIL import Image, ImageDraw, ImageFont

CORAL, PINK = (255, 107, 74), (217, 43, 106)
# Left, top and bottom of each bar on a 512 px square; each is 44 px wide.
BARS = [(106, 136, 376), (170, 186, 296), (234, 246, 356), (298, 186, 296), (362, 136, 376)]
INK = {"disco": (255, 255, 255), "violet": (201, 166, 255), "ocean": (120, 196, 255),
       "gold": (255, 206, 92), "mono": (222, 222, 226), "coral": (232, 64, 95)}
SEEN = {"disco": "disco", "midnight": "coral", "light": "coral", "violet": "violet", "ocean": "ocean",
        "gold": "gold", "mono": "mono"}
FLAT = {"midnight": ("#000000", "#000000"), "light": ("#F4F1EC", "#F4F1EC"), "violet": ("#2A1240", "#0B0B0F"),
        "ocean": ("#0E2742", "#0A0C10"), "gold": ("#3A2A0A", "#0D0C0A"), "mono": ("#26272B", "#0A0A0B")}
RES, PACK = "app/src/main/res", "app/src/mobile/res/drawable-nodpi"


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def bars(size, ink, width):
    """The bars centred on a transparent square, [width] (0..1) of it wide."""
    n = size * 4
    img = Image.new("RGBA", (n, n), ink + (0,))
    d, k = ImageDraw.Draw(img), n * width / 300
    for x, top, bottom in BARS:
        box = [n / 2 + (x - 256) * k, n / 2 + (top - 256) * k, n / 2 + (x + 44 - 256) * k, n / 2 + (bottom - 256) * k]
        d.rounded_rectangle(box, radius=22 * k, fill=ink + (255,))
    return img.resize((size, size), Image.LANCZOS)


def slope(size, a=CORAL, b=PINK):
    """A diagonal blend from [a] to [b]."""
    small = Image.new("RGB", (2, 2))
    mid = tuple((p + q) // 2 for p, q in zip(a, b))
    small.putdata([a, mid, mid, b])
    x = Image.new("RGB", (64, 64))
    x.putdata([tuple(round(a[i] + (b[i] - a[i]) * (u + v) / 126) for i in range(3)) for v in range(64) for u in range(64)])
    return x.resize((size, size), Image.BICUBIC).convert("RGBA")


def badge(size, share):
    """The finished logo, a rounded square with the bars, [share] of the canvas wide."""
    n = size * 4
    side = round(n * share)
    tile = Image.alpha_composite(slope(side), bars(side, (255, 255, 255), 0.586))
    mask = Image.new("L", (side, side), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, side - 1, side - 1), radius=side * 0.227, fill=255)
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.paste(tile, ((n - side) // 2,) * 2, mask)
    return out.resize((size, size), Image.LANCZOS)


def save(img, path, lossless=True):
    img.save(path, "WEBP", lossless=lossless, quality=100 if lossless else 95, method=6)


def main():
    for path in glob.glob(RES + "/mipmap-*/*.webp") + glob.glob("wear/src/main/res/mipmap-*/*.webp"):
        size, name = Image.open(path).size[0], os.path.basename(path)[:-5]
        if name == "ic_launcher_foreground":
            save(badge(size, 0.56), path)
        elif name == "ic_launcher_monochrome":
            save(bars(size, (255, 255, 255), 0.42), path)
        elif name.startswith("ic_launcher_fg_"):
            variant = name.rsplit("_", 1)[1]
            save(bars(size, INK[variant], 0.42), path)
            if variant == "disco" and path.startswith("app/"):
                save(bars(size, INK["coral"], 0.42), path.replace("disco", "coral"))
    for path in glob.glob(RES + "/drawable-*/ic_stat_spotishit.webp"):
        save(bars(Image.open(path).size[0], (255, 255, 255), 0.92), path)
    mark = RES + "/drawable-nodpi/replay_mark.webp"
    save(badge(Image.open(mark).size[0], 1), mark)
    for name, ink in SEEN.items():
        back = slope(256) if name == "disco" else slope(256, *map(rgb, FLAT[name]))
        save(Image.alpha_composite(back, bars(256, INK[ink], 0.6)).convert("RGB"), f"{PACK}/iconpack_spotishit_{name}.webp", False)
    for style in ("tiles", "solid", "outline"):
        for tone, back, ink in (("dark", "#000000", "#DADADA"), ("light", "#F2F2F2", "#141414")):
            base = Image.new("RGBA", (256, 256), rgb(back) + (255,))
            width = {"tiles": 0.6, "solid": 0.7, "outline": 0.5}[style]
            save(Image.alpha_composite(base, bars(256, rgb(ink), width)).convert("RGB"), f"{PACK}/iconpack_spotishit_{style}_{tone}.webp")
    banner = slope(640, (58, 22, 40), (16, 10, 20)).crop((0, 140, 640, 500))
    banner.alpha_composite(badge(200, 1), (50, 80))
    d = ImageDraw.Draw(banner)
    font = lambda px: ImageFont.truetype(FONT, px)
    d.text((282, 118), "Musicfy", font=font(80), fill="white")
    d.rounded_rectangle((286, 222, 346, 262), radius=9, fill=(232, 64, 95))
    d.text((316, 242), "TV", font=font(24), fill="white", anchor="mm")
    banner.convert("RGB").save("app/src/tv/res/drawable-xhdpi/tv_banner.png")


FONT = "wear/src/main/res/font/montserrat_bold.ttf"
if __name__ == "__main__":
    main()
