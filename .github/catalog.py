"""Check the release jars Gradle staged in build/release; optionally add them to a catalog checkout.

There are two jars, one per loader, for each Minecraft version that has a file in versions/.

Without arguments: validate them all and print `version=` and `minecraft=` lines (for $GITHUB_OUTPUT).
With --published CATALOG: print `published=true|false`: whether all of this version's jars are already there.
With --catalog CATALOG: copy the jars that aren't there yet into CATALOG/mods/travel/<minecraft>/ and update the
READMEs and mod.json the download site reads. Never commits or pushes.
"""

import argparse
import datetime
import json
from pathlib import Path
import re
import shutil
import tomllib
import zipfile


ROOT = Path(__file__).resolve().parents[1]
MOD_ID = "travel"
NAME = "Travel"
SOURCE = "https://github.com/ScryHat/travel"
SUMMARY = "Reworks how players travel, with a game rule for each change."
LOADERS = ("fabric", "neoforge")
MAIN_CLASS = "com/scryhat/travel/Travel.class"
VERSION = r"\d+(?:\.\d+)+"


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def version_key(value):
    return tuple(map(int, value.split(".")))


def properties(path):
    lines = path.read_text(encoding="utf-8").splitlines()
    return dict(line.split("=", 1) for line in lines if "=" in line and not line.lstrip().startswith("#"))


def minecraft_versions():
    """The Minecraft versions to release for, newest first."""
    return sorted((path.stem for path in (ROOT / "versions").glob("*.properties")), key=version_key, reverse=True)


def validate(minecraft):
    """Check the jars for one Minecraft version. Returns its properties and the jars."""
    props = properties(ROOT / "gradle.properties") | properties(ROOT / f"versions/{minecraft}.properties")
    require(props["minecraft_version"] == minecraft, f"versions/{minecraft}.properties is for another version")
    mc, version = props["minecraft_version"], props["mod_version"]
    for value in (mc, version):
        require(re.fullmatch(VERSION, value), f"Expected a dotted numeric version: {value}")
    folder = ROOT / "build/release" / mc
    jars = [folder / f"{MOD_ID}_{mc}_{loader}_{version}.jar" for loader in LOADERS]
    require(set(folder.glob("*.jar")) == set(jars), f"Expected exactly {[j.name for j in jars]} in {folder}")
    for loader, path in zip(LOADERS, jars):
        with zipfile.ZipFile(path) as jar:
            require(jar.testzip() is None and MAIN_CLASS in jar.namelist(), f"Not a {NAME} jar: {path}")
            if loader == "fabric":
                meta = json.loads(jar.read("fabric.mod.json"))
                deps = meta["depends"]
                require(meta["id"] == MOD_ID and meta["version"] == version
                        and deps["minecraft"] == "~" + mc
                        and deps["fabricloader"] == ">=" + props["fabric_loader_version"]
                        and deps["fabric-api"] == ">=" + props["fabric_api_version"]
                        and deps["java"] == ">=" + props["java_version"], f"Wrong Fabric metadata in {path}: {deps}")
            else:
                meta = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode())
                deps = {dep["modId"]: dep["versionRange"] for dep in meta["dependencies"][MOD_ID]}
                require(meta["mods"][0]["modId"] == MOD_ID and meta["mods"][0]["version"] == version
                        and deps["minecraft"] == f"[{mc},{props['next_minecraft_version']})"
                        and deps["neoforge"] == f"[{props['neoforge_version']},)",
                        f"Wrong NeoForge metadata in {path}: {deps}")
    return props, jars


def targets(catalog, props, jars):
    return [catalog / "mods" / MOD_ID / props["minecraft_version"] / jar.name for jar in jars]


def published(catalog, props, jars):
    """True when this mod_version's jars are already in the catalog (built from whatever source they were)."""
    return all(target.exists() for target in targets(catalog, props, jars))


def table(text, header):
    """Return (lines, start, end): the rows of the Markdown table under `header`, start..end exclusive."""
    lines = text.splitlines(keepends=True)
    require(lines.count(header + "\n") == 1, f"Missing or ambiguous table: {header}")
    start = lines.index(header + "\n") + 2
    end = start
    while end < len(lines) and lines[end].startswith("|"):
        end += 1
    return lines, start, end


def cells(row):
    return [cell.strip() for cell in row.strip().strip("|").split("|")]


def patches(props):
    """The patches of this Minecraft version that the jars also run on, up to the newest."""
    mc, newest = props["minecraft_version"], props["newest_minecraft_version"]
    return [] if newest == mc else [f"{mc}.{n}" for n in range(1, int(newest.removeprefix(mc + ".")) + 1)]


