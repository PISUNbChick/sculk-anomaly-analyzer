# Sculk Anomaly Analyzer 2.0.1

- Updated the microscope, remote sensor and vibration suppressor with new user-created models and assigned existing pixel textures.
- Active and idle variants now share the same geometry. Instrument selection and collision bounds follow their updated shapes.
- The taller source models were proportionally scaled in game to fit existing single-block placements; editable originals are preserved.
- The monitoring station, crafting, sculk growth, journal and instrument mechanics are unchanged.

## Previous version

# Sculk Anomaly Analyzer 2.0.0

## Changes

- Added four craftable research devices to the mod's Creative inventory tab, with tooltips, separate model assets, and updated English and Russian translations.
- The microscope accepts one specimen, displays a cross-section diagram, and explains the observation. Each of the six sculk types has a distinct finding. A held journal stores the observation without duplicates while it remains among the most recent 24 pages. The specimen can be retrieved.
- Remote sensors retain the last 24 vibration readings and a total event count. Monitoring stations display up to eight sensors in loaded chunks within 64 blocks.
- The vibration suppressor silences nearby mod instruments and blocks additional sculk growth within eight blocks. Right-click to toggle it.
- Configurable Overworld vein growth starts at day index 10. The attempt rate increases by 4% per in-game day, up to 8 times the base rate by default. Existing surfaces remain intact. Server configuration allows growth to be adjusted or disabled.
- Replaced the sculk catalyst with an amethyst shard in the containment chamber recipe and its recipe book unlock. Catalyst detection, specimens, loot, and vanilla spreading are unchanged.
- Corrected the official Gradle 9.6.0 distribution checksum for Minecraft 26.3. The license is bundled in the gameplay JAR.

Copyright (c) 2026 Insuryx. All Rights Reserved.
