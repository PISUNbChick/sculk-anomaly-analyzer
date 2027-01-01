# Verification for 2.2.0

| Minecraft | Java | Clean build | Resource and JAR verifier | Server GameTests | Isolated client |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | 17 | Passed | Passed | 16/16 | Passed (English) |
| 26.3 | 25 | Passed | Passed | 16/16 | Passed (Russian) |

The two offline builds use cached official Fabric and Minecraft dependencies. Both release verifiers check metadata, license, bytecode, runtime resources, all 14 recipes, English and Russian keys, models, UV density and exclusion of test code. Existing model, texture, recipe and registry assets are retained.

The additional notebookArchive server test covers old journal data, retention of handwritten entries, edit/delete validation, packet bounds and milestone persistence. Standalone progression checks covered 224 flag/chapter combinations per version. Two missing Minecraft API imports were corrected during compilation. Microscope discovery is persisted even when the notebook has no space for a new report.

Each actual development client used a temporary world and a test-only driver. It opened the field journal, added and edited a note, confirmed deletion, retained a new note, switched hands, scanned through the complete PC, checked the shared journal, recorded a microscope specimen, received a vibration, read the monitoring station, operated the suppressor and reached all five research milestones. The archive unlocked accordingly. Screenshots are actual Minecraft client captures, not mockups.

The gameplay JARs exclude the client driver and server tests. Launcher installation, long-duration performance, multiplayer and migration of a personal world were not tested. Back up your world before updating.
