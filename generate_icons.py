from PIL import Image, ImageDraw, ImageFont
import pathlib
icons = pathlib.Path("icons"); icons.mkdir(exist_ok=True)
def font(size):
    for p in ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]:
        try: return ImageFont.truetype(p, size)
        except Exception: pass
    return ImageFont.load_default()
def make(size, path, maskable=False):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if maskable:
        d.rectangle([0, 0, size, size], fill=(22, 128, 57, 255)); pad = size * 0.18
    else:
        d.rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.22), fill=(22, 128, 57, 255)); pad = size * 0.10
    d.ellipse([pad, pad, size - pad, size - pad], fill=(255, 255, 255, 255))
    d.text((size / 2, size / 2), "%", font=font(int(size * 0.52)), fill=(22, 128, 57, 255), anchor="mm")
    img.save(path)
make(192, icons / "icon-192.png")
make(512, icons / "icon-512.png")
make(512, icons / "maskable-512.png", maskable=True)
make(180, icons / "apple-touch-icon.png")
print("Icons erzeugt")
