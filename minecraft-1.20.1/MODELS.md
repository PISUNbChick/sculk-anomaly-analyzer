# Blockbench Models - 2.0.1

The editable originals and game-sized, textured files are available under models/blockbench/2.0.1 in the repository. The microscope uses 12 cubes, the remote sensor uses 32 unique cubes (one exact duplicate was omitted), and the vibration suppressor uses 19 cubes. The monitoring station remains unchanged.

All three models fit within one game block. The front is north (-Z), and the active and inactive variants have matching geometry. Preserve IDs, blockstates, and item-model references. When changing the geometry, update MODEL_SHAPES in the corresponding Java class and run the collision GameTest.

Texture files are existing 16x16 PNGs under src/main/resources/assets/sculk_analyzer/textures/block/<id>/. Both versions use the same geometry and textures. The original author-supplied models are preserved separately and have not been resized.
