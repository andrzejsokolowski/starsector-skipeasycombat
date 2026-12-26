# SkipEasyCombat

A Starsector 0.98.5a mod: when a fight is one you are sure to win, your second-in-command can handle it,
even when the enemy stands and fights instead of fleeing.

## How it works

- Before a battle there is one more option: "Order your second-in-command to handle it".
- It opens the ship picker. Only the ships you send count, and only they lose combat readiness.
- Those ships must be 3 times as strong as the enemy. Bounty targets count 1.5 times stronger. Both numbers can be changed in LunaLib.
- Strength is the game's own number: ship, fit, hull damage and officer. A Hammerhead is 10.
- Reserves that don't fit into the battle size count less.
- Frigates alone can't take on a capital ship.
- The option is greyed out when your whole fleet is not strong enough.
- There is no option against stations, quest targets, Tesseracts, Fabricators, Shrouded Dwellers and the guarded Ziggurat.
- Some of the losing ships can still get away, as in the game's own pursuits.

## Requirements

- LunaLib

## Credits

The idea comes from Force Auto Resolve, part of More Military Missions by LngA7Gw. The code here is new.
