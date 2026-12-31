# Verification for 2.1.1

Both Fabric builds (Minecraft 1.20.1 and 26.3) passed a clean offline build, the release verifier, and 15 of 15 required server GameTests each. The new test checks blocked clearance, a single-block unit below stone, four orientations, upper collision, one block entity, toggling, paired removal, and one item per break. The release verifier checks UV scale, state geometry, item alignment, all 14 recipes, English and Russian keys, license, and isolation of test code.

In both isolated development clients a player used the suppressor item twice and toggled one unit from the top. The preview shows the two states side by side in Minecraft 1.20.1. The clients used temporary worlds. Launcher installation, migration of personal saves, and multiplayer were not tested.
