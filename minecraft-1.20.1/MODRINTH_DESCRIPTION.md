# Sculk Anomaly Analyzer

**Minecraft 1.20.1 | Fabric | Requires Fabric API | Early Access**

---

## About

Study the Deep Dark with a four-part research workstation, a handheld detector and a journal. Scan a radius of 5 or 10 blocks, browse the radar by height, or store a specimen inside a two-block containment chamber.

## New in 2.3.0: Lost Archives

- Write, edit and erase your own field notes at any time. Right-click the journal in either hand; no research instrument is needed. Notes remain shared with the research PC.
- The archive starts empty. Discover 35 distinct physical documents from the lost Echo-07 expedition. Hold a document in your main hand and the journal in your off hand; use the document to file it. Duplicate records cannot overwrite the archive and are not consumed.
- Explore abandoned underground laboratories beside newly generated Ancient Cities. Each valid city has a deterministic 35% selection chance; a lab is placed only if a safe non-overlapping location exists. Laboratories contain research equipment, a sample display, and an archive chest with 5–7 distinct records drawn from seven groups. Explore more laboratories to complete the collection.
- Archives are stored separately from your 64-entry field notebook, so collecting documents cannot erase handwritten notes. The older automatic lore chapters have been removed; old instrument reports and personal notes are retained.
- Additional sculk growth begins on day 10 and increases by 6% per in-game day, compounded, up to 8x the base attempt rate. The stock old 4% configuration migrates with a backup; customized rates are retained.

Laboratories generate only when new Ancient City starts are generated. Existing worlds need exploration of newly generated terrain; existing cities are not retroactively changed. Back up your world before updating.

## New in 2.1.0

- The modular research PC keeps its original CRT and animated trace. The tower, keyboard, and mouse have clearer controls and a matching finish.
- The three-block laboratory table keeps its open center, paper stacks, books, and free workspace. The microscope, sensor, and suppressor now share the same cream, graphite, and copper details.
- The handheld scanner has a brighter teal screen and sits higher in first-person view. The journal keeps its original cover symbol and bookmark.
- The monitoring station now has a CRT map display, a two-row keyboard, tuning knobs, status lights, and rear connectors. Right-click it for the live sensor report.
- The seismograph keeps its two dials and animated trace. A paper chart and rollers now sit on top.
- The containment chamber has clear front and side windows, a braced frame, and a sample platform. The two-block chamber, legacy single block, and inventory icon share the same design.

The 2.1.0 models and pixel art are AI-assisted revisions based on Insuryx's original Blockbench work and existing mod textures.

## Research equipment and features

- **Microscope** — inspect six types of sculk, compare their pixel diagrams and save distinct findings in the existing journal.
- **Remote sensors** — record vibrations up to 10 blocks away and view a 24-reading graph.
- **Monitoring station** — open a field report for up to eight loaded sensors within 64 blocks.
- **Vibration suppressor** — toggle an eight-block zone that silences mod instruments and contains additional growth.
- **Surface growth** — sculk veins can grow in air above stone, deepslate, tuff and dripstone from Overworld day index 10. The default attempt rate increases 4% daily up to 8×. Server owners can adjust or disable it in `config/sculk_analyzer.properties`.

All 14 mod recipes have recipe book unlocks. The containment chamber now uses an amethyst shard. Sculk catalysts remain valid research specimens.

## Installation

Back up your world. Install Fabric Loader, Fabric API and the matching mod JAR on both client and server. Remove older copies first. This build targets Minecraft Java Edition 1.20.1.

Copyright © 2026 Insuryx. All Rights Reserved.