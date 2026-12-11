# Emerald Will (Green Lantern mod) - Minecraft 1.20.1, Forge 47.4.10

## Build (no local tools needed)
1. Create a GitHub repo and upload everything in this folder (keep `.github/workflows/build.yml`).
2. Open the **Actions** tab, wait for "Build mod" to finish, download the `emerald-will-jar` artifact.
3. Put the jar in your `mods` folder. It does not depend on Adventures in Time or Immersive Portals.

## How you get the ring
There is no recipe. The ring chooses you.
- It measures **fear**: hostile mobs hunting you (bigger monsters count for more), low health, darkness, and standing between danger and a villager, golem or your pet.
- While you are afraid and **do not run**, you bank *resolve*. Fleeing burns it back down. Killing something while truly afraid is a bonus.
- Along the way you get hints: your own heartbeat, then at 25/50/75% messages, green glimmers, and (from 50%) a brief toughness when you are in real danger.
- At 100% a green star falls from the sky and flies to you, carrying a **Dormant Ring**. Right-click it to put it on. You become a Lantern.
- Default is 300 resolve (`resolveThreshold` in the config); a hard fight is worth a few resolve per second.

## Using the ring
- Right-click with the ring: shape the selected construct. Sneak + right-click: cycle.
- Keys (rebindable): **V** shape, **R / Z** next / previous, **G** toggle flight, **B** suit up / suit down. The ring only has to be in your inventory.
- Constructs: Bridge, Bubble, Fist, Cage, Bolt, Platform. Hard light dims, then dissolves.
- **Will** (0-100) scales construct size, power, duration and flight speed. Courage raises it; running, dying and yellow (blazes, bees) hurt it. Below 15 Will constructs can sputter.
- **Charge** drains with use and flight, regenerates slowly, and is refilled at a **Power Battery** (craft: 3 emerald top row, emerald-lantern-emerald, 3 gold ingot).
- **The suit:** you suit up automatically when the ring chooses you, and any time with **B**. A ring of light sweeps up from your feet and the boots, leggings, chest and cowl form in turn (you are briefly immobile and invulnerable). Your own armor is stored and returned when you suit down. It dissolves if you lose the ring, and your original armor drops if you die (unless keepInventory).
- The ring is soulbound: it never drops on death and returns if lost.

## Testing (op only)
`/lantern grant`, `/lantern suit`, `/lantern ring`, `/lantern resolve <n>`, `/lantern will <n>`, `/lantern charge <n>`, `/lantern status`, `/lantern reset`.
Creative players can bind a Dormant Ring straight from the creative tab (config `creativeBinding`).
