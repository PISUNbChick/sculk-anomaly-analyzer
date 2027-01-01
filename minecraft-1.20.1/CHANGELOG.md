# Sculk Anomaly Analyzer 2.2.0 — source candidate

## New in 2.3.0: Lost Archives

- Write, edit and erase your own field notes at any time. Right-click the journal in either hand; no research instrument is needed. Notes remain shared with the research PC.
- The archive starts empty. Discover 35 distinct physical documents from the lost Echo-07 expedition. Hold a document in your main hand and the journal in your off hand; use the document to file it. Duplicate records cannot overwrite the archive and are not consumed.
- Explore abandoned underground laboratories beside newly generated Ancient Cities. Each valid city has a deterministic 35% selection chance; a lab is placed only if a safe non-overlapping location exists. Laboratories contain research equipment, a sample display, and an archive chest with 5–7 distinct records drawn from seven groups. Explore more laboratories to complete the collection.
- Archives are stored separately from your 64-entry field notebook, so collecting documents cannot erase handwritten notes. The older automatic lore chapters have been removed; old instrument reports and personal notes are retained.
- Additional sculk growth begins on day 10 and increases by 6% per in-game day, compounded, up to 8x the base attempt rate. The stock old 4% configuration migrates with a backup; customized rates are retained.

Laboratories generate only when new Ancient City starts are generated. Existing worlds need exploration of newly generated terrain; existing cities are not retroactively changed. Back up your world before updating.

## 2.2.0 — Echo-07

Right-click the journal in either hand. Notes, samples, instrument reports and the lore archive are now separated into four pages. Use the note field and Add/Edit/Erase buttons to manage notes without chat commands. Erasing requires a second click.

The archive follows five evidence milestones: scan the area with the complete PC; study a specimen with the microscope; read a recorded vibration from a seismograph or sensor; inspect a monitoring station with a linked sensor; and activate a suppressor while holding a journal. Complete all five to unlock the concluding chapter. The field journal and computer share the same item data. Older scan and sample entries unlock their respective chapters automatically.

Capacity is 64 entries and 240 characters per note. The journal drops the oldest instrument report at capacity; it never silently discards a handwritten note. A completely full handwritten journal rejects new entries until one is erased. The monitoring station now uses a dedicated read-only report interface.

Both versions passed the clean build, all 16 required server GameTests per version, and isolated development-client checks. Existing personal worlds were not tested; back up before updating.

## 2.1.1 (previous release)


New vibration suppressors stand two blocks tall. Leave air above the placement point. Right-click either section to toggle the unit. Breaking either section in survival drops one suppressor. The eight-block range is measured from the base.

Existing one-block units keep working in place. To upgrade one, pick it up and place it again with room above it. Back up your world before updating.

The second damping section uses the original textures at their native density. The existing item, recipe, and network behavior are unchanged.

## Earlier versions

# Sculk Anomaly Analyzer 2.1.0

- The modular research PC keeps its original CRT and animated trace. The tower, keyboard, and mouse have clearer controls and a matching finish.
- The three-block laboratory table keeps its open center, paper stacks, books, and free workspace. The microscope, sensor, and suppressor now share the same cream, graphite, and copper details.
- The handheld scanner has a brighter teal screen and sits higher in first-person view. The journal keeps its original cover symbol and bookmark.
- The monitoring station now has a CRT map display, a two-row keyboard, tuning knobs, status lights, and rear connectors. Right-click it for the live sensor report.
- The seismograph keeps its two dials and animated trace. A paper chart and rollers now sit on top.
- The containment chamber has clear front and side windows, a braced frame, and a sample platform. The two-block chamber, legacy single block, and inventory icon share the same design.
- Updated collision and selection shapes for all four directions. The original IDs, 14 recipes, storage, and research mechanics are unchanged.

The 2.1.0 models and pixel art are AI-assisted revisions based on Insuryx's original Blockbench work and existing mod textures.

## Previous release

# Sculk Anomaly Analyzer 2.0.1

- Updated the microscope, remote sensor and vibration suppressor with new user-created models and assigned existing pixel textures.
- Active and idle variants now share the same geometry. Instrument selection and collision bounds follow their updated shapes.
- The taller source models were proportionally scaled in game to fit existing single-block placements; editable originals are preserved.
- The monitoring station, crafting, sculk growth, journal and instrument mechanics are unchanged.

## Previous version

# Sculk Anomaly Analyzer 2.0.0

## Changes

- Added four craftable research devices to the mod's Creative inventory tab, with tooltips, separate model assets, and updated English and Russian translations.
- The microscope accepts one specimen, displays a cross-section diagram, and explains the observation. Each of the six sculk types has a distinct finding. A held journal stores the observation without duplicates while it remains among the most recent 24 pages. The specimen can be retrieved.
- Remote sensors retain the last 24 vibration readings and a total event count. Monitoring stations display up to eight sensors in loaded chunks within 64 blocks.
- The vibration suppressor silences nearby mod instruments and blocks additional sculk growth within eight blocks. Right-click to toggle it.
- Configurable Overworld vein growth starts at day index 10. The attempt rate increases by 4% per in-game day, up to 8 times the base rate by default. Existing surfaces remain intact. Server configuration allows growth to be adjusted or disabled.
- Replaced the sculk catalyst with an amethyst shard in the containment chamber recipe and its recipe book unlock. Catalyst detection, specimens, loot, and vanilla spreading are unchanged.
- Corrected the official Gradle 9.6.0 distribution checksum for Minecraft 26.3. The license is bundled in the gameplay JAR.

Copyright (c) 2026 Insuryx. All Rights Reserved.
