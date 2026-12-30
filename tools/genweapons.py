#!/usr/bin/env python3
"""Generates the player weapon items: icons, item models, lang files and WeaponData.java. Run from the repo root: python3 tools/genweapons.py
Icons are original, generic shapes per weapon type (colour and proportions vary by id). To add or re-tune a weapon edit C / OVERRIDE / reg(...) and re-run."""
import colorsys, hashlib, json, os, re
from pathlib import Path
from PIL import Image
R = "src/main/resources/assets/doomslayer"

# class: icon, mode, dmg, rate (ticks between uses), magazine (0 = none), reload ticks, pellets, spread, range
C = {
    "sword": ("sword", "BLADE", 7, 12, 0, 0, 1, 0, 3.4), "greatsword": ("greatsword", "HEAVY", 11, 22, 0, 0, 1, 0, 4), "knife": ("knife", "BLADE", 4.5, 7, 0, 0, 1, 0, 2.8),
    "spear": ("spear", "BLADE", 7, 16, 0, 0, 1, 0, 4.6), "axe": ("axe", "HEAVY", 10, 22, 0, 0, 1, 0, 3.4), "hammer": ("hammer", "HEAVY", 11, 24, 0, 0, 1, 0, 3.4),
    "club": ("club", "HEAVY", 8, 16, 0, 0, 1, 0, 3.2), "flail": ("flail", "HEAVY", 9, 20, 0, 0, 1, 0, 4.4), "fist": ("fist", "BLADE", 5, 7, 0, 0, 1, 0, 2.8), "saw": ("saw", "SAW", 3, 3, 0, 0, 1, 0, 3),
    "pistol": ("pistol", "BULLET", 5, 6, 12, 25, 1, .015, 48), "magnum": ("magnum", "BULLET", 10, 12, 8, 35, 1, .008, 56), "smg": ("smg", "BULLET", 1.8, 2, 40, 40, 1, .05, 36),
    "rifle": ("rifle", "BULLET", 3, 3, 32, 40, 1, .025, 56), "precision": ("dmr", "BULLET", 7, 9, 12, 40, 1, .004, 80), "minigun": ("minigun", "BULLET", 1.5, 1, 120, 80, 1, .06, 48),
    "shotgun": ("shotgun", "BULLET", 2, 16, 8, 45, 8, .11, 18), "doublebarrel": ("doublebarrel", "BULLET", 1.6, 8, 2, 45, 14, .16, 14), "sniper": ("sniper", "RAIL", 20, 25, 4, 50, 1, 0, 96),
    "rail": ("rail", "RAIL", 22, 30, 3, 60, 1, 0, 96), "beam": ("beam", "BEAM", 2.5, 2, 50, 60, 1, 0, 28),
    "plasma": ("plasma", "BOLT", 4, 4, 30, 45, 1, .02, 48), "plasmapistol": ("plasmapistol", "BOLT", 5, 7, 16, 30, 1, .01, 48), "needler": ("needler", "SEEK", 3, 3, 24, 45, 1, .05, 40),
    "cannon": ("cannon", "BURST", 12, 18, 5, 50, 1, .01, 48), "launcher": ("launcher", "ROCKET", 22, 22, 3, 60, 1, 0, 64), "nadelauncher": ("nadelauncher", "NADE", 13, 14, 6, 60, 1, .01, 40),
    "bigcannon": ("bigcannon", "NOVA", 55, 30, 1, 200, 1, 0, 64), "grenade": ("grenade", "NADE", 16, 20, 3, 100, 1, 0, 24), "bow": ("bow", "ARROW", 9, 18, 0, 0, 1, .004, 64), "crossbow": ("crossbow", "ARROW", 14, 28, 0, 0, 1, 0, 72),
    "sling": ("sling", "ARROW", 5, 10, 0, 0, 1, .01, 40), "disc": ("disc", "DISC", 7, 16, 0, 0, 1, 0, 30), "wand": ("wand", "SEEK", 8, 16, 0, 0, 1, 0, 40), "book": ("book", "SEEK", 9, 18, 0, 0, 1, 0, 40),
    "critter": ("critter", "SEEK", 7, 14, 5, 80, 1, .05, 40), "flame": ("flame", "FLAME", 1.5, 2, 60, 60, 1, 0, 7), "hook": ("hook", "HOOK", 3, 20, 0, 0, 1, 0, 26), "grav": ("grav", "GRAV", 9, 16, 0, 0, 1, 0, 20),
    "force": ("force", "PUSH", 7, 18, 6, 50, 1, 0, 8), "freeze": ("tablet", "FREEZE", 3, 80, 0, 0, 1, 0, 28), "strike": ("beacon", "STRIKE", 40, 500, 0, 0, 1, 0, 80), "heal": ("medkit", "HEAL", 8, 400, 0, 0, 1, 0, 0),
    "guard": ("shield", "GUARD", 5, 14, 0, 0, 1, 0, 3), "barrier": ("barrier", "BARRIER", 0, 500, 0, 0, 1, 0, 0), "cloak": ("cloak", "CLOAK", 0, 500, 0, 0, 1, 0, 0), "scan": ("scanner", "SCAN", 0, 200, 0, 0, 1, 0, 32),
    "extinguisher": ("extinguisher", "FOAM", 2.5, 4, 24, 52, 1, 0, 7),
}
W = {"extinguisher": "extinguisher"}
def reg(cls, ids):
    for i in ids.split():
        assert i not in W, i
        W[i] = cls
