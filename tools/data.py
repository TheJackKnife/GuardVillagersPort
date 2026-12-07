"""Fresh, independently written data files for the guard (no copied content)."""
import json, os, sys
R = sys.argv[1]
def w(p, obj):
    p = os.path.join(R, p); os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, "w").write(json.dumps(obj, indent=2) + "\n")
def pick(weights):
    return {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [
        ({"type": "minecraft:empty", "weight": wt} if n is None else {"type": "minecraft:item", "name": n, "weight": wt})
        for n, wt in weights]}]}
lt = "data/guardvillagers/loot_table/entities/"
w(lt + "guard_main_hand.json", pick([("minecraft:iron_sword", 1), ("minecraft:crossbow", 1)]))
w(lt + "guard_off_hand.json", pick([(None, 3), ("minecraft:shield", 2)]))
for slot, name in [("helmet", "helmet"), ("chestplate", "chestplate"), ("legs", "leggings"), ("feet", "boots")]:
    w(lt + f"guard_{slot}.json", pick([(None, 70), (f"minecraft:chainmail_{name}", 14), (f"minecraft:leather_{name}", 8),
                                        (f"minecraft:iron_{name}", 6), (f"minecraft:golden_{name}", 2)]))
w(lt + "guard_entity.json", {"type": "minecraft:entity", "pools": []})
w("assets/guardvillagers/sounds.json", {
    "entity.guard.ambient": {"subtitle": "subtitles.entity.guard.ambient", "sounds": [{"name": "mob/villager/idle1", "pitch": 0.9}, {"name": "mob/villager/idle2", "pitch": 0.9}, {"name": "mob/villager/idle3", "pitch": 0.9}]},
    "entity.guard.hurt": {"subtitle": "subtitles.entity.guard.hurt", "sounds": [{"name": "mob/villager/hit1", "pitch": 0.9}, {"name": "mob/villager/hit2", "pitch": 0.9}, {"name": "mob/villager/hit3", "pitch": 0.9}]},
    "entity.guard.death": {"subtitle": "subtitles.entity.guard.death", "sounds": [{"name": "mob/villager/death", "pitch": 0.9}]},
})
w("assets/guardvillagers/lang/en_us.json", {
    "entity.guardvillagers.guard": "Guard",
    "item.guardvillagers.guard_spawn_egg": "Guard Spawn Egg",
    "subtitles.entity.guard.ambient": "Guard grumbles",
    "subtitles.entity.guard.hurt": "Guard hurts",
    "subtitles.entity.guard.death": "Guard dies",
})
w("assets/guardvillagers/items/guard_spawn_egg.json", {"model": {"type": "minecraft:model", "model": "guardvillagers:item/guard_spawn_egg"}})
w("assets/guardvillagers/models/item/guard_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "guardvillagers:item/guard_spawn_egg"}})
