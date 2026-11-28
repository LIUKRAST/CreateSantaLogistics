Dependencies
- Now requires Deployer 1.0.0 or newer
- Requires Create 6.0.10 or newer ([#5](https://github.com/LIUKRAST/CreateSantaLogistics/issues/5))
- NeoForge 21.1.265 or newer

Fixes
- Works with Create 6.0.10 and 6.0.11 ([#5](https://github.com/LIUKRAST/CreateSantaLogistics/issues/5))
- Robo Elves forgot their queued trades whenever the world was saved and loaded again, after the items had already been paid
- Robo Elves can now queue up to 18 trades, instead of 17
- Packages could disappear when Santa delivered to a full dock, or collected from a dock while his own container was full
- Empty dock slots counted towards the packages Santa collects per visit
- The server could crash when Santa reached a dock that was broken during the night and replaced with another block
- Santa's base could be placed over explored land in worlds created before the mod was installed
- Santa's door and spawn could be skipped when opening a second world in the same game
- An overheated Frostburn Engine could explode more than once
- Santa's container always reported itself as not empty

Performance
- Frostburn Engines send their temperature twice a second instead of every tick

Other
- The goggle overlay, fluid pipe support for the Frostburn Engine, presents in packagers and saws and the dock's WiFi effect now use Deployer instead of their own copies
- Players can only queue Robo Elf trades or rename a Santa Dock from that elf's or dock's own menu
