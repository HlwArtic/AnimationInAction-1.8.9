# ANIMATION IN ACTION 
Hlw there grinders, now every RNG drop feels like an achievement, more than just a chat message!      
I will make sure that your dopamine receptors actually pump dopamine when you drop a Rng xd


## Features
1. 150+ items (slayers, dungeons, dragon armours, fishing, farming, mining, dyes, pets and more) have their own animation.
2. Every item animation can be toggled based on your liking (dyes and dragon armours have a common toggle)
3. The item pops up with a custom sound (sound inspired from subway surfers mystery box opening sound)
4. A pasted fake drop message OR other players drops doesn’t trigger the animation for you, ONLY YOURS <3
5. Has a Snow themed UI, cuz why not
6. Pretty much everything is configurable - (flash, background dim, sound and volume, animation length, item size, spin speed, ray strength, and queue limit)
7. Very lightweight, hence mobile players can use it too without any lag issues.

/aia opens up the UI for the mod. 


## Download 
[Click Here](https://github.com/HlwArtic/AnimationInAction/releases/download/AnimationInAction/AnimationInAction.jar)
Place it in your mods folder :D


## Note That:
--> The mod is primarily built for Fakepixel 1.8.9 Forge.       
--> Some drops like dragon armours, some mining/fishing items are not thoroughly tested, hit my dms on dc (wolfcut_shwty) if you face any missing item animation with the log file or via /aia debug


## What's new in this source drop
- 200+ drops (new slayer, dungeon, mining, fishing, Diana, farming, misc items) - see `src/main/resources/assets/animationinaction/drops.tsv`
- Sound now plays through Minecraft's own sound engine (`sounds.json` + `sounds/rare_drop.ogg`), volume follows the mod's config
- Chat detector also understands `PRISTINE!` headers and server-formatted `You found ...` lines
- Combat / Fishing / Farming Exp Boost: only Rare (40%) and Epic (50%) trigger, the percentage is shown on the animation
- Inventory detection for items the server never announces in chat (Summoning Eye, Emperor's Skull, Dark Candy):
  see `InventoryDetector.java`; add more items by listing their `drops.tsv` id in `assets/animationinaction/invdetect.txt`

## Building
Push to GitHub: the `Build mod` workflow runs on every push (or start it by hand from the Actions tab) and uploads the jar as the `AnimationInAction-jar` artifact.
