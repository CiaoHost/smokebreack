# Smoke Break (Forge 1.20.1)

## Build
Push this folder to a GitHub repository: the workflow in .github/workflows/build.yml builds the jar
(Actions tab -> Build mod -> Artifacts -> smokebreak-jar). Needs JDK 17 if you build locally with the Forge 1.20.1 MDK.

## Smoking
- Pack of cigarettes (paper + 4 dried kelp): right-click for 10 cigarettes. Joint: paper + dried herb (2 ferns).
- Lighter: iron ingot + flint (flint and steel works too). It just has to be in your inventory.
- Right-click a cigarette or joint: it goes to your mouth, a lighter appears in the other hand, the lid opens,
  the flame lights the tip, the lighter closes (about 2 seconds).
- Lit cigarette: hold right-click to take a drag, release to exhale (long drags blow a smoke ring).
  It burns down by itself, goes out in water and rain, and ends as a butt.
- Sneak + right-click: throw it away. A lit one can set flammable blocks on fire.
- Vape: 2 iron ingots + redstone + glass bottle; refill with E-Liquid (glass bottle + sweet berries + sugar) in an anvil.

## Gallone (the mouse)
- Craft: butt + string + wheat seeds. Right-click a block to put him down.
- He runs to cigarette butts lying on the ground, sits up, nibbles and swallows them.
- Hold a butt and he follows you; right-click him with a butt to feed him by hand.
- Sneak + right-click with an empty hand to pick him up again.

## Car
- Matteo's Car Keys (iron ingot + redstone + blue dye): right-click a block to park the car.
- Right-click the car to get in (2 front seats, first one drives). W/S gas and brake/reverse, A/D steer.
- Hit the car to fold it back into the keys.

## Tuning the lighter animation
client/LighterAnimation.java has TARGET_* constants: where the lighter ends up in first person.

## Generated files
Models and textures for the car, Gallone and the lighter come from tools/gen_v2.py (not part of the build).
