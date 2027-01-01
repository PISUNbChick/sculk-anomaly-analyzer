# Sculk Anomaly Analyzer

A Fabric mod for studying sculk anomalies using scientific equipment in Minecraft. Assemble a workstation, scan local sculk, map the surrounding area with a radar, record observations, monitor vibrations, analyze specimens, and set up containment and remote monitoring systems.

## Current releases

| Minecraft | Mod version | Java | Source | Download |
| --- | --- | --- | --- | --- |
| 1.20.1 | 2.3.0 | 17 | [Source](minecraft-1.20.1/) | [JAR](archive/2.3.0%2B1.20.1/sculk-anomaly-analyzer-2.3.0%2B1.20.1.jar) |
| 26.3 | 2.3.0 | 25 | [Source](minecraft-26.3/) | [JAR](archive/2.3.0%2B26.3/sculk-anomaly-analyzer-2.3.0%2B26.3.jar) |

All published builds from 1.8.0 onward, including revisions and both supported Minecraft versions, are in [archive/](archive/). Each folder contains a mod JAR and source archive. Only use the matching JAR in a Minecraft instance.

## New in 2.3.0: Lost Archives

- Write, edit and erase your own field notes at any time. Right-click the journal in either hand; no research instrument is needed. Notes remain shared with the research PC.
- The archive starts empty. Discover 35 distinct physical documents from the lost Echo-07 expedition. Hold a document in your main hand and the journal in your off hand; use the document to file it. Duplicate records cannot overwrite the archive and are not consumed.
- Explore abandoned underground laboratories beside newly generated Ancient Cities. Each valid city has a deterministic 35% selection chance; a lab is placed only if a safe non-overlapping location exists. Laboratories contain research equipment, a sample display, and an archive chest with 5–7 distinct records drawn from seven groups. Explore more laboratories to complete the collection.
- Archives are stored separately from your 64-entry field notebook, so collecting documents cannot erase handwritten notes. The older automatic lore chapters have been removed; old instrument reports and personal notes are retained.
- Additional sculk growth begins on day 10 and increases by 6% per in-game day, compounded, up to 8x the base attempt rate. The stock old 4% configuration migrates with a backup; customized rates are retained.

Laboratories generate only when new Ancient City starts are generated. Existing worlds need exploration of newly generated terrain; existing cities are not retroactively changed. Back up your world before updating.

[Changelog](docs/2.3.0/CHANGELOG.md) | [Verification](docs/2.3.0/VERIFICATION.md) | [SHA-256](docs/2.3.0/SHA256SUMS.txt)

![Abandoned research laboratory](docs/2.3.0/laboratory_26_3.png)

## Previous release 2.2.0: Echo-07

- A four-tab field journal for handwritten notes, samples, instrument reports and the lore archive.
- Add, edit and erase notes in the game interface; erasure requires confirmation. Up to 64 entries with 240 characters per note. The workstation shares the same journal data.
- Discover the lost Echo-07 expedition by completing five research milestones: PC scan, microscope specimen, vibration, linked monitoring station and suppressor activation.
- The monitoring station has its own read-only field report. Previous equipment, textures, models, recipes and growth rules remain intact.

Hold the journal in your off hand while operating instruments. Open it in either hand to read the archive and track your progress. Keep your handwritten observations: at capacity, the journal removes the oldest instrument report rather than a handwritten note. Back up existing worlds before updating.

[Changelog](docs/2.2.0/CHANGELOG.md) | [Verification](docs/2.2.0/VERIFICATION.md) | [SHA-256](docs/2.2.0/SHA256SUMS.txt)

## New in 2.1.1

New vibration suppressors stand two blocks tall. Leave air above the placement point. Right-click either section to toggle the unit. Breaking either section in survival drops one suppressor. The eight-block range is measured from the base.

Existing one-block units keep working in place. To upgrade one, pick it up and place it again with room above it. Back up your world before updating.

![Two suppressors, one off and one on](docs/2.1.1/suppressor.png)

[Changelog](docs/2.1.1/CHANGELOG.md) | [Models](models/blockbench/2.1.1/) | [Verification](docs/2.1.1/VERIFICATION.md) | [SHA-256](docs/2.1.1/SHA256SUMS.txt)

## What's new in 2.1.0

- The modular research PC keeps its original CRT and animated trace. The tower, keyboard, and mouse have clearer controls and a matching finish.
- The three-block laboratory table keeps its open center, paper stacks, books, and free workspace. The microscope, sensor, and suppressor now share the same cream, graphite, and copper details.
- The handheld scanner has a brighter teal screen and sits higher in first-person view. The journal keeps its original cover symbol and bookmark.
- The monitoring station now has a CRT map display, a two-row keyboard, tuning knobs, status lights, and rear connectors. Right-click it for the live sensor report.
- The seismograph keeps its two dials and animated trace. A paper chart and rollers now sit on top.
- The containment chamber has clear front and side windows, a braced frame, and a sample platform. The two-block chamber, legacy single block, and inventory icon share the same design.

The 2.1.0 models and pixel art are AI-assisted revisions based on Insuryx's original Blockbench work and existing mod textures.

[![Research laboratory in Minecraft](docs/2.1.0/screenshots/01-laboratory.png)](docs/2.1.0/screenshots/)

[In-game gallery](docs/2.1.0/screenshots/) | [Contact sheet](docs/2.1.0/Contact_sheet.png) | [Model preview](docs/2.1.0/Model_preview_2.1.0.png)

[Changelog](docs/2.1.0/CHANGELOG.md) | [Editable Blockbench models](models/blockbench/2.1.0/) | [Model guide](docs/2.1.0/MODELS.md) | [Verification](docs/2.1.0/VERIFICATION.md) | [SHA-256](docs/2.1.0/SHA256SUMS.txt)

## Features introduced in 2.0.0

- Microscope for specimen analysis and shared journal observations.
- Remote sculk sensors and a monitoring station.
- Vibration suppressor and configurable additional sculk growth starting on the tenth in-game day, with capped daily acceleration.
- Fourteen recipes, including an amethyst shard replacing the catalyst in the containment chamber recipe.

See the [changelog](docs/2.0.0/CHANGELOG.md), [crafting recipes](docs/2.0.0/CRAFTING_RECIPES.md) and [Blockbench model guide](docs/2.0.0/MODELS.md). Editable placeholder models are available in [models/blockbench/2.0.0](models/blockbench/2.0.0/).

### Requirements

- Minecraft 1.20.1: Fabric Loader 0.16.14+, Fabric API 0.92.1+1.20.1, Java 17.
- Minecraft 26.3: Fabric Loader 0.20.1+, Fabric API 0.170.0+26.3, Java 25.

Place the matching JAR in the Fabric `mods` folder and install Fabric API. Back up your world before changing versions.

### Building

Enter the appropriate source directory, use the matching Java version and run `./gradlew build` (Linux/macOS) or `gradlew.bat build` (Windows). Dependencies are fetched from the official repositories declared in the build files. See each source README for server GameTest instructions.

### Bugs and feedback

Please use **Issues** to report problems. Include Minecraft and mod versions, Fabric Loader and Fabric API versions, reproduction steps and relevant crash-log excerpts. Remove passwords, tokens, private server addresses and personal information from logs. See the verification notes for current test results.

### License

Copyright (c) 2026 Insuryx. All Rights Reserved. The source is publicly visible for inspection and bug reporting; it is not released under an open-source license. See [LICENSE](LICENSE). Third-party dependencies and materials keep their own licenses.
