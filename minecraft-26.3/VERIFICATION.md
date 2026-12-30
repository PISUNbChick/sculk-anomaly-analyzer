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
