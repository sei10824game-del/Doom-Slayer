# STATUS (replaces the stub notes in HANDOFF.md / HANDOFF2.md)

- 78 kits registered (`kit/Kits.java`), 1,309 actions including 78 signature moves and 213 player weapons in 1.2.0. See [the character guide](ROSTER.md).
- `SlayerKit.attacks()` appends one signature move per kit after the legacy overrides, preserving existing indices. The definitions live in `Firearms`, `CloseCombat` and `Adventure`. The `Techniques` helpers drive animation and hits from the same server tick numbers. Supply costs explicitly, since `ResourceFix.apply` has already run.
- `prefer` multiplies selection weight by four under a tactical condition. Eligibility still checks range, sight, health, costs and cooldown. Each beat checks the current target, faction, distance and sight again. A counter blocks one frontal melee hit in ticks 2 through 9.
- Shared systems (all in `kit/kits/`): `KU` (helpers, strike/gun/throw poses), `MeleeFix` / `RangedFix` (animation overrides by attack id),
  `ResourceFix` (magic, ammo, shields, charges...), `Prog` (progression: beads, hearts, levels, power-ups), `ZeldaKits`, `DeadSpaceKits`, `BlasphemousKits`.
- Effects are custom-rendered (`client/ProjectileRenderer`): tracers, beams, flashes, blasts, rings, slashes, auras, shields, particle puffs.
- Config / commands: `doomslayer-common.toml` (`rivals`, `friendlyFire`), `/doomslayer rivals|friendlyfire`. The destructive `selftest` command and QA hooks run in development only.
- Dev QA:
  - Use disposable worlds. The combat suite modifies terrain and removes entities. Screenshot runs also modify the world and the player's inventory.
  - `DOOMSLAYER_SELFTEST=1 ./gradlew runGameTestServer` runs every attack + animation headless, prints `SELFTEST FAIL ...` lines and reports failures to Forge.
    It also measures every player weapon item (damage / effect / magazine), each kit's dps (`SELFTEST KIT`, must stay near the 15-32 band, factors in `kit/Balance.java`), attacks that never connect (`nodmg:`), and the weapon drop rate.
  - `DOOMSLAYER_HOLD=<weapon id,id>` together with `DOOMSLAYER_SHOTS` screenshots weapon items in hand (first person, firing, third person).
  - Add `DOOMSLAYER_SEQUENCE=1` to the held-weapon run to capture firing and reloading at the test range (95 numbered frames per weapon, 20 ticks/s).
  - `DOOMSLAYER_MODELTEST=<dir> xvfb-run ./gradlew runClient` bakes each kit's skeleton and texture atlases, tests pose transitions, then exercises the 22 hand model families and checks for leaked transforms.
  - `DOOMSLAYER_SHOTS=<dir> [DOOMSLAYER_ONLY=id,id] [DOOMSLAYER_NOATK=1] [DOOMSLAYER_FXDEMO=1] xvfb-run ./gradlew runClient -PquickWorld=<save>` screenshots kits / effects.
  - The server prints `ISOLATED` for every fresh-target action without AI follow-up. Support actions can correctly deal zero. Signature moves must be selectable by the weighted picker, start normally and inflict damage. Extra checks cover parries, group targeting, gauge recovery, cover, EMP, spread and the repaired attacks.
  - The model test verifies poses and hand mounts on each tick. Set `DOOMSLAYER_TECHNIQUES=1` with `DOOMSLAYER_SHOTS` for signature poses against an invisible practice target. Use the same disposable-world precautions.
- New kit checklist: register in `Kits.java`, add `assets/doomslayer/models/item/<id>_spawn_egg.json`, define a signature move, add its Japanese title in `tools/technique_names_ja.json`, regenerate with `python3 tools/genweapons.py` and run the server and model tests.
- Known gaps (need UI/vehicles, deliberately skipped): vehicles, stamina climbing/gliding, cooking, equipment screens, squad commands.

## Player weapon items
- `tools/genweapons.py` defines classes `C`, per-weapon `OVERRIDE`, names, icons (original generic shapes per weapon type) and tooltips. Japanese item names live in `tools/weapon_names_ja.json`. Run `python3 tools/genweapons.py` from the repo root with Pillow installed to regenerate `item/WeaponData.java`, textures, models and lang files.
- `item/WeaponItem.java`: one `Mode` = one behaviour. `use()` opens a short firing window, `inventoryTick()` fires inside it at the weapon's own rate. Magazine in NBT `Ammo`; sneak + right click reloads.
- Projectiles, blasts and damage work for slayers and players through `Combat.canHarm / harm / harmBlast`.
- Slayers drop one of their weapons at 25% (+5% per looting level).
- For 131 aimed weapons, `WeaponData.Spec.frame()` selects a `GunMesh` in first and third person. Inventory, ground and item frames use the existing icons. `WeaponFeedback` sends shot and reload events to the shooter only. The client samples each hand's motion using server cooldowns.

## Look of the models (shared by all kits)
- `Mat` paints in two stages with 4 texels per model pixel. Visor glass uses a reflected horizon. Weapon lights use a separate mask tinted by the gun.
- `Rig` splits limb geometry at the elbow and knee. Author boxes in the original shoulder and hip coordinates. `LimbMotion` bends the joints, plants the stance leg and supports the weapon.
- `KitClient.Mipped` uploads two mip levels, so the detail does not shimmer at a distance.
- `SlayerModel.blend()` eases between attacks and stances and adds follow-through on turns and stops.

## Visual references for 1.1.0

The new shapes and material masks are generated in Java. The references below informed the art direction. No reference images or third-party meshes are included in the JAR.

- [Pixel-art metal](https://www.artstation.com/artwork/elkY9J) informed the bright leading edges and darker recesses.
- [Run cycle study](https://uk.pinterest.com/pin/animation-research-run-cycle--12666442695960936/) helped time knee flexion on the swing leg.
- [Low-poly rifle](https://www.templatemonster.com/3d-models/svd-stylized-sniper-gun-low-poly-game-ready-227959.html) informed the separation of stock, receiver, barrel and sight.
- [Ammo HUD examples](https://mtw1man2.itch.io/combat-ammo-reload-ui-pack-counters-low-ammo-warnings-weapon-hud-assets) informed contrast and the reload indicator.
