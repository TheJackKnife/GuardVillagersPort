import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image, ImageDraw
import gen
src, out = sys.argv[1], sys.argv[2]
S = 10
names = ["Plains", "Desert", "Savanna", "Swamp", "Jungle", "Taiga", "Snowy"]
S = 5
sheet = Image.new("RGBA", (7 * 3 * 40 * S // 1 + 60, 70 * S + 560), (58, 62, 70, 255)); d = ImageDraw.Draw(sheet)
for v in range(7):
    tex = Image.open(f"{src}/entity/guard/guard_{v}.png")
    for k, side in enumerate(("front", "side", "back")):
        fv = gen.view(tex, side).resize((40 * S, 70 * S), Image.NEAREST)
        sheet.alpha_composite(fv, (20 + (v * 3 + k) * 38 * S, 40))
    d.text((20 + v * 3 * 38 * S + 10, 12), f"{v}: {names[v]} (front / side / back)", fill=(255, 255, 255))
y = 70 * S + 90
gui = Image.open(f"{src}/gui/inventory.png").crop((0, 0, 176, 166)).resize((176 * 2, 166 * 2), Image.NEAREST)
sheet.alpha_composite(gui, (20, y)); d.text((20, y - 20), "Guard inventory screen", fill=(255, 255, 255))
x = 420
for i, n in enumerate(["following/following", "following/following_highlighted", "following/not_following", "following/not_following_highlighted",
                       "patrolling/patrolling1", "patrolling/patrolling2", "patrolling/notpatrolling1", "patrolling/notpatrolling2"]):
    b = Image.open(f"{src}/gui/sprites/{n}.png").resize((80, 72), Image.NEAREST)
    sheet.alpha_composite(b, (x + (i % 4) * 100, y + (i // 4) * 110)); d.text((x + (i % 4) * 100, y + (i // 4) * 110 + 76), n.split('/')[1], fill=(255, 255, 255))
egg = Image.open(f"{src}/item/guard_spawn_egg.png").resize((128, 128), Image.NEAREST)
sheet.alpha_composite(egg, (x + 420, y)); d.text((x + 420, y - 20), "Spawn egg", fill=(255, 255, 255))
ic = Image.open(f"{src}/icon.png").resize((200, 200), Image.NEAREST)
sheet.alpha_composite(ic, (x + 600, y)); d.text((x + 600, y - 20), "Mod icon", fill=(255, 255, 255))
st = Image.open(f"{src}/entity/guard/guard_steve_0.png").resize((256, 256), Image.NEAREST)
sheet.alpha_composite(st, (x + 840, y)); d.text((x + 840, y - 20), "Steve-style option (raw texture)", fill=(255, 255, 255))
sheet.save(out)
