Changes
- The Frostburn Engine no longer explodes the instant it reaches maximum temperature: it smokes and makes a warning sound for 5 seconds first, and cooling it down during that time stops the explosion
- Cryolite now cools the Frostburn Engine by 1.25 degrees per mB, so a fully overclocked engine can be kept cool with some margin
- The Frostburn Engine no longer heats up while it's stopped or overstressed
- Santa ignores the items of a player who made him angry for 30 seconds, so one player can no longer keep him busy for everyone
- If nobody collects the item Santa is holding within 30 seconds, he drops it on the ground; only its owner can pick it up
- Improved Italian translation

Fixes
- Trust, trade fatigue and Santa's trade progress were lost when a player died
- The Frostburn Engine could explode after loading the world, before pipes and pumps started working again
- Hitting Santa could remove trust more than once per hit
- Extra results of Santa's trades could be picked up by any player
- The temperature bar of the Frostburn Engine kept jumping up and down in the goggle tooltip
- The Frostburn Engine kept exploding over and over when the explosion was blocked by a protection mod
- Setting frostburnExplode to 0 made every Frostburn Engine explode every tick

Config
- Added frostburnCoolingPerMb, frostburnMeltdownTicks and frostburnLoadGrace
- frostburnExplode now has a minimum of 1
