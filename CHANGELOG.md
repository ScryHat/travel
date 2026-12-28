# Travel releases

Each release needs a `## <version>` section here before it is published: CI copies it into the
changelog in scryhat-mc-mods. Newest first.

## 0.2.3

Travel is now also released for Minecraft 26.1 (26.1.1 and 26.1.2 included) and 26.3, with everything it has on 26.4.
Nothing changes in the game.

## 0.2.2

Travel is now also released for Minecraft 26.2, with everything it has on 26.4. Nothing changes in the game.

## 0.2.1

Works on Minecraft 26.4 as well as 26.4.1, with one jar for both. Nothing changes in the game.

Icy's Better Horses is now listed as an optional mod: Travel works with or without it.

## 0.2.0

Limits on Nether portals. Both are game rules, set per world. On Fabric, players need the mod too to join a server
that has it. On NeoForge they can join without it, and these two rules still work.

- `travel:nether_portals_anywhere` (default `false`): Nether portals can be lit anywhere. When off, they
  can only be lit in the original frame of a ruined portal, in the Overworld or the Nether: same place and size, with
  crying obsidian replaced. The game still creates exit portals as usual, and those can be relit where they were.
  When a complete frame doesn't light, players nearby see an ominous message above the hotbar.
- `travel:nether_exits_move` (default `false`): portal exits can change, as in vanilla. When off, the first
  exit of an Overworld portal, or of a Nether ruined portal, is saved and never moves. If it's destroyed, using the
  portal rebuilds it in the same place, replacing any blocks in the way (they drop as items).

The first time each ruined portal is lit, it opens with lightning (harmless), soul flames climbing the frame, a
heartbeat and a burst from the portal.

Portals already lit keep working, and their exit is saved the next time they're used.

## 0.1.0

First release: limits on what can speed up Elytra flight. Each is a game rule, set per world.

- `travel:elytra_rockets` (default `false`): firework rockets boost Elytra. When off, using one while
  gliding does nothing and doesn't use it up.
- `travel:elytra_riptide` (default `true`): riptide tridents work while wearing an Elytra.
- `travel:elytra_wind_charges` (default `true`): wind charges can be thrown while gliding.

## 0.0.0

Project skeleton, no gameplay yet. Never published.
