# Acabamento das rodas: clareia o aro das originais (mantendo o desenho) e refaz as esportivas.
import sys, glob, os, re, math
from PIL import Image
A = sys.argv[1]
for f in glob.glob(f'{A}/pw*.png'):
    if not re.match(r'pw\d+\.png', os.path.basename(f)): continue
    im = Image.open(f).convert('RGBA'); d = im.width // 7; p = im.load(); r = d / 2
    for y in range(im.height):
        for x in range(im.width):
            R, G, B, a = p[x, y]
            if not a: continue
            q = math.hypot(x % d + .5 - r, y % d + .5 - r) / r
            if q < .66:        # aro: levanta o brilho e o contraste
                p[x, y] = tuple(min(255, int(38 + v * 1.55)) for v in (R, G, B)) + (a,)
            if .56 <= q < .72 and y // d != 2:   # borda cromada (roda enferrujada fica sem)
                l = 196 if (y % d) < r else 150
                p[x, y] = (l, l, l + 8, a)
    im.save(f)

# esportivas: 5 raios, uma cor de aro por linha
RIMS = [(222, 226, 234), (232, 190, 80), (240, 240, 240), (214, 70, 60), (190, 140, 96), (130, 190, 240)]
for d in range(8, 15):
    f = f'{A}/pws{d}.png'
    if not os.path.exists(f): continue
    old = Image.open(f); im = Image.new('RGBA', old.size); p = im.load(); r = d / 2
    for y in range(min(old.height, 6 * d)):
        for x in range(min(old.width, 7 * d)):
            dx, dy = x % d + .5 - r, y % d + .5 - r; q = math.hypot(dx, dy) / r
            if q > 1: continue
            c = RIMS[(y // d) % 6]; frame = x // d
            spoke = math.cos((math.atan2(dy, dx) - frame * 2 * math.pi / 30) * 5)
            light = 1.1 if dx + dy < 0 else .82
            if q > .8: col = (20, 20, 26)
            elif q > .62 or q < .24: col = tuple(min(255, int(v * light)) for v in c)
            elif spoke > .25 or frame == 6: col = tuple(min(255, int(v * light * .92)) for v in c)
            else: col = (46, 48, 58)
            p[x, y] = col + (255,)
    im.save(f)
