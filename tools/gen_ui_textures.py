# Smooth UI shapes: anti-aliased circle, ring, soft glow, soft shadow (9-slice).
import sys, math
from PIL import Image, ImageDraw, ImageFilter
OUT = sys.argv[1]
S = 8  # supersample
def circle(size, ring=None):
    big = Image.new('L', (size*S, size*S), 0); d = ImageDraw.Draw(big)
    d.ellipse([0, 0, size*S-1, size*S-1], fill=255)
    if ring:
        t = ring*S
        d.ellipse([t, t, size*S-1-t, size*S-1-t], fill=0)
    a = big.resize((size, size), Image.LANCZOS)
    img = Image.new('RGBA', (size, size), (255, 255, 255, 0)); img.putalpha(a); return img
circle(128).save(OUT + '/circle.png')
circle(128, ring=6).save(OUT + '/ring.png')
# radial glow (gaussian falloff)
g = Image.new('RGBA', (128, 128), (255, 255, 255, 0)); px = g.load()
for y in range(128):
    for x in range(128):
        d = math.hypot(x - 63.5, y - 63.5) / 64
        a = max(0.0, math.exp(-d * d * 4.5) - math.exp(-4.5)) / (1 - math.exp(-4.5))
        px[x, y] = (255, 255, 255, int(255 * a))
g.save(OUT + '/glow.png')
# soft shadow: blurred rounded rect, 96x96 -> 9-slice with 32px corners
sh = Image.new('L', (96, 96), 0); ImageDraw.Draw(sh).rounded_rectangle([24, 24, 71, 71], radius=8, fill=255)
sh = sh.filter(ImageFilter.GaussianBlur(9))
img = Image.new('RGBA', (96, 96), (255, 255, 255, 0)); img.putalpha(sh); img.save(OUT + '/shadow.png')
print('ok')
