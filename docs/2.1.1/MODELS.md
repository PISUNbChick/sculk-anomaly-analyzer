# Vibration suppressor 2.1.1

This AI-assisted revision uses Insuryx's original frame and the 2.1.0 materials. The two editable projects under `models/blockbench/2.1.1/` (or `blockbench/2.1.1/` in the source ZIP) each contain 39 named cubes with embedded textures. The footprint spans 10.66666 by 10.66666 model units. The full height is 32.

Split the assembly at Y = 16. Subtract 16 from upper coordinates for the top block and 8 from the full model for the inventory. Each wool section has its own UV rectangle. One model unit covers one texel of the original 16 by 16 materials. Keep the lit and unlit geometry identical.

The original block ID is the base. Only this block owns a network node. The upper block has no item or block entity. Older states default to `tall=false` and retain the single-block models.
