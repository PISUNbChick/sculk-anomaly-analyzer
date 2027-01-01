# Verification for 2.3.0

| Minecraft | Java | Clean build | Resource and JAR verifier | Server GameTests | Isolated client |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | 17 | Passed | Passed | 17/17 | Passed (English) |
| 26.3 | 25 | Passed | Passed | 17/17 | Passed (Russian) |

The two offline builds use cached official Fabric and Minecraft dependencies. Both release verifiers check metadata, license, bytecode, runtime resources, all 14 recipes, English and Russian keys, existing models, UV density, 35 physical archive items, seven disjoint loot pools, compressed laboratory template and exclusion of test code.

Server GameTests verify the empty archive, notes without equipment, note preservation at capacity, all 35 records collected and persisted through stack copies, duplicate/invalid records rejected, instrument readings not unlocking lore, unchanged legacy equipment, the 6% compound growth rate, old stock configuration migration with backup, custom rates retained, and real chest loot containing 5–7 distinct documents.

The laboratory selection was sampled across 10,000 seed values. A native Ancient City structure-generation invocation produced both selected and unselected city starts; the added template piece did not intersect any existing city piece. This test permits all biomes to isolate the generation logic. Normal generation attaches only to the actual Ancient City structure after its vanilla validity check, with no scheduled world scan. A selected city without a safe non-overlapping placement is skipped.

The first 26.3 client exposed a changed NBT block-state palette format. The modern template was corrected to use the current id/properties keys; the repeated GameTest verifies that the chest, floor, and sculk palette states decode correctly. Both actual development clients created temporary worlds, opened the journal, added/edited/erased notes through server-validated messages, checked shared PC notes and the instrument reports, verified those actions did not unlock archive documents, placed the same laboratory template, opened the actual archive chest, collected a physical record and found exactly that record in the journal. Screenshots are actual Minecraft client captures from a staged test world.

The gameplay JARs exclude the client driver and server tests. Launcher installation, long-duration performance, multiplayer, every possible natural-world seed and migration of a personal save were not tested. No personal worlds were changed. Back up worlds before updating.

## Historical 2.2.0 verification

# Verification for 2.2.0

| Minecraft | Java | Clean build | Resource and JAR verifier | Server GameTests | Isolated client |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | 17 | Passed | Passed | 16/16 | Passed (English) |
| 26.3 | 25 | Passed | Passed | 16/16 | Passed (Russian) |

The two offline builds use cached official Fabric and Minecraft dependencies. Both release verifiers check metadata, license, bytecode, runtime resources, all 14 recipes, English and Russian keys, models, UV density and exclusion of test code. Existing model, texture, recipe and registry assets are retained.

The additional notebookArchive server test covers old journal data, retention of handwritten entries, edit/delete validation, packet bounds and milestone persistence. Standalone progression checks covered 224 flag/chapter combinations per version. Two missing Minecraft API imports were corrected during compilation. Microscope discovery is persisted even when the notebook has no space for a new report.

Each actual development client used a temporary world and a test-only driver. It opened the field journal, added and edited a note, confirmed deletion, retained a new note, switched hands, scanned through the complete PC, checked the shared journal, recorded a microscope specimen, received a vibration, read the monitoring station, operated the suppressor and reached all five research milestones. The archive unlocked accordingly. Screenshots are actual Minecraft client captures, not mockups.

The gameplay JARs exclude the client driver and server tests. Launcher installation, long-duration performance, multiplayer and migration of a personal world were not tested. Back up your world before updating.

## Historical 2.1.1 verification (not 2.2.0)

# Verification for 2.1.1

Both Fabric builds (Minecraft 1.20.1 and 26.3) passed a clean offline build, the release verifier, and 15 of 15 required server GameTests each. The new test checks blocked clearance, a single-block unit below stone, four orientations, upper collision, one block entity, toggling, paired removal, and one item per break. The release verifier checks UV scale, state geometry, item alignment, all 14 recipes, English and Russian keys, license, and isolation of test code.

In both isolated development clients a player used the suppressor item twice and toggled one unit from the top. The preview shows the two states side by side in Minecraft 1.20.1. The clients used temporary worlds. Launcher installation, migration of personal saves, and multiplayer were not tested.

## Earlier versions

# Verification for 2.1.0

| Fabric client and server | Java | Gradle | Clean build | Required GameTests | Client language |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | 17 | 8.8 | Pass | 14/14 | English |
| 26.3 | 25 | 9.6.0 | Pass | 14/14 | Russian |

## Automated checks

Both offline builds passed `verify_release.py`. Checks include the license, class version, gameplay entry points, resource packaging, 14 recipes with unlocks, translation keys and placeholders, animation strips, and chamber geometry. The modular parts match the assembled PC. The script checks for a clear center under the table and rejects item models that mix block and item atlases. Model files and the new runtime textures match across the two versions. The editable projects were checked for unique cube IDs and embedded texture data.

Server tests cover equipment and specimen handling, placement bounds for four directions, the legacy chamber upgrade, vibration processing, and growth rules. Additional growth starts at tick 240,000, increases by 4% daily under default settings, and caps at eight times the initial rate. A burst of 8,192 distinct positions left 512 queued sources. Out-of-height and unloaded positions were rejected. This is a bounded queue check. Sustained server performance was outside the test.

## Live client checks

