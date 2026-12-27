# Travel Rework releases

Each release needs a `## <version>` section here before it is published: CI copies it into the
changelog in scryhat-mc-mods. Newest first.

## 0.3.0

Travel Restrictions is now **Travel Rework**, to make room for new ways to travel as well as limits. Nothing plays
differently in this release.

The mod ID changed from `travelrestrictions` to `travelrework`. Remove the old jar from the server and every client.
Game rules now start with `travelrework:`, for example `travelrework:elytra_rockets`.

Worlds that used Travel Restrictions keep their game rules, saved portal exits and opened ruined portals. Going back
to Travel Restrictions afterwards isn't supported, so back up the world first.

## 0.2.0

Limits on Nether portals. Both are game rules, set per world. On Fabric, players need the mod too to join a server
that has it. On NeoForge they can join without it, and these two rules still work.

- `travelrestrictions:nether_portals_anywhere` (default `false`): Nether portals can be lit anywhere. When off, they
  can only be lit in the original frame of a ruined portal, in the Overworld or the Nether: same place and size, with
  crying obsidian replaced. The game still creates exit portals as usual, and those can be relit where they were.
  When a complete frame doesn't light, players nearby see an ominous message above the hotbar.
- `travelrestrictions:nether_exits_move` (default `false`): portal exits can change, as in vanilla. When off, the first
  exit of an Overworld portal, or of a Nether ruined portal, is saved and never moves. If it's destroyed, using the
  portal rebuilds it in the same place, replacing any blocks in the way (they drop as items).

The first time each ruined portal is lit, it opens with lightning (harmless), soul flames climbing the frame, a
heartbeat and a burst from the portal.

Portals already lit keep working, and their exit is saved the next time they're used.

## 0.1.0

First release: limits on what can speed up Elytra flight. Each is a game rule, set per world.

- `travelrestrictions:elytra_rockets` (default `false`): firework rockets boost Elytra. When off, using one while
  gliding does nothing and doesn't use it up.
- `travelrestrictions:elytra_riptide` (default `true`): riptide tridents work while wearing an Elytra.
- `travelrestrictions:elytra_wind_charges` (default `true`): wind charges can be thrown while gliding.

## 0.0.0

Project skeleton, no gameplay yet. Never published.
