"""Original Guard Villagers textures, drawn procedurally from scratch.
Only the model geometry (from the mod's MIT code) is used; no existing image is read."""
import random, sys, os
from PIL import Image, ImageDraw

OUT = sys.argv[1]

def clamp(c): return tuple(max(0, min(255, int(v))) for v in c)
def shade(c, f): return clamp(tuple(v * f for v in c[:3])) + ((c[3],) if len(c) == 4 else ())
def rgba(c): return c if len(c) == 4 else c + (255,)

# ---------- palettes ----------
SKIN_V = (178, 126, 100)      # villager-like skin
SKIN_S = (199, 150, 120)      # human (steve-style) skin
HAIR = (84, 58, 38)
LEATHER = (110, 72, 42)
BOOT = (78, 52, 32)
GOLD = (222, 184, 70)
IRON = (176, 180, 186)
EYE_GREEN = (52, 128, 60)
EYE_BLUE = (60, 92, 170)
BROW = (62, 42, 30)

BIOMES = [  # robe, accent (collar, sash, hem), under-robe/shoes
    ((112, 78, 52), (70, 112, 58), (62, 44, 30)),      # 0 plains: brown robe, green sash
    ((196, 132, 70), (182, 66, 44), (120, 80, 46)),    # 1 desert: sandy robe, red sash
    ((168, 70, 44), (222, 172, 70), (96, 58, 36)),     # 2 savanna: rust robe, gold sash
    ((62, 82, 58), (118, 70, 128), (44, 46, 38)),      # 3 swamp: murky green robe, purple sash
    ((84, 120, 52), (196, 160, 70), (70, 52, 30)),     # 4 jungle: leaf-green robe, straw sash
    ((76, 60, 46), (58, 76, 126), (48, 38, 30)),       # 5 taiga: dark-brown robe, blue sash
    ((214, 222, 230), (66, 112, 164), (110, 96, 84)),  # 6 snowy: white robe, blue sash
]

class Tex:
    def __init__(self, w, h, seed):
        self.im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px = self.im.load()
        self.rnd = random.Random(seed)
    def noise(self, c, amt=0.06):
        if c is None: return None
        f = 1 + self.rnd.uniform(-amt, amt)
        return rgba(shade(c, f))
    def box(self, u, v, w, h, d, paint):
        faces = {
            "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
        }
        for name, (fx, fy, fw, fh) in faces.items():
            for y in range(fh):
                for x in range(fw):
                    c = paint(name, x, y, fw, fh)
                    if c is not None:
                        self.px[fx + x, fy + y] = rgba(c)

