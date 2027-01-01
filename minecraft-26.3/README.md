# Sculk Anomaly Analyzer 2.2.0 — source candidate

Fabric | Minecraft Java Edition | English and Russian

| Minecraft | Mod version | JDK | Fabric Loader | Fabric API | Gradle |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | 2.3.0+1.20.1 | 17 | 0.16.14 | 0.92.1+1.20.1 | 8.8 |
| 26.3 | 2.3.0+26.3 | 25 | 0.20.1 | 0.170.0+26.3 | 9.6.0 |

## New in 2.3.0: Lost Archives

- Write, edit and erase your own field notes at any time. Right-click the journal in either hand; no research instrument is needed. Notes remain shared with the research PC.
- The archive starts empty. Discover 35 distinct physical documents from the lost Echo-07 expedition. Hold a document in your main hand and the journal in your off hand; use the document to file it. Duplicate records cannot overwrite the archive and are not consumed.
- Explore abandoned underground laboratories beside newly generated Ancient Cities. Each valid city has a deterministic 35% selection chance; a lab is placed only if a safe non-overlapping location exists. Laboratories contain research equipment, a sample display, and an archive chest with 5–7 distinct records drawn from seven groups. Explore more laboratories to complete the collection.
- Archives are stored separately from your 64-entry field notebook, so collecting documents cannot erase handwritten notes. The older automatic lore chapters have been removed; old instrument reports and personal notes are retained.
- Additional sculk growth begins on day 10 and increases by 6% per in-game day, compounded, up to 8x the base attempt rate. The stock old 4% configuration migrates with a backup; customized rates are retained.

Laboratories generate only when new Ancient City starts are generated. Existing worlds need exploration of newly generated terrain; existing cities are not retroactively changed. Back up your world before updating.

## New in 2.1.1

New vibration suppressors stand two blocks tall. Leave air above the placement point. Right-click either section to toggle the unit. Breaking either section in survival drops one suppressor. The eight-block range is measured from the base.

Existing one-block units keep working in place. To upgrade one, pick it up and place it again with room above it. Back up your world before updating.

## New in 2.1.0

- The modular research PC keeps its original CRT and animated trace. The tower, keyboard, and mouse have clearer controls and a matching finish.
- The three-block laboratory table keeps its open center, paper stacks, books, and free workspace. The microscope, sensor, and suppressor now share the same cream, graphite, and copper details.
- The handheld scanner has a brighter teal screen and sits higher in first-person view. The journal keeps its original cover symbol and bookmark.
- The monitoring station now has a CRT map display, a two-row keyboard, tuning knobs, status lights, and rear connectors. Right-click it for the live sensor report.
- The seismograph keeps its two dials and animated trace. A paper chart and rollers now sit on top.
- The containment chamber has clear front and side windows, a braced frame, and a sample platform. The two-block chamber, legacy single block, and inventory icon share the same design.

The 2.1.0 models and pixel art are AI-assisted revisions based on Insuryx's original Blockbench work and existing mod textures.

## Installation

Back up your world. Remove the older JAR from the mods folder, then install the matching Fabric Loader, Fabric API, and one gameplay JAR for your Minecraft version. Use the same build on client and server. Existing IDs are preserved. Old-world migration has not been manually tested.

[Crafting recipes](CRAFTING_RECIPES.md) | [Changelog](CHANGELOG.md) | [Verification](VERIFICATION.md) | [Replacing models](MODELS.md)

## Your first investigation

1. Craft the workstation or place its monitor, PC case, mouse, and keyboard together in one block space. Right-click with an empty hand to open the workstation. Scan at a radius of 5 or 10 blocks; the radar shows vertical layers. To toggle the portable detector, hold it in your main hand and right-click in the air.
2. Hold a research journal in your off hand. The PC stores scan results. The Journal tab lets you read observations and edit your personal notes. You can also use the `/sculk_note text` command. Right-click the journal to open the notebook anytime; it stores up to 64 entries and supports notes up to 240 characters. Archived documents are stored separately.
3. Open the microscope and insert one specimen: sculk, sculk vein, either sensor, sculk catalyst, or sculk shrieker. The diagram and finding update immediately. If you hold a journal, the new finding is recorded there. Duplicates are skipped as long as the original entry remains in the journal. If you inserted a specimen without a journal, reopen the instrument while holding one. Retrieve the specimen after research or leave it in the microscope.
4. Place remote sensors and a monitoring station in the same dimension. Right-click a sensor to view a graph of the last 24 vibration readings within 10 blocks. Right-click the station to view up to eight of the nearest available sensors within 64 blocks, one per page. Reopen the report to refresh it. Unloaded chunks are skipped.
5. Place a vibration suppressor near an instrument or sculk source. It starts enabled; right-click to toggle it. If the vibration source or receiving instrument is within eight blocks, the seismograph and remote sensor skip the reading. Suppression also covers both points involved in additional growth. Vanilla sensors, shriekers, catalysts, and Warden behavior remain unchanged.

Original Blockbench models and textures by Insuryx; 2.1.x model revisions and the new 2.3.0 paper icon and laboratory layout were AI-assisted.

## Growth configuration

The server creates `config/sculk_analyzer.properties`. In single-player, use your profile's config folder. Edit the file while the game or server is stopped, then restart it.

| Setting | Default | Description |
| --- | --- | --- |
| enabled | true | false disables only additional growth |
| startDay | 10 | Day index, from 0 to 1,000,000 |
| dailyGrowth | 0.06 | Daily fractional increase, from 0 to 1 |
| intervalTicks | 100 | Ticks per base attempt, from 20 to 72,000 |
| maxMultiplier | 8 | Multiplier cap, from 1 to 20 |
| checksPerTick | 4 | Candidate position checks per tick, from 1 to 16 |

A day is the integer part of Overworld time divided by 24,000. Before tick 240,000, only vanilla rules apply. Afterward, the default attempt rate is multiplied by `min(8, 1.06^(day - 10))`. At 20 TPS, that is one attempt about every five seconds on day 10, increasing to at most 1.6 attempts per second once the cap is reached. Success depends on available space. Setting world time backward recalculates the rate. An invalid numeric format disables additional growth until the configuration is corrected and the game is restarted.

The mechanic runs in the Overworld when players are present. The server remembers up to 512 sculk sources in memory, discovers them when sculk blocks with data load, and selectively checks positions near players. Each world allows no more than one growth attempt per tick. Only already-loaded chunks are checked. Veins appear in empty space on stone, deepslate, tuff, or dripstone blocks. The original terrain, buildings, and container contents are preserved. Veins may also appear on stone placed by players. Disabling growth does not remove previously grown veins.

## Building and testing

Run the commands from the extracted source directory using the matching Java version. Use `gradlew.bat` on Windows. The game tests use a separate temporary world, with test code excluded from the gameplay build.

| Minecraft | Build | GameTest |
| --- | --- | --- |
| 1.20.1 | `./gradlew build` | `./gradlew -PgameTest runGameTest` |
| 26.3 | `./gradlew build` | `./gradlew -PportTest runGameTest` |

The gameplay JAR is in `build/libs`. Run `python3 verify_release.py` from the source directory to validate its resources and metadata.

Copyright (c) 2026 Insuryx. [All Rights Reserved](LICENSE).
