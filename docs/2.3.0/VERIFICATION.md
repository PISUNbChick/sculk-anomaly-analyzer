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
