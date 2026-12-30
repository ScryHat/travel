# Travel

A Minecraft mod (26.1 to 26.4, patches included) for **Fabric** and **NeoForge**, built from one codebase with
[Architectury](https://docs.architectury.dev/) (build tooling only: players don't need Architectury API).

It reworks how players travel. Every change is a game rule, whether it limits a way of getting around or adds a new
one. So far they are all limits.

## What it changes
By default, Elytra can't be boosted with firework rockets. Each way to speed up Elytra flight is a game rule, set per
world when creating it or with `/gamerule`:

| Game rule | Default | When `false` |
|---|---|---|
| `travel:elytra_rockets` | `false` | Firework rockets do nothing while gliding, and aren't used up. |
| `travel:elytra_riptide` | `true` | Riptide tridents do nothing while wearing an Elytra. |
| `travel:elytra_wind_charges` | `true` | Wind charges can't be thrown while gliding. |

Nether portals can only be lit by repairing ruined portals, and their exits never move:

| Game rule | Default | When `false` |
|---|---|---|
| `travel:nether_portals_anywhere` | `false` | Nether portals can only be lit in a ruined portal's original frame, in either dimension: same place and size, with crying obsidian replaced. The game still creates exit portals, and those can be relit where they were. Players near a frame that doesn't light see a message above the hotbar. |
| `travel:nether_exits_move` | `false` | The first exit of an Overworld portal, or of a Nether ruined portal, is saved. If it's destroyed, using the portal rebuilds it there, replacing any blocks in the way (they drop as items). |

The first time each ruined portal is lit, it opens with harmless lightning, soul flames and a burst from the portal.

Players need the mod on their client too. On Fabric they can't join without it: Fabric turns away clients that don't know
a game rule the server has. On NeoForge they can, but the server can't stop an unmodded client from using riptide.

## Optional mods
Travel works with or without [Icy's Better Horses](https://modrinth.com/mod/icys-better-horses). If you use it, install
it on both the server and every client.

## Requirements
- JDK 25 (Eclipse Temurin)

## Layout
- `common/`: the mod itself. Plain Minecraft code only.
- `fabric/`: the Fabric entrypoint, `fabric.mod.json` and the game tests.
- `neoforge/`: the NeoForge entrypoint and `META-INF/neoforge.mods.toml`.
- `versions/`: a file for each Minecraft version the mod is released for.

Code that differs between Minecraft versions is in `src/mc<version>/` next to `src/main/`, in a class with the same name
for each version (`Versioned`, `VersionedTests`).

## Build & run
```
./gradlew build releaseJars    # release jars, staged in build/release/<MC version>:
                               #   travel_<MC version>_fabric_<version>.jar
                               #   travel_<MC version>_neoforge_<version>.jar
./gradlew :fabric:runClient    # launch Minecraft with the mod on Fabric
./gradlew :neoforge:runClient  # ... or on NeoForge
./gradlew :fabric:runServer    # dedicated dev server (also :neoforge:runServer)
./gradlew :fabric:runGametest  # headless check that the mod loads and its game tests pass
./gradlew :fabric:runClientGametest  # opens a client to check it receives the server's game rules
```

Add `-Pwith_better_horses` to any of the run commands to load Icy's Better Horses too.

These use Minecraft 26.4. Add e.g. `-Pminecraft=26.1` to any of them for another version.

### Minecraft versions
Each major Minecraft version has a file in `versions/` with the versions of Minecraft, Fabric Loader, Fabric API and
NeoForge to build with. Its jars are built for the first release of that version and also run on its patches (26.4.1).
Add `-Pnewest_patch` to any run command to use the newest patch instead; CI tests both. When a new patch comes out,
update the `newest_*` versions in the file. Only if a patch breaks the mod does it need jars of its own.

To support another major version, add a file to `versions/`, its `src/mc<version>/` folders, and the version to the test
matrix in `.github/workflows/travel.yml`.

The versions that don't depend on Minecraft's (Architectury Loom and its plugin) live in `gradle.properties`.
On a Minecraft update, check https://docs.architectury.dev/api/getting-started/setup/ for the matching
Loom and plugin versions.

## Releasing
Only a root `release.json` requests a release. For a new Travel release, set `version` to match `mod_version`
in `gradle.properties`, use `stable` (the only allowed `channel` for Travel), and put the release notes in
`changelog`. A version bump or `CHANGELOG.md` edit alone does not request publication.

On pushes to `main`, `.github/workflows/release.yml` runs the read-only Travel checks before calling the
[shared publisher](https://github.com/ScryHat/scryhat-mc-mods). CI builds and checks both jars for every
Minecraft version and runs Fabric game tests and NeoForge server startup checks on the first release and
newest patch of each version. Pull requests, other branches, tags and manual runs never publish.