Gradle launched each development client separately with a temporary local world and a test-only driver. Each client opened the station report, seismograph graph, and chamber inventory through block interactions. A catalyst was visible through the glass. Step events produced a sensor report and changed the animated trace. Both clients also opened the research PC and microscope and rendered the three-section table with equipment. The English client performed a scan and displayed its radar. Inventory checks included the loose computer parts and journal. The 26.3 client exposed a mixed-atlas error on the scanner during development. Its trim now uses the item atlas. The client sound listener registered the handheld scanner's harp events. No test driver is packaged in the gameplay JAR.

The gallery contains unmodified 1920 × 1080 captures from a staged laboratory and sculk cavern in the 1.20.1 client. The scenery was built in a temporary world using in-game blocks. It is not a structure generated by the mod. The screenshots use the standard renderer without shaders or extra visual mods.

The texture atlas settles at mip level 2 because the existing laboratory table edge is four pixels high. The chamber base also uses an existing eight-pixel-high texture. No missing equipment textures were observed.

These tests used the development classpath. Installation of the packaged JAR through a launcher, physical audio output, manual Blockbench editing, multiplayer, extended load, and migration of a personal save were not tested.

For build and GameTest commands, see the README in each source directory. Back up existing worlds before upgrading.

## Previous release

# Sculk Anomaly Analyzer 2.0.1 - Verification

December 30, 2026

| Minecraft | Clean build | Resource and JAR validation | Server GameTests |
| --- | --- | --- | --- |
| 1.20.1 | Passed | Passed | 13/13 |
| 26.3 | Passed | Passed | 13/13 |

The new GameTest verifies the microscope, remote sensor, and vibration suppressor collision bounds in all four horizontal orientations. During testing of 26.3, the sensor inherited the seismograph's cached collision shape. The instrument type is now stored per instance before registration completes; the corrected build passed the complete suite.

The original model files are preserved. The textured model variants have matching active and idle geometry, valid assigned texture references, and a one-block footprint and height. Both branches use the same JSON model geometry and textures. A software preview was reviewed from two opposite angles. Recipe count (14), bilingual localization, packaged resources, bytecode, and license were verified. Graphical rendering in a live Minecraft client, audio, multiplayer, extended load, and old-world migration were not manually tested.

Use the commands in the source README to repeat the server tests. Back up existing worlds before upgrading.

## Previous release verification

# Sculk Anomaly Analyzer 2.0.0 - Verification

December 30, 2026 | Fabric | Separate test worlds

| Minecraft | JDK | Gradle / Loom | Server GameTests | Clean build | JAR validation |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | OpenJDK 17.0.2 | 8.8 / 1.7.4 | 12 of 12 | Passed | Passed |
| 26.3 | OpenJDK 25.0.2 | 9.6.0 / 1.17.21 | 12 of 12 | Passed | Passed |

## What was tested

- Existing scanner, radar, notes, four-component workstation, containment chamber, laboratory table, and seismograph scenarios were retained. Test suites differ between Minecraft versions; see src/gametest or src/porttest.
- The microscope accepts a single specimen of each of the six types and rejects stone. Specimen retrieval, serialization, duplicate prevention, protection of automatic entries, and editing of personal notes were checked.
- The remote sensor receives an actual step event after suppression is removed, appears in the station report, and disappears after removal. No reading is recorded while suppression is active.
- Overworld time was set to ticks 239999 and 240000. A queue with a known source was tested. On day 9, no vein appears after 200 calls to the growth handler. On day 10, exactly one vein appears on the 100th call. Time is restored in a finally block. The day 12 multiplier of 1.0816 and the cap of 8 for distant dates were verified.
- Growth disabling, configuration file creation and reading, rate and budget limits, suppressor blocking, and preservation of deepslate, a chest, and a wooden structure were verified. A distant chunk remained unloaded.
- Actual crafting grids were tested for the containment chamber with an amethyst shard, microscope, remote sensor, monitoring station, and suppressor. None of the 14 recipes or their 14 corresponding recipe unlocks uses minecraft:sculk_catalyst.
- The verify_release.py script checks JAR resources against the source, metadata, bytecode version, LICENSE, absence of test classes, matching English/Russian localization keys, models, and integrity of the new equipment PNGs. The release documentation includes log excerpts and SHA-256 file checksums.

## Conditions and limitations

Commands for repeating verification are listed in the README. GameTests ran from source using Loom. The final gameplay JARs were built separately with clean build and checked as archives. Loading these JARs in a normal game client or on a separate production server was not tested.

Official JDK and Gradle archives were verified against SHA-256 checksums. The cloud environment did not permit opening Unix sockets. Both local Loom copies were used with a Unix socket support check returning false; the rest of the build used the project's dependencies. The source retains the official Gradle/Fabric plugins. Local compatibility adjustments and caches are excluded from the release.

Minecraft's external authentication service was unavailable in the test worlds. The 26.3 log also contains a one-time server lag warning during testing. All required tests passed. Long-session performance, the real game client, sound, multiplayer sessions, and old-world upgrades still require separate testing.

## Manual checks before publication

1. Create a new world with the matching Fabric API and gameplay JAR. Switch between Russian and English, and check the Creative tab, tooltips, recipes, and all four model orientations.
2. Insert a specimen into the microscope, open the held journal and PC journal, and check the diagram, transferred text, and specimen retrieval after restarting the world.
3. Walk past several sensors, open the station report, toggle the suppressor, and compare the counters. Verify the graph, detector sounds, and silence when there is no target.
4. On a copy of an old world, check existing workstations, chambers, journal contents, and recipes. Back up the world before upgrading to 2.0.0.
