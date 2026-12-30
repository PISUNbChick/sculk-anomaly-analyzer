# Sculk Anomaly Analyzer 2.0.1 - Verification

December 30, 2026

| Minecraft | Clean build | Resource and JAR validation | Server GameTests |
| --- | --- | --- | --- |
| 1.20.1 | Passed | Passed | 13/13 |
| 26.3 | Passed | Passed | 13/13 |

The new GameTest verifies the microscope, remote sensor, and vibration suppressor collision bounds in all four horizontal orientations. During testing of 26.3, the sensor inherited the seismograph's cached collision shape. The instrument type is now stored per instance before registration completes; the corrected build passed the complete suite.

The original model files are preserved. The textured model variants have matching active and idle geometry, valid assigned texture references, and a one-block footprint and height. Both branches use the same JSON model geometry and textures. A software preview was reviewed from two opposite angles. Recipe count (14), bilingual localization, packaged resources, bytecode, and license were verified. Graphical rendering in a live Minecraft client, audio, multiplayer, extended load, and old-world migration were not manually tested.

Use the commands in the source README to repeat the server tests. Back up existing worlds before upgrading.
