"""
Sinh icon app (khối rubik nhìn chéo) từ một mô tả hình học duy nhất:
  - vector drawable cho adaptive icon (Android 8+): nền, hình trước, bản một màu (icon theo chủ đề, Android 13+)
  - ảnh .webp cho Android 7 (mipmap-*dpi), vuông bo góc và tròn
  - ảnh xem trước tools/icon/preview.png

Chạy lại khi muốn đổi màu hay kích thước:
    python3 tools/icon/make_icon.py            # cần Pillow: pip install pillow
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")

# ---- Thiết kế (đơn vị: dp trên khung 108 x 108 của adaptive icon; vùng an toàn là hình tròn bán kính 33) ----
C = (54.0, 53.0)          # tâm khối (nâng nhẹ để bóng đổ nằm trọn trong vùng an toàn)
R = 24.0                  # bán kính lục giác của khối
BODY = "#141414"          # nhựa đen
BG_TOP, BG_BOTTOM = "#2B4A86", "#14244A"
FACES = {                 # màu mặt: trắng trên, xanh lá trái, đỏ phải (đổ bóng nhẹ cho có khối)
    "top": "#F7F7F2",
    "left": "#00A651",
    "right": "#D9262F",
}
GAP = 0.085               # khe giữa các ô (tỉ lệ một ô)

cos30 = math.cos(math.radians(30))
top = (C[0], C[1] - R)
ur = (C[0] + R * cos30, C[1] - R / 2)
lr = (C[0] + R * cos30, C[1] + R / 2)
bottom = (C[0], C[1] + R)
ll = (C[0] - R * cos30, C[1] + R / 2)
ul = (C[0] - R * cos30, C[1] - R / 2)
center = C


def sub(a, b): return (a[0] - b[0], a[1] - b[1])
def add(a, b): return (a[0] + b[0], a[1] + b[1])
def mul(a, k): return (a[0] * k, a[1] * k)


# Mỗi mặt là hình bình hành: gốc O, hai cạnh u, v.
FACE_GEOM = {
    "top": (ul, sub(top, ul), sub(center, ul)),
    "left": (ul, sub(center, ul), sub(ll, ul)),
    "right": (center, sub(ur, center), sub(bottom, center)),
}


def stickers(face):
    o, u, v = FACE_GEOM[face]
    out = []
    for i in range(3):
        for j in range(3):
            a0, a1 = (i + GAP) / 3, (i + 1 - GAP) / 3
            b0, b1 = (j + GAP) / 3, (j + 1 - GAP) / 3
            pts = [add(add(o, mul(u, a)), mul(v, b)) for a, b in ((a0, b0), (a1, b0), (a1, b1), (a0, b1))]
            out.append(pts)
    return out


HEX = [top, ur, lr, bottom, ll, ul]


def path(pts):
    return "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in pts) + " Z"


# ---------------------------------------------------------------- vector drawable
def write(rel, text):
    p = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        f.write(text)


HEADER = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Sinh bởi tools/icon/make_icon.py — đừng sửa tay. -->\n'


def vector_foreground():
    parts = []
    # bóng đổ mờ dưới khối
    sx, sy, rx, ry = C[0], C[1] + R + 3.2, R * 0.78, 2.6
    shadow = (f"M{sx - rx:.2f},{sy:.2f} a{rx:.2f},{ry:.2f} 0 1,0 {2 * rx:.2f},0 a{rx:.2f},{ry:.2f} 0 1,0 {-2 * rx:.2f},0 Z")
    parts.append(f'    <path android:fillColor="#40000000" android:pathData="{shadow}" />')
    # thân nhựa: lục giác bo góc (viền cùng màu, nối tròn)
    parts.append(f'    <path android:fillColor="{BODY}" android:strokeColor="{BODY}" android:strokeWidth="3.2" '
                 f'android:strokeLineJoin="round" android:pathData="{path(HEX)}" />')
    for face, color in FACES.items():
        for pts in stickers(face):
            parts.append(f'    <path android:fillColor="{color}" android:strokeColor="{color}" android:strokeWidth="0.9" '
                         f'android:strokeLineJoin="round" android:pathData="{path(pts)}" />')
    return (HEADER + '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
            + "\n".join(parts) + "\n</vector>\n")


def vector_monochrome():
    # Icon theo chủ đề: hệ thống tô một màu theo độ đậm (alpha), nên vẽ các ô đặc, mặt bên nhạt hơn mặt trên.
    alpha = {"top": "FF", "left": "CC", "right": "99"}
    parts = []
    for face in FACES:
        for pts in stickers(face):
            parts.append(f'    <path android:fillColor="#{alpha[face]}FFFFFF" android:pathData="{path(pts)}" />')
    return (HEADER + '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
            + "\n".join(parts) + "\n</vector>\n")


def vector_background():
    return (HEADER + '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
            '    <path android:pathData="M0,0h108v108h-108z">\n'
            '        <aapt:attr name="android:fillColor">\n'
            '            <gradient android:type="linear" android:startX="54" android:startY="0" android:endX="54" android:endY="108">\n'
            f'                <item android:offset="0" android:color="{BG_TOP}" />\n'
            f'                <item android:offset="1" android:color="{BG_BOTTOM}" />\n'
            '            </gradient>\n'
            '        </aapt:attr>\n'
            '    </path>\n'
            '</vector>\n')


ADAPTIVE = (HEADER + '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@drawable/ic_launcher_background" />\n'
            '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
            '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
            '</adaptive-icon>\n')


# ---------------------------------------------------------------- ảnh raster (Android 7 và ảnh xem trước)
def hexrgb(h):
    h = h.lstrip("#")
    if len(h) == 8:  # AARRGGBB
        return (int(h[2:4], 16), int(h[4:6], 16), int(h[6:8], 16), int(h[0:2], 16))
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def render(size, shape):
    """Vẽ icon ở [size] px. shape: 'square' (vuông bo góc), 'circle', hoặc 'full' (nguyên khung 108)."""
    ss = 4  # vẽ lớn rồi thu nhỏ để mịn
    S = size * ss
    # Ảnh Android 7 không có lớp nền cắt sẵn như adaptive icon: lấy phần giữa 76/108 của khung cho vừa mắt.
    crop = 108.0 if shape == "full" else 76.0
    k = S / crop
    off = (108.0 - crop) / 2

    def P(pt): return ((pt[0] - off) * k, (pt[1] - off) * k)

    bg = Image.new("RGBA", (S, S))
    top_c, bot_c = hexrgb(BG_TOP), hexrgb(BG_BOTTOM)
    d = ImageDraw.Draw(bg)
    for y in range(S):
        t = y / (S - 1)
        d.line([(0, y), (S, y)], fill=tuple(int(top_c[i] + (bot_c[i] - top_c[i]) * t) for i in range(3)) + (255,))

    fg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse(
        [P((C[0] - R * 0.78, C[1] + R + 0.6)), P((C[0] + R * 0.78, C[1] + R + 5.8))], fill=(0, 0, 0, 90))
    fg = Image.alpha_composite(fg, shadow.filter(ImageFilter.GaussianBlur(S / 120)))
    d = ImageDraw.Draw(fg)
    d.polygon([P(p) for p in HEX], fill=hexrgb(BODY))
    d.line([P(p) for p in HEX + [HEX[0]]], fill=hexrgb(BODY), width=int(3.2 * k), joint="curve")
    for face, color in FACES.items():
        for pts in stickers(face):
            d.polygon([P(p) for p in pts], fill=hexrgb(color))
            d.line([P(p) for p in pts + [pts[0]]], fill=hexrgb(color), width=max(1, int(0.9 * k)), joint="curve")

    img = Image.alpha_composite(bg, fg)
    mask = Image.new("L", (S, S), 0)
    md = ImageDraw.Draw(mask)
    if shape == "circle":
        md.ellipse([0, 0, S - 1, S - 1], fill=255)
    elif shape == "square":
        md.rounded_rectangle([0, 0, S - 1, S - 1], radius=S * 0.18, fill=255)
    else:
        md.rectangle([0, 0, S, S], fill=255)
    img.putalpha(mask)
    return img.resize((size, size), Image.LANCZOS)


DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def main():
    write("drawable/ic_launcher_foreground.xml", vector_foreground())
    write("drawable/ic_launcher_background.xml", vector_background())
    write("drawable/ic_launcher_monochrome.xml", vector_monochrome())
    write("mipmap-anydpi-v26/ic_launcher.xml", ADAPTIVE)
    write("mipmap-anydpi-v26/ic_launcher_round.xml", ADAPTIVE)
    for dens, px in DENSITIES.items():
        d = os.path.join(RES, f"mipmap-{dens}")
        os.makedirs(d, exist_ok=True)
        render(px, "square").save(os.path.join(d, "ic_launcher.webp"), "WEBP", lossless=True)
        render(px, "circle").save(os.path.join(d, "ic_launcher_round.webp"), "WEBP", lossless=True)

    # Ảnh xem trước: khung đầy đủ, bo vuông, tròn, và cỡ nhỏ như trên màn hình chính.
    pv = Image.new("RGBA", (1080, 320), (245, 245, 245, 255))
    pv.alpha_composite(render(280, "full"), (20, 20))
    pv.alpha_composite(render(280, "square"), (320, 20))
    pv.alpha_composite(render(280, "circle"), (620, 20))
    pv.alpha_composite(render(96, "square"), (930, 40))
    pv.alpha_composite(render(48, "square"), (954, 180))
    pv.save(os.path.join(os.path.dirname(__file__), "preview.png"))
    print("xong")


if __name__ == "__main__":
    main()
