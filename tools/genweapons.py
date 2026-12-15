#!/usr/bin/env python3
"""Generates the player weapon items: textures, item models and WeaponData.java. Run from repo root: python3 tools/genweapons.py"""
import os, colorsys, hashlib
from PIL import Image, ImageDraw
R = "src/main/resources/assets/doomslayer"
# kind: (damage, cooldown ticks, shape)
K = {"sword": (7, 12, "sword"), "axe": (9, 18, "axe"), "hammer": (10, 24, "hammer"), "knife": (5, 6, "knife"), "spear": (7, 14, "spear"), "fist": (6, 8, "fist"),
     "saw": (8, 4, "saw"), "pistol": (5, 8, "pistol"), "smg": (3, 2, "smg"), "rifle": (6, 6, "rifle"), "shotgun": (3, 22, "shotgun"), "sniper": (16, 40, "sniper"),
     "minigun": (3, 1, "minigun"), "energy": (6, 8, "energy"), "beam": (12, 30, "beam"), "launcher": (10, 40, "launcher"), "grenade": (9, 30, "grenade"),
     "bow": (7, 20, "bow"), "magic": (7, 16, "wand"), "pull": (3, 30, "hook"), "heal": (0, 40, "medkit"), "shield": (0, 160, "shield"), "cloak": (0, 200, "cloak"),
     "glow": (0, 120, "sensor"), "flame": (2, 2, "flame"), "bio": (4, 20, "bio")}
W = {}
def reg(kind, ids):
    for i in ids.split(): W[i] = kind
reg("sword", "sword katana kusabimaru sabimaru energy_sword doom_blade mea_culpa ruego sarmiento centella veredicto greatsword biggoron crucible dekustick")
reg("axe", "axe mace flail ballchain club"); reg("hammer", "hammer gravity_hammer wrench crowbar")
reg("knife", "knife real_knife shiv needle nail pan umbrella flashlight skewer")
reg("spear", "spear impaler"); reg("fist", "knuckle gauntlet berserk"); reg("saw", "chainsaw saw")
reg("pistol", "pistol usp glock m9 m6 m6g magnum deagle python hand_cannon sidekick boltshot m90 ppistol ppistol_l plasma_pistol pulse_pistol penguin")
reg("smg", "smg smg1 smg_l mp5 machinegun m249 chaingun chainshot cball repeater")
reg("rifle", "ar ar2 br br55 br75 br85 ma37 ma40 ma5 ma5b ma5c carbine dmr rifle vk78 m40a1 spiker suppressor pulse prifle prifle_l pr pp lightrifle bpr bruteshot gun gl")
reg("shotgun", "shotgun cshotgun combat_shotgun super_shotgun supershotgun sshotgun ssg spas12 scattershot mauler mauler_l zpg shredder mangler")
reg("sniper", "sniper srs99 railgun gauss shock_rifle beamrifle splaser tau designator seeker")
reg("minigun", "minigun heavy_cannon accelerator")
reg("energy", "plasma plasma_l plasma_rifle pulverizer ravager cutter emitter wall_emitter contact static disruptor displacer unmaker1 unmaker2 unmaker3 needler needler_l fuelrod cindershot focus incin")
reg("beam", "beam binary laser egon bfg vortex hydra har")
reg("launcher", "rocket rocket_launcher rpg spnkr missilepod")
reg("grenade", "frag grenade pgrenade plasma_nade pnade satchel sticky spikenade xen_grenade bomb firebomb tripmine detonator jar boomerang flare")
reg("bow", "bow crossbow slingshot ballista javelin hookshot")
reg("magic", "wand rod book slate soulcube bugbait")
reg("pull", "hook grabber gravgun gravgun_blue force line barnacle")
reg("energy", "cycler"); reg("saw", "ripper"); reg("hammer", "stunstick")
reg("heal", "medkit syringe resin"); reg("shield", "shield shield_spin"); reg("cloak", "shroud turret sentinel manhack")
reg("glow", "sensor radio"); reg("flame", "flame flamer"); reg("bio", "snark spore hivehand roach")
NAMES = {"ma5c": "MA5C Assault Rifle", "ma5b": "MA5B Assault Rifle", "ma37": "MA37 Assault Rifle", "ma40": "MA40 Assault Rifle", "ma5": "MA5 Assault Rifle", "br55": "BR55 Battle Rifle", "br75": "BR75 Battle Rifle", "br85": "BR85 Battle Rifle", "br": "Battle Rifle", "m6": "M6 Magnum", "m6g": "M6G Magnum", "m9": "M9 Pistol", "m90": "M90 Shotgun", "m249": "M249 SAW", "m40a1": "M40A1 Sniper", "srs99": "SRS99 Sniper", "vk78": "VK78 Commando", "spas12": "SPAS-12", "smg1": "SMG1", "ar2": "AR2 Pulse Rifle", "usp": "USP Match", "mp5": "MP5", "bfg": "BFG 9000", "tau": "Tau Cannon", "egon": "Gluon Gun", "rpg": "RPG", "spnkr": "SPNKr Rocket Launcher", "zpg": "ZPG", "har": "HAR", "ssg": "Super Shotgun", "gl": "Grenade Launcher", "pp": "Plasma Pistol", "pr": "Plasma Rifle", "bpr": "Beam Pistol", "dmr": "DMR", "ar": "Assault Rifle", "kusabimaru": "Kusabimaru", "mea_culpa": "Mea Culpa", "gravgun": "Gravity Gun", "gravgun_blue": "Zero-Point Energy Field Manipulator", "gun": "Gun", "equip": "Equipment", "pnade": "Plasma Grenade", "pgrenade": "Pulse Grenade", "plasma_nade": "Plasma Grenade", "xen_grenade": "Xen Grenade", "ppistol": "Plasma Pistol", "ppistol_l": "Plasma Pistol (L)", "prifle": "Plasma Rifle", "prifle_l": "Plasma Rifle (L)", "smg_l": "SMG (L)", "needler_l": "Needler (L)", "mauler_l": "Mauler (L)", "plasma_l": "Plasma (L)", "sshotgun": "Super Shotgun", "cshotgun": "Combat Shotgun", "doom_blade": "Doom Blade", "unmaker1": "Unmaker (I)", "unmaker2": "Unmaker (II)", "unmaker3": "Unmaker (III)", "hivehand": "Hivehand", "dekustick": "Deku Stick", "biggoron": "Biggoron Sword"}
def rgb(i, kind):
    h = int(hashlib.md5(i.encode()).hexdigest()[:6], 16)
    base = {"sword": .58, "axe": .08, "hammer": .07, "knife": .6, "spear": .55, "fist": .0, "saw": .1, "energy": .5 + (h % 40) / 100, "beam": (h % 100) / 100, "magic": .75, "heal": .0, "bio": .3, "flame": .06, "grenade": .33 + (h % 20) / 100}.get(kind, .62)
    sat = .75 if kind in ("energy", "beam", "magic", "flame", "bio") else .12 + (h >> 8) % 20 / 100
    return tuple(int(c * 255) for c in colorsys.hsv_to_rgb(base % 1, sat, .85))
