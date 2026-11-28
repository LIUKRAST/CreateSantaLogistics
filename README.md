![Create: Santa Logistics](title.png)

# Create: Santa Logistics

**Create: Santa Logistics** is an addon for [Create](https://github.com/Creators-of-Create/Create) that puts Santa in charge of your long-distance logistics. Every night his sleigh leaves the workshop, stops at every Santa Dock in the world, drops off the packages addressed there and picks up whatever is waiting to travel. By morning he is back home, and somewhere out in the snow his workshop is waiting to be found.

Requires Minecraft 1.21.1, NeoForge 21.1.265+, Create 6.0.10+ and [Deployer](https://github.com/LIUKRAST/Deployer) 1.0.0+.

---

## Before you start: one workshop per world

Santa's base is a single structure, placed once per world when the overworld first loads. The mod looks for a snowy plains or snowy taiga between 32 and 512 chunks from spawn, and only where the land has never been generated, so it never builds over anything you explored. If no snowy spot turns up, it settles for the first untouched land it finds.

If there is nowhere left to put it, nothing is placed and players are told when they join. An operator can then place it by hand:

```
/santa try_spawn_santa_base <x> <y> <z>
```

Back up your world first: the workshop is large and replaces whatever stands there. To always place it by hand, set `automaticallyPlaceSantaBase = false` in the server config.

---

## How the deliveries work

- **Santa Dock.** Give it an address and it becomes one of Santa's stops: a global Frogport with Santa as the chain conveyor. Docks can only be named or renamed during the day, while the sleigh is parked.
- **The night round.** Between ticks 13000 and 23000 Santa visits every dock, nearest to his base first, with the visits spread evenly across the night. At each stop he leaves up to 4 packages addressed to that dock and collects up to 4 packages addressed anywhere else.
- **Santa's sack.** Collected packages wait in Santa's own container until he reaches their dock. Operators can look inside with `/santa container`.
- **Night rules.** A dock broken at night stays on the route until morning, so a delivery already planned for it is skipped, not lost. Skipping the night by sleeping also skips that night's round.

`/santa list_docs` lists every dock with its address and position.

---

## The workshop

- **Robo Elves** work on copper and charge. They take trades from players and queue up to 18 at a time, wrap any package they pick up into a **Present**, and head to an **Elf Charge Station** when they run low. Overworked elves start to smoke, and elves left without charge oxidize until someone scrapes them clean with an axe.
- **Presents** can only be opened by the player they are addressed to. Packagers and saws leave them alone.
- **Santa** collects and eats food, keeps track of how much he trusts each player, and trades with those who have earned it. Feed him 100 of his favourite food and he hands over a Frostburn Core once he trusts you enough (1000 trust), or the key to his vault (10000 trust).
- **Cryolite** grows from Budding Cryolite like amethyst. Crush it into shards, mill them into powder and mix the powder into liquid cryolite.

## Frostburn Engine

A multiblock generator built by mechanical crafting around a Frostburn Core. Its overclock (0 to 1024) multiplies the stress it provides, and heats it up by the same amount every tick. Pipe cryolite into its top inputs to cool it down. At 10000 degrees it explodes, and breaking it above 5000 degrees sets it off as well.

---

## Server config

`serverconfig/santa_logistics-server.toml`

| Option                         | Default | What it does                                        |
|--------------------------------|---------|-----------------------------------------------------|
| `automaticallyPlaceSantaBase`  | `true`  | Place the workshop automatically                    |
| `maxDockAmount`                | `128`   | Maximum number of docks per world                   |
| `maxPackagesPerDelivery`       | `4`     | Packages delivered and collected per dock per night |
| `frostburnTemperatureIncrease` | `1`     | Heat per tick, times the overclock                  |
| `frostburnExplode`             | `10000` | Temperature at which the engine explodes            |
| `frostburnExplodeOnBreak`      | `5000`  | Temperature above which breaking it explodes        |
| `frostburnMultiplier`          | `16`    | Stress multiplier                                   |
| `elfRechargePercentage`        | `50`    | Charge at which an elf looks for a station          |
| `elfUnstressCooldown`          | `400`   | Ticks for an elf to lose 1 stress                   |
| `elfOverstressPercentage`      | `70`    | Stress at which an elf overheats                    |

---

## Credits

Propants, Francywott, SWZO, AndreaGod231, TearPelato

<p align="center">
<a href="https://discord.gg/pvn8zg9bNY"><img src="https://liukrast.net/assets/liukrast/textures/button/discord.png" width="160" style="image-rendering: pixelated"/></a>
<a href="https://modrinth.com/mod/santa-logistics"><img src="https://liukrast.net/assets/liukrast/textures/button/modrinth.png" width="160" style="image-rendering: pixelated"/></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/santa-logistics"><img src="https://liukrast.net/assets/liukrast/textures/button/curseforge.png" width="160" style="image-rendering: pixelated"/></a>
</p>
