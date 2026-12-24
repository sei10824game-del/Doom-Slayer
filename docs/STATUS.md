# STATUS (replaces the stub notes in HANDOFF.md / HANDOFF2.md)

- 76 kits registered (`kit/Kits.java`), every one implemented; no stubs left. ~1,213 attacks.
- Shared systems (all in `kit/kits/`): `KU` (helpers, strike/gun/throw poses), `MeleeFix` / `RangedFix` (animation overrides by attack id),
  `ResourceFix` (magic, ammo, shields, charges...), `Prog` (progression: beads, hearts, levels, power-ups), `ZeldaKits`, `DeadSpaceKits`, `BlasphemousKits`.
- Effects are custom-rendered (`client/ProjectileRenderer`): tracers, beams, flashes, blasts, rings, slashes, auras, shields, particle puffs.
- Config / commands: `doomslayer-common.toml` (`rivals`, `friendlyFire`), `/doomslayer rivals|friendlyfire|selftest`.
- Dev QA:
  - `DOOMSLAYER_SELFTEST=1 ./gradlew runServer` runs every attack + animation headless, prints `SELFTEST FAIL ...` lines.
    It also measures every player weapon item (damage / effect / magazine), each kit's dps (`SELFTEST KIT`, must stay near the 15-32 band, factors in `kit/Balance.java`), attacks that never connect (`nodmg:`), and the weapon drop rate.
  - `DOOMSLAYER_HOLD=<weapon id,id>` together with `DOOMSLAYER_SHOTS` screenshots weapon items in hand (first person, firing, third person).
  - `DOOMSLAYER_MODELTEST=<dir> xvfb-run ./gradlew runClient` builds all models, checks atlas use, dumps atlases.
  - `DOOMSLAYER_SHOTS=<dir> [DOOMSLAYER_ONLY=id,id] [DOOMSLAYER_NOATK=1] [DOOMSLAYER_FXDEMO=1] xvfb-run ./gradlew runClient -PquickWorld=<save>` screenshots kits / effects.
- New kit checklist: register in `Kits.java`, add `assets/doomslayer/models/item/<id>_spawn_egg.json`, run the self-test.
- Known gaps (need UI/vehicles, deliberately skipped): vehicles, stamina climbing/gliding, cooking, equipment screens, squad commands.

## Player weapon items
- `tools/genweapons.py` is the single source: classes `C`, per-weapon `OVERRIDE`, names, icons (original generic shapes per weapon type), en/ja text. It writes `item/WeaponData.java`, textures, models and lang files. Re-run it after every change; never edit the generated files.
- `item/WeaponItem.java`: one `Mode` = one behaviour. `use()` opens a short firing window, `inventoryTick()` fires inside it at the weapon's own rate. Magazine in NBT `Ammo`; sneak + right click reloads.
- Projectiles, blasts and damage work for slayers and players through `Combat.canHarm / harm / harmBlast`.
- Slayers drop one of their weapons at 25% (+5% per looting level).

## Look of the models (shared by all kits)
- `Mat` paints in two stages: flat colours and decals per model pixel, then `detail()` at 4 texels per pixel (rounded edges, brushed metal / woven folds / skin, chosen from the colour). Emissive pixels stay flat.
- `KitClient.Mipped` uploads two mip levels, so the detail does not shimmer at a distance.
- `SlayerModel.blend()` eases between attacks and stances and adds follow-through on turns and stops.
