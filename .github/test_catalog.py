"""Exercise the publisher against throwaway catalogs, after `./gradlew build releaseJars` for each Minecraft version."""

import json
from pathlib import Path
import tempfile
import unittest

import catalog

ROOT_README = "| Mod | What it does | Minecraft | Loaders | Latest |\n|---|---|---|---|---|\n"

# Shaped like scryhat-mc-mods as it stands: an older release, in the hand-written format.
OLD_MOD_README = """# Travel (`travel`)

## Downloads

| Minecraft | Mod version | Fabric | NeoForge | Changes |
|---|---|---|---|---|
| 1.0 | 0.0 (latest) | [jar](1.0/travel_1.0_fabric_0.0.jar) | none | [1.0/](1.0/README.md) |

## What it does
Hand-written text that must survive.
"""


class CatalogTest(unittest.TestCase):
    def setUp(self):
        self.releases = [catalog.validate(minecraft) for minecraft in catalog.minecraft_versions()]
        self.props, self.jars = self.releases[0]
        self.mc, self.version = self.props["minecraft_version"], self.props["mod_version"]
        self.directory = tempfile.TemporaryDirectory()
        self.root = Path(self.directory.name)
        (self.root / "mods").mkdir()
        (self.root / "README.md").write_text(ROOT_README)
        self.mod = self.root / "mods" / catalog.MOD_ID

    def tearDown(self):
        self.directory.cleanup()

    def snapshot(self):
        return {p: p.read_bytes() for p in self.root.rglob("*") if p.is_file()}

    def test_existing_catalog(self):
        (self.mod / "1.0").mkdir(parents=True)
        (self.mod / "1.0" / "travel_1.0_fabric_0.0.jar").write_bytes(b"old")
        (self.mod / "README.md").write_text(OLD_MOD_README)
        (self.mod / "mod.json").write_text(json.dumps({"name": "Travel", "requirements": {"1.0": {}}}))
        self.assertFalse(catalog.published(self.root, self.props, self.jars))

        catalog.publish(self.root, self.props, self.jars, "Fixture notes")
        self.assertTrue(catalog.published(self.root, self.props, self.jars))
        overview = (self.mod / "README.md").read_text()
        self.assertIn("Hand-written text that must survive.", overview)
        self.assertIn(f"| {self.mc} | {self.version} (latest) |", overview)
        self.assertIn("| 1.0 | 0.0 |", overview)
        self.assertLess(overview.index(f"| {self.mc} |"), overview.index("| 1.0 |"))
        self.assertEqual(overview.count("(latest)"), 1)
        root = (self.root / "README.md").read_text()
        self.assertIn(f"| {self.mc}, 1.0 | Fabric, NeoForge | {self.version} |", root)
        site = json.loads((self.mod / "mod.json").read_text())
        self.assertEqual(list(site["requirements"]), [self.mc, "1.0"])
        self.assertEqual(set(site["requirements"][self.mc]), {"fabric", "neoforge"})
        self.assertEqual(site.get("worksOn", {}).get(self.mc, []), catalog.patches(self.props))
        details = (self.mod / self.mc / "README.md").read_text()
        self.assertIn(f"### {self.version} (", details)
        self.assertIn("Fixture notes", details)
        self.assertIn(f"Works on Minecraft {catalog.supported(self.props)}.", details)
        self.assertIn(f"| NeoForge | {self.props['neoforge_version']} or newer", details)
        for jar in self.jars:
            self.assertEqual((self.mod / self.mc / jar.name).read_bytes(), jar.read_bytes())
            self.assertIn(f"[jar]({self.mc}/{jar.name})", overview)
            self.assertIn(f"[{jar.name}]({jar.name})", details)

    def test_new_catalog_repeat_and_refuse(self):
        catalog.publish(self.root, self.props, self.jars, "Fixture notes")
        overview = (self.mod / "README.md").read_text()
        self.assertIn(f"| {self.mc} | {self.version} (latest) |", overview)

        before = self.snapshot()
        catalog.publish(self.root, self.props, self.jars, "Fixture notes")
        self.assertEqual(self.snapshot(), before, "publishing the same build twice must change nothing")

        (self.mod / self.mc / self.jars[-1].name).write_bytes(b"a different build")
        before = self.snapshot()
        self.assertTrue(catalog.published(self.root, self.props, self.jars))
        with self.assertRaisesRegex(SystemExit, "Bump mod_version"):
            catalog.publish(self.root, self.props, self.jars, "Fixture notes")
        self.assertEqual(self.snapshot(), before)

    def test_patches(self):
        props = {"minecraft_version": "26.1", "newest_minecraft_version": "26.1.2"}
        self.assertEqual(catalog.patches(props), ["26.1.1", "26.1.2"])
        self.assertEqual(catalog.supported(props), "26.1, 26.1.1 and 26.1.2")
        props["newest_minecraft_version"] = "26.1"
        self.assertEqual(catalog.patches(props), [])
        self.assertEqual(catalog.supported(props), "26.1")

    def test_every_minecraft_version(self):
        for release in self.releases:
            self.assertFalse(catalog.published(self.root, *release))
            catalog.publish(self.root, *release, "Fixture notes")
        versions = catalog.minecraft_versions()
        overview = (self.mod / "README.md").read_text()
        self.assertEqual(overview.count(f"| {self.version} (latest) |"), len(versions))
        self.assertIn(f"| {', '.join(versions)} | Fabric, NeoForge | {self.version} |",
                      (self.root / "README.md").read_text())
        self.assertEqual(list(json.loads((self.mod / "mod.json").read_text())["requirements"]), versions)
        for props, jars in self.releases:
            self.assertTrue(catalog.published(self.root, props, jars))
            details = (self.mod / props["minecraft_version"] / "README.md").read_text()
            self.assertIn(f"Works on Minecraft {catalog.supported(props)}.", details)


if __name__ == "__main__":
    unittest.main()