reg("sword", "sword katana kusabimaru sabimaru energy_sword doom_blade mea_culpa ruego sarmiento centella nail crucible"); reg("greatsword", "greatsword biggoron"); reg("knife", "knife real_knife shiv needle")
reg("spear", "spear impaler"); reg("axe", "axe"); reg("hammer", "hammer gravity_hammer veredicto"); reg("club", "club crowbar wrench stunstick pan flashlight dekustick umbrella mace"); reg("flail", "flail ballchain")
reg("fist", "knuckle gauntlet berserk"); reg("saw", "chainsaw saw shield_spin")
reg("pistol", "pistol usp glock m9 m6 m6g sidekick gun"); reg("magnum", "magnum deagle python hand_cannon"); reg("smg", "smg smg1 smg_l mp5")
reg("rifle", "ar ar2 ma37 ma40 ma5 ma5b ma5c rifle vk78 machinegun suppressor pulse heavy_cannon har cycler"); reg("precision", "br br55 br75 br85 dmr carbine lightrifle")
reg("minigun", "minigun chaingun turret m249 pulverizer"); reg("shotgun", "shotgun cshotgun combat_shotgun spas12 m90 scattershot mauler mauler_l boltshot mangler"); reg("doublebarrel", "super_shotgun supershotgun sshotgun ssg")
reg("sniper", "sniper srs99 m40a1 seeker"); reg("rail", "railgun gauss binary beamrifle beam splaser tau vortex shock_rifle skewer"); reg("beam", "laser egon sentinel focus contact")
reg("plasma", "plasma plasma_l plasma_rifle prifle prifle_l pr bpr repeater spiker accelerator static cutter shredder roach hivehand"); reg("plasmapistol", "plasma_pistol pp ppistol ppistol_l pulse_pistol disruptor"); reg("needler", "needler needler_l")
reg("cannon", "ravager cindershot fuelrod unmaker1 unmaker2 unmaker3 displacer cball line"); reg("launcher", "rocket rocket_launcher rpg spnkr missilepod hydra incin"); reg("nadelauncher", "gl bruteshot zpg chainshot"); reg("bigcannon", "bfg")
reg("grenade", "frag grenade pgrenade plasma_nade pnade satchel sticky spikenade xen_grenade bomb firebomb tripmine detonator resin spore"); reg("bow", "bow"); reg("crossbow", "crossbow ballista javelin"); reg("sling", "slingshot")
reg("disc", "boomerang ripper"); reg("wand", "wand rod soulcube"); reg("book", "book"); reg("critter", "snark penguin manhack bugbait"); reg("flame", "flame flamer"); reg("hook", "hook hookshot grabber barnacle"); reg("grav", "gravgun gravgun_blue")
reg("force", "force jar"); reg("freeze", "slate"); reg("strike", "designator radio flare"); reg("heal", "medkit syringe"); reg("guard", "shield"); reg("barrier", "emitter wall_emitter"); reg("cloak", "shroud"); reg("scan", "sensor")
# per-weapon tuning on top of the class: dmg / rate / mag / reload / pellets / spread / range
OVERRIDE = {
    "gravity_hammer": dict(dmg=14, rate=30), "energy_sword": dict(dmg=10, rate=14, range=4.4), "crucible": dict(dmg=13, rate=20, range=4), "katana": dict(dmg=6.5, rate=10), "nail": dict(dmg=5.5, rate=9), "biggoron": dict(dmg=13, rate=26), "pan": dict(dmg=7, rate=13),
    "stunstick": dict(dmg=6.5, rate=12), "flashlight": dict(dmg=4, rate=11), "dekustick": dict(dmg=5, rate=12), "berserk": dict(dmg=8, rate=10), "glock": dict(dmg=4, rate=4, mag=17), "usp": dict(dmg=5, rate=5, mag=18), "deagle": dict(dmg=11, rate=13, mag=7),
    "python": dict(dmg=13, rate=16, mag=6, reload=45), "hand_cannon": dict(dmg=12, rate=16, mag=6), "ma5b": dict(dmg=2.4, rate=2, mag=60, reload=50), "ma40": dict(mag=36), "ar2": dict(dmg=3.4, mag=30), "heavy_cannon": dict(dmg=4.5, rate=4, mag=40, reload=50), "har": dict(dmg=4, rate=4, mag=36),
    "m249": dict(dmg=2.2, rate=2, mag=80), "chaingun": dict(dmg=1.9, rate=2, mag=100), "turret": dict(dmg=2.2, rate=2, mag=150, reload=120), "dmr": dict(mag=15), "carbine": dict(dmg=5.5, rate=6, mag=18), "scattershot": dict(mag=5, pellets=10), "mangler": dict(dmg=11, rate=12, mag=8, pellets=1, spread=.01, range=40),
    "boltshot": dict(dmg=3, pellets=5, rate=12, mag=10, spread=.05, range=24), "spas12": dict(mag=6, dmg=2.3), "skewer": dict(dmg=30, mag=1, reload=60), "splaser": dict(dmg=36, rate=40, mag=2, reload=90), "gauss": dict(dmg=18, rate=20, mag=5), "tau": dict(dmg=14, rate=14, mag=6),
    "binary": dict(dmg=34, rate=36, mag=2, reload=80), "shock_rifle": dict(dmg=17, rate=16, mag=4), "spnkr": dict(dmg=26, mag=2, reload=70), "rpg": dict(dmg=28, mag=1, reload=50), "hydra": dict(dmg=10, rate=9, mag=6), "missilepod": dict(dmg=12, rate=8, mag=8, reload=90), "incin": dict(dmg=34, mag=1, reload=70),
    "unmaker2": dict(dmg=15), "unmaker3": dict(dmg=18), "zpg": dict(dmg=18, rate=24, mag=2), "satchel": dict(dmg=22, mag=1), "plasma_nade": dict(dmg=18, mag=2), "resin": dict(dmg=10), "boomerang": dict(dmg=6), "ripper": dict(dmg=9, rate=20),
    "cutter": dict(dmg=7, rate=8, mag=10), "javelin": dict(dmg=18, rate=34), "ballista": dict(dmg=20, rate=36), "syringe": dict(dmg=5, rate=240), "flare": dict(dmg=30, rate=400),
}
NAMES = {"ma5c": "MA5C Assault Rifle", "ma5b": "MA5B Assault Rifle", "ma37": "MA37 Assault Rifle", "ma40": "MA40 Assault Rifle", "ma5": "MA5 Assault Rifle", "br55": "BR55 Battle Rifle", "br75": "BR75 Battle Rifle", "br85": "BR85 Battle Rifle", "br": "Battle Rifle", "m6": "M6 Magnum", "m6g": "M6G Magnum", "m9": "M9 Pistol", "m90": "M90 Shotgun", "m249": "M249 SAW", "m40a1": "M40A1 Sniper", "srs99": "SRS99 Sniper", "vk78": "VK78 Commando", "spas12": "SPAS-12", "smg1": "SMG1", "ar2": "AR2 Pulse Rifle", "usp": "USP Match", "mp5": "MP5", "bfg": "BFG 9000", "tau": "Tau Cannon", "egon": "Gluon Gun", "rpg": "RPG", "spnkr": "SPNKr Rocket Launcher", "zpg": "ZPG", "har": "HAR", "ssg": "Super Shotgun", "gl": "Grenade Launcher", "pp": "Plasma Pistol", "pr": "Plasma Rifle", "bpr": "Beam Pistol", "dmr": "DMR", "ar": "Assault Rifle", "kusabimaru": "Kusabimaru", "mea_culpa": "Mea Culpa", "gravgun": "Gravity Gun", "gravgun_blue": "Zero-Point Energy Field Manipulator", "gun": "Gun", "equip": "Equipment", "pnade": "Plasma Grenade", "pgrenade": "Pulse Grenade", "plasma_nade": "Plasma Grenade", "xen_grenade": "Xen Grenade", "ppistol": "Plasma Pistol", "ppistol_l": "Plasma Pistol (L)", "prifle": "Plasma Rifle", "prifle_l": "Plasma Rifle (L)", "smg_l": "SMG (L)", "needler_l": "Needler (L)", "mauler_l": "Mauler (L)", "plasma_l": "Plasma (L)", "sshotgun": "Super Shotgun", "cshotgun": "Combat Shotgun", "doom_blade": "Doom Blade", "unmaker1": "Unmaker (I)", "unmaker2": "Unmaker (II)", "unmaker3": "Unmaker (III)", "hivehand": "Hivehand", "dekustick": "Deku Stick", "biggoron": "Biggoron Sword"}

