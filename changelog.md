Fixes
- The game crashed on startup with Create: Train Parts installed ([#7](https://github.com/LIUKRAST/CreateSantaLogistics/issues/7)). The Frostburn Engine's value boxes no longer hook into Create's scroll value renderer, which Train Parts replaces
- The Frostburn Engine room in Santa's base could be reached by digging through the ceiling of the house next to it, skipping the vault door
- The Frostburn Engine in Santa's base no longer heats up, so it can't explode
- Scrolling in the Robo Elf menu changed the amount and the recipe list by 3 or more steps at a time on trackpads and smooth scroll wheels; it now moves one step per scroll
- Scrolling over the recipe list of a Robo Elf with fewer than 3 recipes could crash the game

Changes
- An overheated Frostburn Engine explodes with power 10 instead of 40 (TNT is 4). Servers can change it with `frostburnExplosionPower` in the server config

The changes to Santa's base apply to bases generated after the update.