def mail(t, x, y, base=(132, 134, 138)):
    """Chainmail: staggered 2x2 rings, lit top-left and shadowed bottom-right."""
    ox = (x + (y // 2) % 2) % 2
    oy = y % 2
    f = {(0, 0): 1.12, (1, 0): 1.0, (0, 1): 0.96, (1, 1): 0.8}[(ox, oy)]
    return t.noise(shade(base, f), 0.035)

# ---------- part painters (dims-generic) ----------
def head_painter(t, skin, eye, face_h, villager):
    def p(face, x, y, w, h):
        if face == "front":
            brow = 3 if villager else 2
            eyes = brow + 1
            if villager:
                if y == brow and 1 <= x <= 6: return t.noise(BROW, 0.03)
                if y == eyes and x in (1, 6): return (235, 235, 230)
                if y == eyes and x in (2, 5): return eye
            else:
                if y == 0 or (y == 1 and x in (0, 7)): return t.noise(HAIR)
                if y == eyes and x in (1, 6): return (235, 235, 230)
                if y == eyes and x in (2, 5): return eye
                if y == brow and x in (1, 2, 5, 6): return t.noise(BROW, 0.03)
                if y == 5 and x in (3, 4): return shade(skin, 0.82)  # nose shadow
                if y == 6 and 2 <= x <= 5: return shade(skin, 0.6)   # mouth
            if y == h - 1: return t.noise(shade(skin, 0.9))
            return t.noise(skin, 0.03)
        if face in ("top", "back"): return t.noise(HAIR)
        if face in ("left", "right"):
            if y < 2 or (face in ("left", "right") and x > w - 3 and y < h - 3): return t.noise(HAIR)
            return t.noise(shade(skin, 0.94), 0.03)
        return t.noise(shade(skin, 0.85), 0.03)
    return p

def coif_painter(t, open_rows, open_cols):
    def p(face, x, y, w, h):
        if face == "bottom": return None
        if face == "front" and y in open_rows and x in open_cols: return None
        if face == "front" and y == open_rows[0] - 1 and x in open_cols:
            return t.noise(IRON, 0.04)  # riveted brow band
        return mail(t, x, y)
    return p

def robe(t, c, x, y):
    """Woven robe cloth: flat colour with faint vertical folds."""
    return t.noise(shade(c, 0.93 if x % 3 == 2 else 1.0), 0.03)

def body_painter(t, robe_c, accent, belt_row):
    """Villager robe with a short chainmail vest over the chest and a sash belt."""
    def p(face, x, y, w, h):
        if face == "bottom": return robe(t, robe_c, x, y)
        if face == "top":
            return mail(t, x, y)
        if y == belt_row:
            if face == "front" and x in (w // 2 - 1, w // 2): return t.noise(GOLD, 0.04)
            return t.noise(accent, 0.04)
        if y < belt_row:
            if face == "front":
                if y == 0 and 2 <= x <= w - 3: return t.noise(shade(robe_c, 0.8))     # collar
                return mail(t, x, y)
            if face == "back": return mail(t, x, y)
            return mail(t, x, y)
        # skirt of the robe below the sash
        if face == "front" and x in (w // 2 - 1, w // 2): return robe(t, shade(robe_c, 0.88), x, y)
        return robe(t, robe_c, x, y)
    return p

def arm_painter(t, skin, robe_c, accent, sleeve_rows):
    """Robe sleeve with a coloured cuff and a bare villager hand."""
    def p(face, x, y, w, h):
        if face == "top": return robe(t, robe_c, x, y)
        if face == "bottom": return t.noise(shade(skin, 0.85))
        if y < sleeve_rows: return robe(t, robe_c, x, y)
        if y == sleeve_rows: return t.noise(accent, 0.04)
        return t.noise(skin if y < h - 1 else shade(skin, 0.9), 0.03)
    return p

def leg_painter(t, robe_c, accent, under, hem_row):
    """Legs carry the long robe down to a hem, with dark shoes underneath."""
    def p(face, x, y, w, h):
        if face == "bottom": return t.noise(shade(under, 0.6))
        if face == "top": return robe(t, robe_c, x, y)
        if y < hem_row: return robe(t, robe_c, x, y)
        if y == hem_row: return t.noise(accent, 0.04)
        return t.noise(under if y < h - 1 else shade(under, 0.8), 0.04)
    return p

def pad_painter(t, accent):
    def p(face, x, y, w, h):
        if face == "bottom": return t.noise(shade(LEATHER, 0.6))
        edge = (face == "top" and (x in (0, w - 1) or y in (0, h - 1))) or (face != "top" and y == h - 1)
        if edge: return t.noise(accent, 0.04)
        if face == "top" and (x, y) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)): return IRON
        return t.noise(LEATHER, 0.04)
    return p

def quiver_painter(t):
    def p(face, x, y, w, h):
        if face == "top":
            if (x + y) % 2 == 0: return (232, 232, 232)  # fletching
            return (120, 90, 60)                         # shafts
        if face == "bottom": return t.noise(shade(LEATHER, 0.7))
        if y in (1, h - 2): return t.noise(shade(LEATHER, 0.7))  # straps
        return t.noise(LEATHER)
    return p

def nose_painter(t, skin):
    def p(face, x, y, w, h):
        if face == "front" and y == h - 1: return shade(skin, 0.75)
        if face == "front": return t.noise(shade(skin, 0.9), 0.02)
        if face in ("left", "right"): return t.noise(shade(skin, 0.9), 0.02)
        return t.noise(shade(skin, 0.97), 0.02)
    return p

# ---------- texture builders ----------
def villager_guard(variant):
    robe_c, accent, under = BIOMES[variant]
    t = Tex(128, 128, 1000 + variant)
    t.box(49, 99, 8, 10, 8, head_painter(t, SKIN_V, EYE_GREEN, 10, True))
    t.box(0, 0, 9, 11, 9, coif_painter(t, list(range(3, 11)), list(range(1, 8))))
    t.box(54, 0, 2, 4, 2, nose_painter(t, SKIN_V))
    t.box(52, 50, 8, 12, 4, body_painter(t, robe_c, accent, 6))
    t.box(32, 75, 4, 12, 4, arm_painter(t, SKIN_V, robe_c, accent, 8))
    t.box(33, 48, 4, 12, 4, arm_painter(t, SKIN_V, robe_c, accent, 8))
    t.box(16, 48, 4, 12, 4, leg_painter(t, robe_c, accent, under, 9))
    t.box(16, 28, 4, 12, 4, leg_painter(t, robe_c, accent, under, 9))
    t.box(72, 33, 5, 3, 6, pad_painter(t, accent))
    t.box(100, 0, 5, 10, 5, quiver_painter(t))
    return t.im

def steve_guard(variant):
    robe_c, accent, under = BIOMES[variant]
    t = Tex(64, 64, 2000 + variant)
    t.box(0, 0, 8, 8, 8, head_painter(t, SKIN_S, EYE_BLUE, 8, False))
    t.box(32, 0, 8, 8, 8, coif_painter(t, list(range(2, 8)), list(range(1, 7))))
    t.box(16, 16, 8, 12, 4, body_painter(t, robe_c, accent, 6))
    t.box(40, 16, 4, 12, 4, arm_painter(t, SKIN_S, robe_c, accent, 8))
    t.box(32, 48, 4, 12, 4, arm_painter(t, SKIN_S, robe_c, accent, 8))
    t.box(0, 16, 4, 12, 4, leg_painter(t, robe_c, accent, under, 9))
    t.box(16, 48, 4, 12, 4, leg_painter(t, robe_c, accent, under, 9))
    return t.im

# ---------- GUI ----------
PANEL, LIGHT, DARK, BLACK = (198, 198, 198), (255, 255, 255), (85, 85, 85), (0, 0, 0)
SLOT_BG, SLOT_DARK = (139, 139, 139), (55, 55, 55)

def panel(d, x0, y0, x1, y1):
    d.rectangle([x0 + 2, y0 + 2, x1 - 2, y1 - 2], fill=PANEL)
    d.line([x0 + 2, y0, x1 - 3, y0], fill=BLACK); d.line([x0, y0 + 2, x0, y1 - 3], fill=BLACK)
    d.line([x1, y0 + 3, x1, y1 - 2], fill=BLACK); d.line([x0 + 3, y1, x1 - 2, y1], fill=BLACK)
    d.point([(x0 + 1, y0 + 1), (x1 - 2, y0 + 1), (x0 + 1, y1 - 2), (x1 - 1, y1 - 1), (x1 - 1, y0 + 2), (x0 + 2, y1 - 1)], fill=BLACK)
    d.rectangle([x0 + 1, y0 + 2, x0 + 2, y1 - 3], fill=LIGHT); d.rectangle([x0 + 2, y0 + 1, x1 - 3, y0 + 2], fill=LIGHT)
    d.rectangle([x1 - 2, y0 + 3, x1 - 1, y1 - 2], fill=DARK); d.rectangle([x0 + 3, y1 - 2, x1 - 2, y1 - 1], fill=DARK)

def slot(d, x, y):  # x,y = item position; frame is 18x18 at x-1,y-1
    d.rectangle([x - 1, y - 1, x + 16, y + 16], fill=SLOT_BG)
    d.line([x - 1, y - 1, x + 15, y - 1], fill=SLOT_DARK); d.line([x - 1, y - 1, x - 1, y + 15], fill=SLOT_DARK)
    d.line([x, y + 16, x + 16, y + 16], fill=LIGHT); d.line([x + 16, y, x + 16, y + 16], fill=LIGHT)

def inventory_gui():
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    panel(d, 0, 0, 175, 165)
    # guard preview window
    d.rectangle([25, 7, 76, 80], fill=BLACK)
    d.rectangle([26, 8, 75, 79], fill=(44, 44, 44))
    for (x, y) in [(8, 9), (8, 26), (8, 44), (8, 62), (77, 62), (77, 44)]:
        slot(d, x, y)
    for row in range(3):
        for col in range(9):
            slot(d, 8 + col * 18, 84 + row * 18)
    for col in range(9):
        slot(d, 8 + col * 18, 142)
    # faint hand icons in the weapon slots: sword (main hand) and shield (off hand)
    sw = (112, 112, 112)
    for i in range(10): d.point((79 + 2 + i, 44 + 13 - i), fill=sw)
    d.line([80, 55, 83, 58], fill=sw)
    d.rectangle([82, 64, 90, 72], outline=sw); d.line([82, 73, 86, 76], fill=sw); d.line([90, 73, 86, 76], fill=sw)
    # faint armour silhouettes in the armour slots
    d.rectangle([12, 12, 19, 16], outline=sw)                       # helmet
    d.rectangle([11, 28, 20, 38], outline=sw)                       # chestplate
    d.rectangle([12, 47, 19, 50], outline=sw); d.line([12, 51, 12, 58], fill=sw); d.line([19, 51, 19, 58], fill=sw)
    d.rectangle([11, 69, 14, 74], outline=sw); d.rectangle([17, 69, 20, 74], outline=sw)  # boots
    return im

def button(active, hl, icon):
    im = Image.new("RGBA", (20, 18), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    base = (150, 150, 150) if not hl else (176, 186, 214)
    d.rectangle([0, 0, 19, 17], fill=BLACK)
    d.rectangle([1, 1, 18, 16], fill=base)
    d.line([1, 1, 17, 1], fill=LIGHT if not hl else (232, 238, 255)); d.line([1, 1, 1, 15], fill=LIGHT if not hl else (232, 238, 255))
    d.line([2, 16, 18, 16], fill=DARK); d.line([18, 2, 18, 16], fill=DARK)
    col = (60, 150, 60) if active else (150, 60, 50)
    if icon == "follow":       # two footprints
        for (fx, fy) in [(5, 9), (11, 4)]:
            d.rectangle([fx, fy, fx + 2, fy + 4], fill=(60, 44, 30)); d.point([(fx, fy - 1), (fx + 2, fy - 1)], fill=(60, 44, 30))
    else:                      # patrol: circular route with arrow
        d.ellipse([4, 3, 14, 13], outline=(60, 44, 30))
        d.polygon([(13, 2), (16, 6), (11, 6)], fill=(60, 44, 30))
    if active:   # green check
        d.line([12, 12, 13, 14], fill=col); d.line([13, 14, 17, 9], fill=col)
    else:        # red cross
        d.line([12, 10, 16, 14], fill=col); d.line([16, 10, 12, 14], fill=col)
    return im

def spawn_egg():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = im.load()
    base, spot, edge = (112, 78, 52), (140, 142, 146), (60, 42, 28)
    cx, cy = 7.5, 8.6
    def inside(x, y):
        rx = 5.6 if y >= cy else 5.6 - (cy - y) * 0.18
        return ((x - cx) / rx) ** 2 + ((y - cy) / 6.6) ** 2 <= 1.0
    for y in range(16):
        for x in range(16):
            if inside(x, y):
                c = base
                if (x, y) in [(5, 6), (6, 6), (9, 9), (10, 9), (10, 10), (6, 11), (7, 11), (5, 12), (9, 13)]: c = spot
                if x <= 5 and y <= 6: c = shade(c, 1.2)
                if x >= 10 or y >= 13: c = shade(c, 0.8)
                px[x, y] = rgba(c)
    for y in range(16):
        for x in range(16):
            if px[x, y][3] and any(not (0 <= x + a < 16 and 0 <= y + b < 16) or px[x + a, y + b][3] == 0 for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = rgba(edge)
    return im

# ---------- flat front view (for the mod icon and previews) ----------
def crop(im, u, v, w, h): return im.crop((u, v, u + w, v + h))
PARTS = [  # (u, v, w, h, d, X0, Y0, Z0) in model pixels; Y down, front of the model faces -Z
    (49, 99, 8, 10, 8, -4, -9, -4),      # head
    (0, 0, 9, 11, 9, -4.5, -10, -4.5),   # chainmail coif
    (54, 0, 2, 4, 2, -1, -2, -6),        # nose
    (52, 50, 8, 12, 4, -4, 0, -2),       # body
    (32, 75, 4, 12, 4, -8, 0, -2),       # right arm
    (33, 48, 4, 12, 4, 4, 0, -2),        # left arm
    (16, 48, 4, 12, 4, -4, 12, -2),      # right leg
    (16, 28, 4, 12, 4, 0, 12, -2),       # left leg
]
def view(tex, side="front"):
    """Orthographic view of the guard model at 2 px per model pixel (handles the coif's half pixels)."""
    W = Image.new("RGBA", (40, 70), (0, 0, 0, 0))
    order = {"front": lambda p: -p[7], "back": lambda p: p[7] + p[4], "side": lambda p: p[5] + p[2]}[side]
    for (u, v, w, h, d, X, Y, Z) in sorted(PARTS, key=order):
        if side == "front": img, x = crop(tex, u + d, v + d, w, h), X + 9
        elif side == "back": img, x = crop(tex, u + 2 * d + w, v + d, w, h).transpose(Image.FLIP_LEFT_RIGHT), 9 - (X + w)
        else: img, x = crop(tex, u + d + w, v + d, d, h), Z + 9
        img = img.resize((img.width * 2, img.height * 2), Image.NEAREST)
        W.alpha_composite(img, (int(x * 2), int((Y + 10) * 2)))
    return W

def front_view(tex, back=False): return view(tex, "back" if back else "front")

def icon(tex):
    im = Image.new("RGBA", (400, 400), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rounded_rectangle([8, 8, 391, 391], radius=48, fill=(96, 140, 72, 255), outline=(52, 80, 40, 255), width=10)
    fv = view(tex).crop((2, 0, 38, 46))  # upper body portrait
    big = fv.resize((36 * 9, 46 * 9), Image.NEAREST)
    im.alpha_composite(big, (38, 400 - 46 * 9 - 10 + 30))
    return im

if __name__ == "__main__":
    ent = os.path.join(OUT, "entity/guard"); os.makedirs(ent, exist_ok=True)
    for v in range(7):
        villager_guard(v).save(os.path.join(ent, f"guard_{v}.png"))
        steve_guard(v).save(os.path.join(ent, f"guard_steve_{v}.png"))
    g = os.path.join(OUT, "gui"); os.makedirs(os.path.join(g, "sprites/following"), exist_ok=True); os.makedirs(os.path.join(g, "sprites/patrolling"), exist_ok=True)
    inventory_gui().save(os.path.join(g, "inventory.png"))
    button(True, False, "follow").save(os.path.join(g, "sprites/following/following.png"))
    button(True, True, "follow").save(os.path.join(g, "sprites/following/following_highlighted.png"))
    button(False, False, "follow").save(os.path.join(g, "sprites/following/not_following.png"))
    button(False, True, "follow").save(os.path.join(g, "sprites/following/not_following_highlighted.png"))
    button(True, False, "patrol").save(os.path.join(g, "sprites/patrolling/patrolling1.png"))
    button(True, True, "patrol").save(os.path.join(g, "sprites/patrolling/patrolling2.png"))
    button(False, False, "patrol").save(os.path.join(g, "sprites/patrolling/notpatrolling1.png"))
    button(False, True, "patrol").save(os.path.join(g, "sprites/patrolling/notpatrolling2.png"))
    os.makedirs(os.path.join(OUT, "item"), exist_ok=True)
    spawn_egg().save(os.path.join(OUT, "item/guard_spawn_egg.png"))
    icon(villager_guard(0)).save(os.path.join(OUT, "icon.png"))
