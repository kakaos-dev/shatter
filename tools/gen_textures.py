# Generates SHATTER textures from the logo geometry (viewBox 0 0 92 92).
import math, sys
from PIL import Image, ImageDraw, ImageFilter, ImageChops
OUT = sys.argv[1]
OUTLINE = [(46,6),(74,30),(60,86),(32,86),(18,30)]
FACETS = [  # polygon, brightness
    ([(46,6),(18,30),(46,30)], 1.22), ([(46,6),(74,30),(46,30)], 1.02),
    ([(18,30),(46,30),(46,44)], 1.10), ([(46,30),(74,30),(46,44)], 1.12),
    ([(18,30),(46,44),(32,86)], 1.00), ([(46,44),(32,86),(46,86)], 0.96),
    ([(46,44),(46,86),(60,86)], 0.92), ([(46,44),(60,86),(74,30)], 0.74)]
LINES = [((46,6),(46,86)),((18,30),(74,30)),((32,86),(46,44)),((46,44),(60,86)),((18,30),(46,44)),((46,44),(74,30))]
STOPS = [(0.0,(0x9a,0x7b,0xff)),(0.5,(0xc0,0x4b,0xff)),(1.0,(0x6a,0x3c,0xff))]
def grad(t):
    t=max(0,min(1,t))
    for i in range(len(STOPS)-1):
        a,ca=STOPS[i]; b,cb=STOPS[i+1]
        if t<=b:
            k=(t-a)/(b-a); return tuple(int(ca[j]+(cb[j]-ca[j])*k) for j in range(3))
    return STOPS[-1][1]
def shard(size, glow=True, glow_scale=1.0, outline_only=False, pad=0.0):
    S = 4  # supersample
    W = size*S
    img = Image.new('RGBA',(W,W),(0,0,0,0))
    scale = W*(1-2*pad)/92.0; off = W*pad
    P = lambda p:(off+p[0]*scale, off+p[1]*scale)
    if glow:
        g = Image.new('RGBA',(W,W),(0,0,0,0)); d=ImageDraw.Draw(g)
        d.polygon([P(p) for p in OUTLINE], fill=(0xd1,0x4b,0xff,200))
        g = g.filter(ImageFilter.GaussianBlur(W*0.07*glow_scale))
        g2 = g.filter(ImageFilter.GaussianBlur(W*0.03*glow_scale))
        img = Image.alpha_composite(img, g); img = Image.alpha_composite(img, g2)
    if not outline_only:
        body = Image.new('RGBA',(W,W),(0,0,0,0))
        px = body.load()
        mask = Image.new('L',(W,W),0); md = ImageDraw.Draw(mask)
        for poly,br in FACETS:
            fm = Image.new('L',(W,W),0); ImageDraw.Draw(fm).polygon([P(p) for p in poly], fill=255)
            layer = Image.new('RGBA',(W,W))
            # diagonal gradient
            gl = Image.linear_gradient('L').resize((W,W)).rotate(45, expand=False)
            base = Image.new('RGBA',(W,W))
            bp = base.load(); gp = gl.load()
            # cheap: build gradient row-wise
            for y in range(0,W,S):
                for x in range(0,W,S):
                    t = (x+y)/(2*W)
                    c = grad((t-pad)/(1-2*pad))
                    c = tuple(min(255,int(v*br)) for v in c)
                    for yy in range(S):
                        for xx in range(S):
                            bp[x+xx,y+yy]=c+(255,)
            body.paste(base,(0,0),fm)
        img = Image.alpha_composite(img, body)
        d = ImageDraw.Draw(img)
        lw = max(1,int(W*0.006))
        for a,b in LINES:
            d.line([P(a),P(b)], fill=(240,225,255,140), width=lw)
        d.line([P(p) for p in OUTLINE+[OUTLINE[0]]], fill=(236,220,255,235), width=max(2,int(W*0.014)), joint='curve')
        # glossy streak on left
        st = Image.new('RGBA',(W,W),(0,0,0,0)); ImageDraw.Draw(st).polygon([P((46,8)),P((40,86)),P((34,86)),P((44,10))], fill=(255,255,255,30))
        img = Image.alpha_composite(img, st)
    else:
        d = ImageDraw.Draw(img)
        lw = max(2,int(W*0.035))
        col=(0xb0,0x6b,0xff,255)
        for a,b in LINES:
            d.line([P(a),P(b)], fill=col, width=int(lw*0.8))
        d.line([P(p) for p in OUTLINE+[OUTLINE[0]]], fill=col, width=lw, joint='curve')
    return img.resize((size,size), Image.LANCZOS)

def hero(size):
    W=size
    base = Image.new('RGBA',(W,W),(0,0,0,0))
    # crack lines radiating from the shard
    S=2; big=Image.new('RGBA',(W*S,W*S),(0,0,0,0)); d=ImageDraw.Draw(big)
    c=(W*S/2, W*S/2)
    cracks=[[(0.47,0.0),(0.42,0.28),(0.36,0.47),(0.0,0.6)],[(0.42,0.28),(0.75,0.21)],[(0.36,0.47),(0.48,0.75),(0.43,1.0)],[(0.48,0.75),(0.95,0.82)],[(0.6,0.3),(1.0,0.12)]]
    for cr in cracks:
        d.line([(x*W*S,y*W*S) for x,y in cr], fill=(0xb0,0x5b,0xff,70), width=max(1,int(S*1.2)))
    base = Image.alpha_composite(base, big.resize((W,W), Image.LANCZOS))
    # big soft glow
    g = Image.new('RGBA',(W,W),(0,0,0,0)); ImageDraw.Draw(g).ellipse([W*0.18,W*0.16,W*0.82,W*0.84], fill=(0xb0,0x40,0xff,80))
    g = g.filter(ImageFilter.GaussianBlur(W*0.09))
    base = Image.alpha_composite(base, g)
    s = shard(int(W*0.62), glow=True, glow_scale=0.6, pad=0.08)
    base.alpha_composite(s, (int(W*0.19), int(W*0.17)))
    return base

shard(64, glow=False, outline_only=True, pad=0.02).save(OUT+'/logo_outline.png')
shard(48, glow=False, pad=0.04).save(OUT+'/gem.png')
hero(1024).save(OUT+'/hero.png')
ic = Image.new('RGBA',(256,256),(0x0b,0x0c,0x11,255))
ic.alpha_composite(shard(256, glow=True, glow_scale=0.7, pad=0.12))
ic.save(OUT+'/icon.png')
print('ok')
