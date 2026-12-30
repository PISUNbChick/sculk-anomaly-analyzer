# Replacing Models in Blockbench

The new equipment uses standard JSON block models and separate 16x16 PNG textures. No code changes are needed if the names and states are preserved. All paths below are relative to `src/main/resources/assets/sculk_analyzer/`. Both Minecraft versions use the same new models and textures.

| ID after sculk_analyzer | JSON in models/block | Model bounds (0-16 units) |
| --- | --- | --- |
| microscope | microscope.json | (2,0,2) to (14,15,14) |
| remote_sensor | remote_sensor.json, remote_sensor_active.json | (3,0,3) to (13,15,13) |
| monitoring_station | monitoring_station.json | (0,0,0) to (16,14,16) |
| vibration_suppressor | vibration_suppressor.json, vibration_suppressor_active.json | (2,0,2) to (14,13,14) |

1. Open a block JSON in Blockbench as a Java Block/Item model. The front faces north, along the negative Z axis. Save a separate editable .bbmodel project.
2. Export the Java Block/Item JSON to the corresponding model path. Keep the main body within the listed coordinates so the model matches its selection bounds. Changes to collision shapes require Java changes.
3. Store PNG textures in `textures/block/<id>/`. An example texture reference without a file extension is `sculk_analyzer:block/microscope/lens`. Preserve the model's particle texture reference.
4. The active variant is used when lit=true: a brief signal for the sensor, or powered-on mode for the suppressor. Facing variants in `blockstates/<id>.json` control orientation. The monitoring station uses one model regardless of its lit state.
5. The inventory uses `models/item/<id>.json` to reference the block model. For 26.3, also preserve `items/<id>.json`. Microscope cross-section diagrams are defined in ChamberScreen and are independent of the instrument's geometry.
6. Replace the models in both versions, build each, and check all four orientations, the held-item appearance, and lighting in the game client. When publishing corrected models, update the build version in build.gradle and fabric.mod.json while preserving the IDs.

The four new models are replaceable placeholders. Keep the block IDs, north-facing orientation, blockstate variants, and body bounds above. The existing user-supplied Blockbench projects for older equipment remain in each source export.