def supported(props):
    """The Minecraft versions the jars run on, for people to read: "26.1, 26.1.1 and 26.1.2"."""
    *others, last = [props["minecraft_version"], *patches(props)]
    return f"{', '.join(others)} and {last}" if others else last


def requirements_md(props):
    mc, java = props["minecraft_version"], props["java_version"]
    return f"""## Requirements

Works on Minecraft {supported(props)}.

### Fabric
| Requirement | Version |
|---|---|
| Fabric Loader | {props['fabric_loader_version']} or newer |
| Fabric API | the build for your Minecraft version, {props['fabric_api_version']} or newer |
| Java | {java} or newer (bundled with the official launcher) |

See the [Fabric installation guide](../../../README.md#installing-a-fabric-mod).

### NeoForge
| Requirement | Version |
|---|---|
| NeoForge | {props['neoforge_version']} or newer (any {mc}.x build) |
| Java | {java} or newer (bundled with the official launcher; needed separately to run the NeoForge installer) |

See the [NeoForge installation guide](../../../README.md#installing-a-neoforge-mod).

"""


def new_mod_readme():
    """The mod's page in the catalog, for its first release. Edited by hand there afterwards."""
    return f"""# {NAME} (`{MOD_ID}`)

{SUMMARY}

- **Source code:** <{SOURCE}>
- **Loaders:** Fabric and NeoForge (one jar per loader)
- **Side:** needed on both the server and every client

## Downloads

| Minecraft | Mod version | Fabric | NeoForge | Changes |
|---|---|---|---|---|

Each Minecraft version's folder lists the loader, Fabric API and Java versions its jars need, and the changelog for
the releases in it. For how to install, see the [installation guide](../../README.md#fabric-or-neoforge).
"""