def icon(i, kind):
    shape = K[kind][2]; c = rgb(i, kind); d = (c[0] // 2, c[1] // 2, c[2] // 2); l = tuple(min(255, x + 70) for x in c)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); p = im.load(); dr = ImageDraw.Draw(im); O = (20, 20, 24, 255); wood = (110, 72, 40, 255); metal = (150, 155, 165, 255); dm = (80, 84, 92, 255)
    def px(x, y, col):
        if 0 <= x < 16 and 0 <= y < 16: p[x, y] = col
    def diag(n, x0, y0, col, w=1):
        for k in range(n):
            for t in range(w): px(x0 + k + t, y0 - k, col)
    def rect(x0, y0, x1, y1, col): dr.rectangle([x0, y0, x1, y1], fill=col)
    if shape in ("sword", "knife", "spear", "saw"):
        n = {"sword": 11, "knife": 7, "spear": 12, "saw": 8}[shape]; diag(n, 3, 12, O, 3); diag(n, 3, 12, c, 2) ; diag(n, 4, 11, l, 1)
        if shape != "spear": diag(3, 1, 14, wood); px(2, 12, O); px(4, 10, O); diag(3, 3, 9, metal, 1) if shape == "sword" else None
        else: diag(8, 1, 14, wood, 1); diag(4, 10, 6, metal, 3)
    elif shape in ("axe", "hammer"):
        diag(11, 2, 13, wood, 2)
        if shape == "axe": rect(8, 1, 13, 6, O); rect(9, 2, 12, 5, c); rect(9, 2, 10, 3, l)
        else: rect(7, 1, 14, 6, O); rect(8, 2, 13, 5, c); rect(8, 2, 13, 2, l)
    elif shape == "fist": rect(3, 4, 12, 12, O); rect(4, 5, 11, 11, c); rect(4, 5, 11, 6, l)
    elif shape in ("pistol", "smg", "rifle", "shotgun", "sniper", "minigun", "energy", "beam", "launcher", "flame", "sensor"):
        ln = {"pistol": 8, "smg": 9, "rifle": 13, "shotgun": 13, "sniper": 14, "minigun": 11, "energy": 10, "beam": 12, "launcher": 14, "flame": 10, "sensor": 8}[shape]
        x0 = 1 if ln > 10 else 3; y = 5 if shape != "launcher" else 4; th = 3 if shape in ("launcher", "minigun", "beam") else 2
        rect(x0, y, x0 + ln, y + th, O); rect(x0 + 1, y + 1, x0 + ln - 1, y + th - 1, dm if shape in ("pistol", "smg", "rifle", "shotgun", "sniper") else c)
        rect(x0 + 1, y + 1, x0 + ln - 1, y + 1, metal if shape not in ("energy", "beam", "flame") else l)
        gx = x0 + 2; rect(gx, y + th, gx + 2, y + th + 4, O); rect(gx + 1, y + th, gx + 1, y + th + 3, wood)
        if shape in ("rifle", "sniper", "shotgun", "smg"): rect(x0 + ln - 5, y + th, x0 + ln - 4, y + th + 2, dm)
        if shape in ("energy", "beam", "flame"): px(x0 + ln + 1, y + 1, l); px(x0 + ln + 1, y, c)
        if shape == "sniper": rect(x0 + 4, y - 2, x0 + 8, y - 1, O)
    elif shape == "grenade": dr.ellipse([3, 4, 12, 13], fill=O); dr.ellipse([4, 5, 11, 12], fill=c); rect(6, 2, 9, 4, O); rect(7, 2, 8, 3, metal); px(5, 6, l); px(6, 6, l)
    elif shape == "bow":
        for k in range(12): px(3 + (k if k < 6 else 11 - k) // 2 + 3, 2 + k, wood)
        for k in range(12): px(11, 2 + k, (230, 230, 220, 255)) if k > 0 else None
        diag(9, 2, 13, metal, 1)
    elif shape == "wand": diag(12, 2, 14, wood, 1); dr.ellipse([9, 0, 14, 5], fill=O); dr.ellipse([10, 1, 13, 4], fill=c); px(10, 1, l)
    elif shape == "hook": diag(7, 2, 14, wood, 1); dr.arc([7, 1, 14, 8], 0, 270, fill=metal, width=2); px(13, 8, O)
    elif shape == "medkit": rect(2, 4, 13, 12, O); rect(3, 5, 12, 11, (235, 235, 235, 255)); rect(7, 6, 8, 10, (200, 40, 40, 255)); rect(5, 8, 10, 8, (200, 40, 40, 255))
    elif shape == "shield": dr.polygon([(2, 2), (13, 2), (13, 9), (7, 15), (2, 9)], fill=O); dr.polygon([(3, 3), (12, 3), (12, 8), (7, 13), (3, 8)], fill=c); rect(7, 3, 8, 12, l)
    elif shape == "cloak": dr.polygon([(8, 1), (14, 14), (2, 14)], fill=O); dr.polygon([(8, 3), (12, 13), (4, 13)], fill=d); px(8, 4, l)
    elif shape == "bio": dr.ellipse([3, 3, 12, 12], fill=O); dr.ellipse([4, 4, 11, 11], fill=c); px(6, 6, l); px(9, 8, d)
    return im
def title(i): return NAMES.get(i, " ".join(w.capitalize() for w in i.split("_")))
os.makedirs(R + "/textures/item/weapon", exist_ok=True); os.makedirs(R + "/models/item", exist_ok=True)
rows = []
for i, kind in sorted(W.items()):
    icon(i, kind).save(f"{R}/textures/item/weapon/{i}.png")
    parent = "minecraft:item/handheld" if K[kind][2] in ("sword", "knife", "spear", "saw", "axe", "hammer", "hook", "wand") else "minecraft:item/generated"
    open(f"{R}/models/item/weapon_{i}.json", "w").write('{"parent":"%s","textures":{"layer0":"doomslayer:item/weapon/%s"}}' % (parent, i))
    c = rgb(i, kind); rows.append('        new String[] {"%s", "%s", "%s", "%d"}' % (i, kind, title(i).replace('"', ''), (c[0] << 16) | (c[1] << 8) | c[2]))
open("src/main/java/com/doomslayer/item/WeaponData.java", "w").write("package com.doomslayer.item;\n\n/** GENERATED by tools/genweapons.py: {id, kind, display name, tint rgb} for every weapon the protagonists use. */\npublic final class WeaponData {\n    private WeaponData() {}\n    public static final String[][] ALL = {\n" + ",\n".join(rows) + "\n    };\n}\n")
dump = [l.split("\t")[0] for l in open("/tmp/wd.tsv")]
print("unclassified:", [x for x in dump if x not in W and x not in ("none", "equip")]); print("items:", len(W))
