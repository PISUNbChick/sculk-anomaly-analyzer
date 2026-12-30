# Sculk Anomaly Analyzer

A Fabric mod for studying sculk anomalies using scientific equipment in Minecraft. Assemble a workstation, scan local sculk, map the surrounding area with a radar, record observations, monitor vibrations, analyze specimens, and set up containment and remote monitoring systems.

## Current releases

| Minecraft | Mod version | Java | Source | Download |
| --- | --- | --- | --- | --- |
| 1.20.1 | 2.0.1 | 17 | [Source](minecraft-1.20.1/) | [JAR](archive/2.0.1%2B1.20.1/sculk-anomaly-analyzer-2.0.1%2B1.20.1.jar) |
| 26.3 | 2.0.1 | 25 | [Source](minecraft-26.3/) | [JAR](archive/2.0.1%2B26.3/sculk-anomaly-analyzer-2.0.1%2B26.3.jar) |

All published builds from 1.8.0 onward, including revisions and both supported Minecraft versions, are in [archive/](archive/). Each folder contains a mod JAR and source archive. Only use the matching JAR in a Minecraft instance.

## What's new in 2.0.1

- Updated author-created microscope, remote sensor, and vibration suppressor models using the mod's existing pixel textures.
- Matching active and inactive geometry, revised collision shapes, and one-block-compatible placement.
- Monitoring station model and research mechanics are unchanged.

[Changelog](docs/2.0.1/CHANGELOG.md) | [Editable Blockbench models](models/blockbench/2.0.1/) | [Verification](docs/2.0.1/VERIFICATION.md)

## Features introduced in 2.0.0

- Microscope for specimen analysis and shared journal observations.
- Remote sculk sensors and a monitoring station.
- Vibration suppressor and configurable additional sculk growth starting on the tenth in-game day, with capped daily acceleration.
- Fourteen recipes, including an amethyst shard replacing the catalyst in the containment chamber recipe. The monitoring station uses a replaceable placeholder model.

See the [changelog](docs/2.0.0/CHANGELOG.md), [crafting recipes](docs/2.0.0/CRAFTING_RECIPES.md) and [Blockbench model guide](docs/2.0.0/MODELS.md). Editable placeholder models are available in [models/blockbench/2.0.0](models/blockbench/2.0.0/).

### Requirements

- Minecraft 1.20.1: Fabric Loader 0.16.14+, Fabric API 0.92.1+1.20.1, Java 17.
- Minecraft 26.3: Fabric Loader 0.20.1+, Fabric API 0.170.0+26.3, Java 25.

Place the matching JAR in the Fabric `mods` folder and install Fabric API. Back up your world before changing versions.

### Building

Enter the appropriate source directory, use the matching Java version and run `./gradlew build` (Linux/macOS) or `gradlew.bat build` (Windows). Dependencies are fetched from the official repositories declared in the build files. See each source README for server GameTest instructions.

### Bugs and feedback

Please use **Issues** to report problems. Include Minecraft and mod versions, Fabric Loader and Fabric API versions, reproduction steps and relevant crash-log excerpts. Remove passwords, tokens, private server addresses and personal information from logs. See the verification notes for current test results. Actual client GUI, audio, extended-load testing, and migration of old worlds still require verification.

### License

Copyright (c) 2026 Insuryx. All Rights Reserved. The source is publicly visible for inspection and bug reporting; it is not released under an open-source license. See [LICENSE](LICENSE). Third-party dependencies and materials keep their own licenses.
