# Vibration suppressor 2.1.1

This AI-assisted revision uses Insuryx's original frame and the 2.1.0 materials. The two editable projects under `models/blockbench/2.1.1/` (or `blockbench/2.1.1/` in the source ZIP) each contain 39 named cubes with embedded textures. The footprint spans 10.66666 by 10.66666 model units. The full height is 32.

Split the assembly at Y = 16. Subtract 16 from upper coordinates for the top block and 8 from the full model for the inventory. Each wool section has its own UV rectangle. One model unit covers one texel of the original 16 by 16 materials. Keep the lit and unlit geometry identical.

The original block ID is the base. Only this block owns a network node. The upper block has no item or block entity. Older states default to `tall=false` and retain the single-block models.

## Earlier versions

# Blockbench models for 2.1.0

The 2.1.0 models and pixel art are AI-assisted revisions based on Insuryx's original Blockbench work and existing mod textures.

The editable projects are in `models/blockbench/2.1.0/` in the repository and `blockbench/2.1.0/` in each source ZIP. Each cube has a name. The projects embed their PNGs. New textures are in the `v210` folders under `src/main/resources/assets/sculk_analyzer/textures/block/` and `textures/item/`. Several models share materials from the monitoring station. Keep the older textures intact. The scanner must use the item atlas for every face on 26.3.

| Device | Cubes | Details |
| --- | ---: | --- |
| Research PC | 42 | Assemble the monitor (17), tower (3), keyboard (17), and mouse (5) at their original offsets. The monitor uses the eight-frame display strip. |
| Handheld scanner | 25 | Preserve the first-person translation on both hands and keep the original antenna. |
| Laboratory table | 36 | Three sections share a worktop. The middle section has a back panel and no front leg. A separate 17-cube project preserves the old single block. |
| Microscope | 19 | The metal stage, objective, and slide remain aligned. |
| Remote sensor | 38 | Idle and active variants share the four-legged frame and differ in their lights. |
| Vibration suppressor | 24 | Keep the status strips visible on both sides. |
| Journal | 1 | This editing plane carries the 16-pixel cover. Export the texture only. The game generates the flat item. |
| Monitoring station | 53 | The CRT map and lamps are decorative. Open the report to see readings. |
| Seismograph | 36 | The paper chart is static. The front display animates. |
| Containment chamber | 61 | The front and sides use transparent panes. The game renders the stored item separately. |

The full set contains 17 projects. The original modular PC faces east (+X). Its four block models retain their offsets, while inventory parts are centered individually. The laboratory table spans X = -16 to 32. Split it into three sections at X = 0 and X = 16. Keep all papers on the cabinet end. The original PC, scanner, and table projects are in `minecraft-1.20.1/`. The microscope, remote sensor, and suppressor are based on the author's projects in `models/blockbench/2.0.1/originals/`.

North is negative Z. Coordinates use 16 units per block. Preserve the parent model of `seismograph_active.json` and its `display_idle` override. Both animation strips have eight 16-pixel frames. Keep each PNG's animation metadata alongside the texture.

The chamber project spans Y = 0 to 32. Split at Y = 16 and subtract 16 from upper coordinates. For the inventory model, subtract 8 from the entire model. For the legacy one-block state, halve only Y. Keep the center clear for the specimen.

Update the matching oriented shapes in FieldNetwork, SeismographBlock, ContainmentChamber, and ChamberTop when changing the outer dimensions. Run the server tests and `verify_release.py` for both versions.

The original station is in `models/blockbench/2.0.0/`. The original `Seismograph-1.5.0.bbmodel` and `Containment_Chamber_Wide_Retextured.bbmodel` remain in `minecraft-1.20.1/`.