def publish(catalog, props, jars):
    mc, version = props["minecraft_version"], props["mod_version"]
    require((catalog / "mods").is_dir(), f"Expected a catalog checkout with a mods/ folder: {catalog}")
    mod = catalog / "mods" / MOD_ID
    folder = mod / mc
    root_doc, mod_doc, version_doc, metadata = (catalog / "README.md", mod / "README.md",
                                                folder / "README.md", mod / "mod.json")
    for path in (mod, folder, root_doc, mod_doc, version_doc, metadata, *targets(catalog, props, jars)):
        require(not path.is_symlink(), f"Refusing symlink: {path}")
    for jar, target in zip(jars, targets(catalog, props, jars)):
        require(not target.exists() or target.read_bytes() == jar.read_bytes(),
                f"{target.name} is already published with different contents. Bump mod_version to release again.")

    changes = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    section = re.search(rf"^## {re.escape(version)}\n(.+?)(?=^## |\Z)", changes, re.M | re.S)
    require(section and section[1].strip(), f"Add a ## {version} section to CHANGELOG.md")
    notes = section[1].strip()

    # Every release in the catalog, this one included.
    releases = {(mc, version)}
    for path in mod.glob("*/*.jar"):
        match = re.fullmatch(rf"{MOD_ID}_({VERSION})_(fabric|neoforge)_({VERSION})\.jar", path.name)
        require(match and match[1] == path.parent.name, f"Unexpected catalog layout: {path}")
        releases.add((match[1], match[3]))
    games = sorted({game for game, _ in releases}, key=version_key, reverse=True)
    latest = max((v for _, v in releases), key=version_key)
    newest_for_mc = version == max((v for game, v in releases if game == mc), key=version_key)

    # Root README: one row per mod.
    header = "| Mod | What it does | Minecraft | Loaders | Latest |"
    lines, start, end = table(root_doc.read_text(encoding="utf-8"), header)
    row = f"| [{NAME}](mods/{MOD_ID}/) (`{MOD_ID}`) | {SUMMARY} | {', '.join(games)} | Fabric, NeoForge | {latest} |\n"
    ours = [i for i in range(start, end) if lines[i].startswith(f"| [{NAME}](mods/{MOD_ID}/)")]
    require(len(ours) <= 1, "Duplicate Travel row in the root README")
    if ours:
        lines[ours[0]] = row
    else:
        lines.insert(end, row)
    root = "".join(lines)

    # Mod README: one row per release, newest first, the newest marked (latest).
    header = "| Minecraft | Mod version | Fabric | NeoForge | Changes |"
    lines, start, end = table(
        mod_doc.read_text(encoding="utf-8") if mod_doc.exists() else new_mod_readme(), header)
    rows = {}
    for line in lines[start:end]:
        game, mod_version = cells(line)[:2]
        mod_version = mod_version.replace("(latest)", "").strip()
        rows[(game, mod_version)] = line
    fabric, neoforge = (jar.name for jar in jars)
    rows[(mc, version)] = (f"| {mc} | {version} | [jar]({mc}/{fabric}) | [jar]({mc}/{neoforge}) "
                           f"| [{mc}/]({mc}/README.md) |\n")
    ordered = sorted(rows, key=lambda r: (version_key(r[1]), version_key(r[0])), reverse=True)
    body = []
    for key in ordered:
        line = re.sub(r"^\| ([^|]+) \| [^|]+ \|", f"| {key[0]} | {key[1]} |", rows[key])
        if key[1] == latest:
            line = line.replace(f"| {key[1]} |", f"| {key[1]} (latest) |", 1)
        body.append(line)
    lines[start:end] = body
    overview = "".join(lines)

    # Version README: jar table, requirements (from the newest release for this Minecraft), changelog.
    if version_doc.exists():
        details = version_doc.read_text(encoding="utf-8")
    else:
        details = (f"# {NAME} for Minecraft {mc}\n\nJars in this folder are for **Minecraft: Java Edition {mc}** and its patches. "
                   f"Back to [{NAME}](../README.md).\n\n| Mod version | Fabric | NeoForge |\n|---|---|---|\n\n"
                   f"Needed on both the server and every client.\n\n{requirements_md(props)}## Changelog\n")
    lines, start, end = table(details, "| Mod version | Fabric | NeoForge |")
    rows = {cells(line)[0]: line for line in lines[start:end]}
    rows[version] = f"| {version} | [{fabric}]({fabric}) | [{neoforge}]({neoforge}) |\n"
    lines[start:end] = [rows[v] for v in sorted(rows, key=version_key, reverse=True)]
    details = "".join(lines)
    if newest_for_mc:
        details = re.sub(r"^## Requirements\n.*?(?=^## Changelog\n)", requirements_md(props), details,
                         count=1, flags=re.M | re.S)
    require(details.count("## Changelog\n") == 1, f"Missing changelog in {version_doc}")
    if not re.search(rf"^### {re.escape(version)} \(", details, re.M):
        date = datetime.datetime.now(datetime.timezone.utc).date()
        details = details.replace("## Changelog\n", f"## Changelog\n\n### {version} ({date})\n{notes}\n", 1)

    # mod.json, read by the download site: requirements per Minecraft version.
    site = json.loads(metadata.read_text(encoding="utf-8")) if metadata.exists() else {
        "name": NAME, "description": SUMMARY, "source": SOURCE, "side": "both", "requirements": {}}
    if newest_for_mc:
        java = {"name": "Java", "min": props["java_version"]}
        site["requirements"][mc] = {
            "fabric": [{"name": "Fabric Loader", "min": props["fabric_loader_version"]},
                       {"name": "Fabric API", "min": props["fabric_api_version"]}, java],
            "neoforge": [{"name": "NeoForge", "min": props["neoforge_version"]}, java],
        }
        site["requirements"] = dict(sorted(site["requirements"].items(),
                                           key=lambda item: version_key(item[0]), reverse=True))

    # Patches this folder's jars also run on, so the site offers them there. Ones added by earlier releases stay.
    works_on = {*site.get("worksOn", {}).get(mc, []), *patches(props)}
    if works_on:
        site.setdefault("worksOn", {})[mc] = sorted(works_on, key=version_key)

    folder.mkdir(parents=True, exist_ok=True)
    for jar, target in zip(jars, targets(catalog, props, jars)):
        if not target.exists():
            shutil.copyfile(jar, target)
    for path, text in ((root_doc, root), (mod_doc, overview), (version_doc, details)):
        path.write_text(text, encoding="utf-8", newline="\n")
    metadata.write_text(json.dumps(site, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--catalog", type=Path, help="update this local catalog checkout (no commit, no push)")
    group.add_argument("--published", type=Path, help="say whether this version is already in this catalog")
    args = parser.parse_args()
    releases = [validate(minecraft) for minecraft in minecraft_versions()]
    if args.published:
        print(f"published={str(all(published(args.published, *release) for release in releases)).lower()}")
    else:
        print(f"version={releases[0][0]['mod_version']}")
        print(f"minecraft={', '.join(props['minecraft_version'] for props, _ in releases)}")
    if args.catalog:
        for release in releases:
            if not published(args.catalog, *release):
                publish(args.catalog, *release)