def h(i, k=0): return hashlib.md5((i + str(k)).encode()).digest()[0]
HUE = {"flame": .06, "medkit": .99, "grenade": .28, "bigcannon": .36, "launcher": .09, "nadelauncher": .12, "critter": .3, "hook": .1, "grav": .07, "tablet": .52, "beacon": .02, "barrier": .55, "scanner": .48, "cloak": .76, "book": .8, "disc": .1}
def tint(i, icon):  # accent / energy colour, stable per id
    if icon == "extinguisher": return (147, 218, 243)
    hue = (HUE.get(icon, h(i) / 255) + (h(i, 1) - 128) / 1800) % 1
    return tuple(int(c * 255) for c in colorsys.hsv_to_rgb(hue, .72, .95))
def mix(a, b, t): return tuple(int(x + (y - x) * t) for x, y in zip(a, b))

STEEL, DARK, WOOD = (172, 180, 194), (74, 79, 92), (126, 84, 50)
def icon(i, shape):
    """16x16: parts are painted flat, then lit from the top left and given a dark outline, so every icon shares one look"""
    a = tint(i, shape); g = {}; v = h(i, 2) % 3
    metal = mix(STEEL, a, .12 + v * .06); body = mix(DARK, a, .10 + v * .08)
    def px(x, y, c, lit=True):
        if 1 <= x <= 14 and 1 <= y <= 14: g[(x, y)] = (c, lit)
    def rect(x0, y0, x1, y1, c, lit=True):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1): px(x, y, c, lit)
    def diag(x, y, n, c, w=1, lit=True):  # up-right
        for k in range(n):
            for t in range(w): px(x + k + t, y - k, c, lit)
    def disc(cx, cy, r, c, lit=True):
        for x in range(16):
            for y in range(16):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r: px(x, y, c, lit)
    def gun(x0, x1, y, th, c=body, grip=4, mag=0, stock=0, glow=0):
        rect(x0, y, x1, y + th - 1, c); rect(x0 + 4, y, x1, y, metal)
        for k in range(3): rect(x0 + grip - k // 2, y + th + k, x0 + grip + 1 - k // 2, y + th + k, WOOD if v == 0 else DARK)
        if mag: rect(x0 + grip + 3, y + th, x0 + grip + 4, y + th + mag - 1, mix(DARK, a, .35))
        if stock: rect(1, y + 1, x0, y + 2, WOOD if v == 0 else body); rect(1, y + 2, 2, y + 3, WOOD if v == 0 else body)
        for k in range(glow): px(x0 + 5 + k * 2, y + th // 2, a, False)
    s = shape
    if s == "sword": diag(4, 11, 10, metal, 2); diag(5, 11, 9, mix(metal, a, .55)); diag(1, 14, 3, WOOD); [px(3 + k, 9 + k, a) for k in range(-1, 4)]
    elif s == "greatsword": diag(4, 11, 10, metal, 3); diag(5, 11, 9, mix(metal, a, .5)); diag(1, 14, 3, WOOD, 2); [px(2 + k, 8 + k, a) for k in range(0, 6)]
    elif s == "knife": diag(6, 9, 6, metal, 2); diag(3, 12, 3, WOOD, 2); px(5, 9, a); px(6, 10, a)
    elif s == "spear": diag(1, 14, 10, WOOD); diag(10, 5, 4, metal, 2); px(9, 4, a); px(11, 6, a); px(10, 4, metal)
    elif s == "axe": diag(2, 14, 10, WOOD, 1); [rect(8 + k // 2, 2 + k, 13 - (k > 3), 2 + k, metal) for k in range(6)]; rect(12, 3, 13, 6, mix(metal, a, .5))
    elif s == "hammer": diag(2, 14, 9, WOOD, 1); [rect(7 + k, 2 + k, 10 + k, 3 + k, metal) for k in range(4)]; px(10, 5, a, False); px(9, 4, a, False)
    elif s == "club": diag(2, 13, 5, WOOD, 2); diag(6, 9, 7, metal, 2); diag(10, 5, 3, a, 2)
    elif s == "flail": diag(2, 14, 6, WOOD, 1); px(8, 8, metal); px(9, 8, metal); px(9, 6, metal); disc(11, 4, 2.4, metal); px(11, 1, a); px(14, 4, a); px(8, 3, a)
    elif s == "fist": rect(3, 5, 11, 11, metal); rect(4, 12, 9, 13, body); [rect(4 + 2 * k, 4, 4 + 2 * k, 6, a) for k in range(4)]; rect(12, 7, 12, 10, body)
    elif s == "saw": rect(1, 7, 6, 11, a); rect(2, 5, 5, 6, DARK); rect(7, 8, 14, 10, metal); [px(7 + 2 * k, 7, STEEL) for k in range(4)]; [px(8 + 2 * k, 11, STEEL) for k in range(4)]
    elif s == "pistol": gun(3, 11, 5, 3, grip=1); px(11, 4, metal)
    elif s == "magnum": gun(2, 13, 5, 2, grip=1); disc(6, 7, 1.5, metal); px(13, 4, a)
    elif s == "smg": gun(3, 12, 5, 3, grip=2, mag=5); px(2, 6, body)
    elif s == "rifle": gun(4, 13, 5, 3, grip=2, mag=4, stock=1); rect(6, 4, 9, 4, DARK); px(8, 6, a, False)
    elif s == "dmr": gun(4, 14, 6, 2, grip=1, mag=3, stock=1); rect(6, 3, 10, 4, DARK); px(10, 3, a, False)
    elif s == "sniper": gun(4, 14, 7, 2, grip=1, mag=2, stock=1); rect(5, 4, 10, 5, DARK); px(10, 4, a, False); px(7, 6, DARK); px(12, 9, DARK); px(11, 10, DARK)
    elif s == "minigun": rect(1, 5, 6, 10, body); [rect(7, y, 14, y, metal) for y in (5, 7, 9)]; rect(10, 5, 10, 9, a); rect(3, 3, 5, 4, DARK); rect(2, 11, 4, 13, mix(DARK, a, .4))
    elif s == "shotgun": gun(4, 14, 5, 2, grip=1, stock=1); rect(8, 7, 11, 8, WOOD); px(13, 4, a)
    elif s == "doublebarrel": rect(5, 4, 14, 5, metal); rect(5, 7, 14, 8, metal); rect(5, 6, 13, 6, DARK); rect(1, 7, 5, 9, WOOD); rect(1, 9, 3, 11, WOOD); px(6, 9, a)
    elif s == "rail": gun(3, 8, 6, 4, grip=1); rect(8, 5, 14, 5, metal); rect(8, 9, 14, 9, metal); [px(x, 7, a, False) for x in range(8, 14)]; rect(4, 4, 7, 5, DARK)
    elif s == "beam": gun(2, 10, 5, 4, grip=2, glow=3); rect(11, 6, 12, 7, metal); px(13, 6, a, False); px(13, 7, a, False); px(14, 6, (255, 255, 255), False)
    elif s == "plasma": gun(2, 11, 6, 3, grip=2); [px(x, 4 + (x < 5), mix(body, a, .4)) for x in range(3, 12)]; rect(4, 5, 11, 5, mix(body, a, .4)); [px(x, 7, a, False) for x in range(6, 14)]; px(12, 5, metal); px(12, 9, metal)
    elif s == "plasmapistol": disc(7, 6, 3.2, mix(body, a, .45)); rect(8, 5, 12, 5, metal); rect(8, 8, 12, 8, metal); px(10, 6, a, False); px(10, 7, a, False); px(12, 6, a, False); rect(5, 9, 6, 13, DARK)
    elif s == "needler": gun(3, 11, 7, 3, body, grip=2); [diag(5 + 2 * k, 6, 3, a, 1, False) for k in range(4)]
    elif s == "cannon": gun(2, 9, 5, 5, grip=2); rect(10, 4, 13, 10, metal); rect(12, 6, 14, 8, a, False); rect(4, 7, 7, 7, a, False)
    elif s == "launcher": rect(1, 5, 14, 8, body); rect(1, 5, 14, 5, metal); rect(1, 4, 1, 9, metal); rect(14, 4, 14, 9, metal); rect(10, 5, 11, 8, a); rect(5, 9, 6, 12, DARK); rect(6, 3, 8, 4, DARK)
    elif s == "nadelauncher": gun(4, 13, 5, 3, grip=1, stock=1); disc(8, 8, 2.3, metal); px(8, 8, a, False); rect(13, 4, 14, 8, metal)
    elif s == "bigcannon": rect(1, 4, 9, 11, body); rect(1, 4, 9, 4, metal); rect(10, 3, 13, 5, metal); rect(10, 10, 13, 12, metal); disc(11, 7.5, 1.9, a, False); px(11, 7, (255, 255, 255), False); rect(3, 6, 6, 9, a, False); rect(4, 12, 5, 14, DARK)
    elif s == "grenade": disc(7.5, 9, 4.2, mix(DARK, a, .5)); rect(6, 3, 9, 4, metal); rect(10, 3, 11, 6, metal); rect(4, 9, 11, 9, a, False)
    elif s == "extinguisher":
        rect(3, 5, 9, 13, (195, 36, 34))
        rect(3, 13, 9, 13, STEEL)
        rect(5, 3, 7, 4, metal)
        rect(4, 2, 9, 2, (237, 54, 42))
        rect(3, 8, 9, 10, (244, 229, 196))
        rect(4, 6, 4, 12, (246, 126, 85))
        rect(7, 4, 12, 5, DARK)
        rect(12, 3, 14, 6, metal)
        px(6, 4, a, False)
    elif s == "bow":
        pts = [(5, 2), (7, 2), (9, 3), (11, 4), (12, 6), (13, 8), (13, 10)]; [(px(x, y, WOOD), px(x, y + 1, WOOD)) for x, y in pts]; diag(5, 3, 1, a); [px(5 + k, 3 + k, (225, 225, 215), False) for k in range(9)]; px(13, 12, a); diag(3, 13, 7, metal)
    elif s == "crossbow": diag(3, 13, 9, WOOD, 2); [px(5 + k, 2 + k // 3, metal) for k in range(7)]; [px(13 - k // 3, 4 + k, metal) for k in range(7)]; diag(9, 6, 4, a, 1, False)
    elif s == "sling": rect(7, 8, 8, 13, WOOD); [px(6 - k, 7 - k, WOOD) for k in range(3)]; [px(9 + k, 7 - k, WOOD) for k in range(3)]; rect(4, 3, 4, 5, WOOD); rect(11, 3, 11, 5, WOOD); rect(5, 4, 10, 4, a)
    elif s == "disc": disc(7.5, 7.5, 5, metal); disc(7.5, 7.5, 3, mix(metal, a, .6)); disc(7.5, 7.5, 1, DARK); [px(x, y, a) for x, y in ((2, 4), (11, 2), (13, 11), (4, 13))]
    elif s == "wand": diag(2, 14, 9, WOOD); disc(11, 4, 2.3, a, False); px(10, 3, (255, 255, 255), False); px(9, 6, metal); px(8, 5, metal); px(10, 7, metal)
    elif s == "book": rect(3, 2, 12, 13, mix(DARK, a, .5)); rect(5, 12, 12, 12, (232, 226, 204)); rect(3, 2, 4, 13, mix(DARK, a, .25)); disc(8.5, 7, 2, a, False)
    elif s == "critter": disc(7.5, 9, 3.9, mix(DARK, a, .65)); [px(x, y, mix(DARK, a, .4)) for x, y in ((3, 12), (4, 13), (11, 13), (12, 12), (4, 4), (5, 5), (11, 4), (10, 5))]; rect(6, 8, 6, 9, (255, 240, 150), False); rect(9, 8, 9, 9, (255, 240, 150), False)
    elif s == "flame": gun(2, 10, 5, 2, grip=2); disc(6, 10.5, 2.6, a); rect(11, 5, 12, 6, metal); px(13, 5, (255, 200, 80), False); px(13, 4, (255, 120, 40), False); px(14, 5, (255, 120, 40), False)
    elif s == "hook": gun(1, 6, 9, 3, grip=1); [px(7 + k, 8 - k, metal) for k in range(4)]; diag(9, 3, 1, a); rect(9, 2, 9, 5, a); rect(11, 6, 14, 6, a); px(12, 3, metal); px(11, 4, metal)
    elif s == "grav": gun(2, 9, 6, 4, grip=2); [px(10 + k, 5 - k, metal) for k in range(3)]; [px(10 + k, 10 + k, metal) for k in range(3)]; rect(10, 7, 12, 8, a, False); px(13, 3, metal); px(13, 12, metal); px(6, 8, a, False)
    elif s == "force": gun(2, 8, 6, 3, grip=2); [rect(9 + k, 6 - k, 9 + k, 8 + k, metal) for k in range(4)]; rect(13, 5, 13, 9, a, False)
    elif s == "tablet": rect(3, 2, 12, 13, body); rect(4, 4, 11, 11, mix(DARK, a, .35)); disc(7.5, 7.5, 2.5, a, False); disc(7.5, 7.5, 1, (255, 255, 255), False)
    elif s == "beacon": rect(5, 7, 10, 13, body); rect(6, 8, 9, 10, a, False); rect(9, 2, 9, 6, metal); px(9, 1, a, False); rect(6, 12, 9, 12, metal)
    elif s == "medkit": rect(2, 4, 13, 12, (232, 234, 238)); rect(6, 2, 9, 3, DARK); rect(7, 6, 8, 11, a, False); rect(5, 8, 10, 9, a, False)
    elif s == "shield": [rect(3 + max(0, k - 7), 2 + k, 12 - max(0, k - 7), 2 + k, mix(DARK, a, .55)) for k in range(12)]; rect(3, 2, 12, 2, metal); rect(7, 3, 8, 12, metal); rect(4, 6, 11, 7, metal); disc(7.5, 6.5, 1.2, a, False)
    elif s == "barrier": rect(4, 10, 11, 13, body); rect(6, 11, 9, 11, a, False); [px(x, y, a, False) for x, y in ((2, 9), (2, 7), (3, 5), (4, 3), (6, 2), (7, 2), (8, 2), (9, 2), (11, 3), (12, 5), (13, 7), (13, 9))]
    elif s == "cloak": [rect(7 - k // 2, 2 + k, 8 + k // 2, 2 + k, mix(DARK, a, .4)) for k in range(12)]; rect(7, 5, 8, 7, (18, 16, 26), False); px(7, 4, a); px(8, 4, a)
    elif s == "scanner": rect(3, 6, 12, 13, body); rect(4, 7, 11, 11, (16, 34, 32), False); diag(5, 11, 4, a, 1, False); px(10, 8, a, False); rect(11, 2, 11, 5, metal); px(11, 1, a, False)
    else: raise SystemExit("no icon for " + s)
    im = Image.new("RGBA", (16, 16)); p = im.load()
    for (x, y), (c, lit) in g.items():
        if lit:
            if (x, y - 1) not in g or (x - 1, y) not in g: c = mix(c, (255, 255, 255), .26)
            elif (x, y + 1) not in g or (x + 1, y) not in g: c = mix(c, (0, 0, 0), .30)
        p[x, y] = c + (255,)
    for x in range(16):
        for y in range(16):
            if (x, y) not in g and any((x + dx, y + dy) in g for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): p[x, y] = (22, 20, 30, 255)
    return im

HANDHELD = {"sword", "greatsword", "knife", "spear", "axe", "hammer", "club", "flail", "wand"}
PLAIN = {"fist", "grenade", "disc", "book", "critter", "tablet", "beacon", "medkit", "barrier", "cloak", "scanner", "sling", "bow", "crossbow"}
def title(i): return NAMES.get(i, " ".join(w.capitalize() for w in i.split("_")))

if __name__ == "__main__":
    for d in ("textures/item/weapon", "models/item", "lang"): os.makedirs(f"{R}/{d}", exist_ok=True)
    for d, pre in (("textures/item/weapon", ""), ("models/item", "weapon_")):
        for f in os.listdir(f"{R}/{d}"):
            if f.startswith(pre): os.remove(f"{R}/{d}/{f}")
    gun = {"thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, -0.5, 2.5], "scale": [.8, .8, .8]}, "firstperson_righthand": {"rotation": [0, 90, 0], "translation": [.6, 2.6, -1.5], "scale": [.58, .58, .58]}}
    gun["thirdperson_lefthand"] = dict(gun["thirdperson_righthand"]); gun["firstperson_lefthand"] = dict(gun["firstperson_righthand"])
    item = {"firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [.5, .5, .5]}, "firstperson_lefthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [.5, .5, .5]}}
    json.dump({"parent": "minecraft:item/generated", "display": item}, open(f"{R}/models/item/weapon_base_item.json", "w"))
    json.dump({"parent": "minecraft:item/generated", "display": gun}, open(f"{R}/models/item/weapon_base_gun.json", "w"))
    rows, en = [], {}
    for i in sorted(W):
        c = dict(zip(("icon", "mode", "dmg", "rate", "mag", "reload", "pellets", "spread", "range"), C[W[i]])); o = OVERRIDE.get(i, {}); assert set(o) <= set(c), i; c.update(o)
        icon(i, c["icon"]).save(f"{R}/textures/item/weapon/{i}.png")
        parent = "minecraft:item/handheld" if c["icon"] in HANDHELD else "doomslayer:item/weapon_base_item" if c["icon"] in PLAIN or c["icon"] == "shield" else "doomslayer:item/weapon_base_gun"
        json.dump({"parent": parent, "textures": {"layer0": f"doomslayer:item/weapon/{i}"}}, open(f"{R}/models/item/weapon_{i}.json", "w"))
        t = tint(i, c["icon"]); en[f"item.doomslayer.weapon_{i}"] = title(i)
        rows.append(f'        new Spec("{i}", Mode.{c["mode"]}, 0x{t[0]:02x}{t[1]:02x}{t[2]:02x}, {c["dmg"]}f, {c["rate"]}, {c["mag"]}, {c["reload"]}, {c["pellets"]}, {c["spread"]}, {c["range"]})')
    unknown = set(OVERRIDE) - set(W); assert not unknown, unknown
    MODES = {  # mode: (en, ja) right-click description
        "FOAM": ("Hold right click to extinguish fires on yourself and repel enemies", "右クリック長押しで自分を消火し、敵を押し返す"),
        "BLADE": ("Right click: wide slash", "右クリック: なぎ払い"), "HEAVY": ("Right click: crushing sweep with heavy knockback", "右クリック: 大きく吹き飛ばす強打"), "SAW": ("Hold right click: grind", "右クリック長押し: 連続で削る"),
        "BULLET": ("Hold right click: fire", "右クリック長押し: 射撃"), "RAIL": ("Right click: shot that pierces every target", "右クリック: 敵を貫通する一撃"), "BEAM": ("Hold right click: continuous beam", "右クリック長押し: 照射し続ける"),
        "BOLT": ("Hold right click: energy bolts", "右クリック長押し: エネルギー弾"), "SEEK": ("Right click: homing shot", "右クリック: 追尾弾"), "BURST": ("Right click: exploding energy shot", "右クリック: 爆発するエネルギー弾"),
        "ROCKET": ("Right click: rocket", "右クリック: ロケット弾"), "NADE": ("Right click: bouncing grenade", "右クリック: 跳ねるグレネード"), "NOVA": ("Right click: huge energy sphere", "右クリック: 巨大なエネルギー球"),
        "ARROW": ("Right click: arrow", "右クリック: 矢を放つ"), "DISC": ("Right click: piercing disc", "右クリック: 貫通する円盤"), "FLAME": ("Hold right click: flames", "右クリック長押し: 火炎放射"),
        "HOOK": ("Right click: pull a target, or pull yourself to a wall", "右クリック: 敵を引き寄せる / 壁へ飛びつく"), "GRAV": ("Right click: pull far targets, launch near ones", "右クリック: 遠い敵を引き寄せ、近い敵を吹き飛ばす"), "PUSH": ("Right click: shockwave", "右クリック: 衝撃波"),
        "FREEZE": ("Right click: hold a target in place", "右クリック: 敵の動きを止める"), "STRIKE": ("Right click: call a strike from the sky", "右クリック: 上空から砲撃を呼ぶ"), "HEAL": ("Right click: heal", "右クリック: 回復"),
        "GUARD": ("Hold right click: block", "右クリック長押し: 防御"), "BARRIER": ("Right click: damage resistance", "右クリック: ダメージ軽減"), "CLOAK": ("Right click: invisibility and speed", "右クリック: 透明化と加速"), "SCAN": ("Right click: reveal nearby creatures", "右クリック: 周囲の生き物を表示"),
    }
    assert {C[x][1] for x in C} == set(MODES), "mode without description"
    with open("tools/weapon_names_ja.json", encoding="utf-8") as f:
        names_ja = json.load(f)
    assert set(names_ja) == set(W), "Japanese name mismatch: " + str(set(names_ja) ^ set(W))
    ja = {"item.doomslayer.weapon_" + i: names_ja[i] for i in sorted(W)}
    # The existing kit constructors already carry both display names.
    quoted = r'"(?:\\.|[^"\\])*"'
    kit_name = re.compile(r'super\(\s*(' + quoted + r')\s*,\s*(' + quoted + r')\s*,\s*(' + quoted + r')')
    for source in sorted(Path("src/main/java/com/doomslayer/kit/kits").glob("*.java")):
        for code, english, japanese in kit_name.findall(source.read_text(encoding="utf-8")):
            key = "doomslayer.character." + json.loads(code)
            en[key], ja[key] = json.loads(english), json.loads(japanese)
    with open("tools/technique_names_ja.json", encoding="utf-8") as f:
        for move, title in json.load(f).items():
            key = "doomslayer.technique." + move
            en[key] = move.replace("_", " ").title().replace("Br Combo", "BR Combo").replace("Visr ", "VISR ").replace("Emp ", "EMP ")
            ja[key] = title
    for key, eng, jpn in (
        ("technique", "Signature move · %s", "固有技　%s"),
        ("technique_stats", "Reach %s blocks · Cooldown %s s", "射程 %s ブロック　再使用まで %s 秒"),
        ("spawn_egg", "%s (%s) Spawn Egg", "%s（%s）のスポーンエッグ"),
        ("ally.join", "%s joins you.", "%s が仲間になった"),
        ("ally.stay", "%s will hold position.", "%s はここで待機する"),
        ("ally.follow", "%s will follow you.", "%s がついてくる"),
        ("ally.clear", "%s has no other target.", "%s の周囲に他の標的はいない"),
        ("ally.target", "%s is targeting %s.", "%s が %s を狙っている"),
    ):
        en["doomslayer." + key] = eng
        ja["doomslayer." + key] = jpn
    for m, (e, j) in MODES.items(): en["doomslayer.weapon.mode." + m.lower()] = e; ja["doomslayer.weapon.mode." + m.lower()] = j
    for k, e, j in (("tab.slayers", "Doom Slayer", "Doom Slayer"), ("tab.weapons", "Doom Slayer Weapons", "Doom Slayer 武器"), ("weapon.stats", "Damage %s, %s per second", "威力 %s、毎秒 %s 回"), ("weapon.mag", "Magazine %s, sneak + right click: reload", "弾倉 %s、スニーク+右クリック: リロード"), ("weapon.cooldown", "Cooldown %s s", "再使用まで %s 秒"), ("weapon.reloading", "Reloading", "リロード中")):
        en["doomslayer." + k] = e; ja["doomslayer." + k] = j
    for n, d in (("en_us", en), ("ja_jp", ja)): json.dump(d, open(f"{R}/lang/{n}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    # Keep frame selection independent of balance overrides (e.g. a two-shot launcher is still a launcher).
    frames = [c for c in C if C[c][0] not in HANDHELD | PLAIN | {"shield", "saw"}]
    groups = []
    for c in frames:
        ids = ", ".join(json.dumps(i) for i in sorted(W) if W[i] == c)
        groups.append(f"                case {ids} -> Frame.{c.upper()};")
    frame_enum = "    public enum Frame { NONE, " + ", ".join(c.upper() for c in frames) + " }"
    frame_method = """
        public Frame frame() {
            return switch (id) {
""" + "\n".join(groups) + """
                default -> Frame.NONE;
            };
        }
    """
    open("src/main/java/com/doomslayer/item/WeaponData.java", "w").write("package com.doomslayer.item;\n\n/** GENERATED by tools/genweapons.py, do not edit by hand. */\npublic final class WeaponData {\n    private WeaponData() {}\n    public enum Mode { " + ", ".join(MODES) + " }\n" + frame_enum + "\n    /** dmg per hit / pellet, rate = ticks between uses, mag 0 = no magazine */\n    public record Spec(String id, Mode mode, int tint, float dmg, int rate, int mag, int reload, int pellets, double spread, double range) {" + frame_method + "}\n    public static final Spec[] ALL = {\n" + ",\n".join(rows) + "\n    };\n}\n")
    print("items:", len(W))
