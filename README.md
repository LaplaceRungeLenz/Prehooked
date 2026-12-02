# Prehooked 1.7.10

中文说明见 [docs/INSTALL.zh-CN.md](docs/INSTALL.zh-CN.md)。

Prehooked is a Minecraft 1.7.10 port of the original
[Hooked](https://github.com/thecodewarrior/Hooked) grappling-hook mod. It keeps the five original hook tiers and
integrates directly with the Baubles Expanded inventory used by GT New Horizons.
This mod is developed for personal use.

## Compatibility

- GT New Horizons `2.9.2` with Baubles Expanded `2.2.29-GTNH`.
- Minecraft `1.7.10`, Forge `10.13.4.1614`, Java 8-compatible bytecode.
- Client and dedicated server must install the same Prehooked JAR. Baubles Expanded is required.

The release is compiled against Baubles Expanded `2.1.19-GTNH` and uses `BaublesApi`, `IBauble`, and
`BaubleType.UNIVERSAL`.

The user-facing mod name, Gradle project name, and release artifact are `Prehooked`. The internal Forge mod ID,
resource namespace, network channel, and configuration filename remain `hooked` so existing 1.0.0-gtnh test worlds
and registered items remain compatible.

## Features and controls

- Wooden, Iron, Diamond, Red, and Ender hooks follow the default ranges, speeds, and anchor limits of
  [ReHooked 1.8.3 for Minecraft 1.20.1](https://modrinth.com/mod/rehooked/version/yiXoBbe7).
- Server-authoritative firing, block ray tracing, anchor state, movement, and bounded network input.
- Client prediction plus synchronized rope rendering and direction-oriented 3D fired-hook models for other players.
- Configurable per-tier range, projectile speed, player pull speed, retract speed, and anchor count with automatic
  server-to-client settings synchronization and disconnect recovery.
- Universal Baubles slot support; only one hook can be equipped at a time.
- Persistent planted anchors across ordinary save/logout, with safe cleanup for death, dimension changes, broken
  anchor blocks, and removed hook items.
- English and Simplified Chinese localization; inventory item artwork remains separate from the new fired-hook model
  materials.

Default controls:

- `C`: fire the equipped hook.
- Shift + `C`: retract a single hook along the line of sight.
- Space: release all ordinary hooks. A planted hook carries the last tick of movement into the release with at least
  0.75 blocks/tick of upward velocity in open air. Crouch while releasing to detach without the lift.
- Red Hook: one planted hook pulls you to it. Two or more grant flight within the box between the anchors.
  Use Shift + `C` to remove individual hooks. Disabling Red Hook flight in the config enables ordinary releases.
- Sneak + right-click a multi-anchor hook item: toggle its one-anchor limit.

The three hook bindings can be changed under Minecraft Controls. See [configuration](docs/CONFIGURATION.md) or the Chinese
installation guide for configuration details.

## Build

Use the Java version selected by `.java-version`, then run:

```powershell
.\gradlew.bat build
```

The build runs Spotless and Checkstyle checks and creates production and sources JARs under `build/libs`.
CI also verifies the production JAR's metadata, embedded licenses, and Java 8 bytecode, and records SHA-256
checksums for the build artifacts. Tagged releases include `SHA256SUMS.txt` for their attached JARs.

## Credits and licensing

This port is based on upstream commit `2035946b08b15a14224b36d1c46b19cf8391ffd2`. Hooked was created by
thecodewarrior; upstream credits Daniel Astral for the item textures and Terraria for the hook design inspiration.

This is a multi-license repository: Prehooked-specific contributions use the [BSD 2-Clause License](LICENSE), while
code and art copied or adapted from the pinned Hooked revision retain its verbatim
[MIT License](LICENSES/Hooked-MIT.txt). Both notices are embedded in release JARs. ReHooked handling and feedback are credited under
[its BSD 2-Clause license](LICENSES/ReHooked-BSD-2-Clause.txt). The exact code and asset provenance
is documented in [NOTICE.md](NOTICE.md).
