# Cataclysm Realism — Minecraft 26.4 Fabric Mod

Hyper-realistic natural disaster and multi-domain physics simulation for **Minecraft: Java Edition 26.4** (Fabric, unobfuscated Mojang names, Java 25, Gradle 9.8.0, Fabric Loom 1.19).

## Key Features

### Multi-Domain Real-World Physics Engines
- **Analytical Burgers-Rott & Rankine Tornado Vortex (`VortexPhysicsModel`)**: Smooth tangential velocity profile, boundary-layer radial inflow, vertical core updraft, cyclostrophic pressure drop, and orbiting suction sub-vortices on **EF3–EF5** violent tornadoes.
- **3D Atmospheric Wind & Pressure Field (`WindFieldEngine`)**: Prevailing synoptic winds, logarithmic wind shear, convective thermal updrafts, and live barometric pressure/temperature/humidity sampling.
- **Budgeted BFS Structural Collapse (`StructuralIntegrityEngine`)**: Cantilever span checks hooked directly into block breaking (`ServerLevelBlockBreakMixin`) and disaster damage. Unsupported overhangs, bridges, and roofs detach into spinning `DebrisBlockEntity` blocks without stalling server TPS.
- **Volumetric Flood & Tsunami Engine (`VolumetricWaterEngine`)**: Coastal drawdown/shoaling surges, floodwater propagation, water-lava obsidian cooling, and entity buoyancy/hydrodynamic drag.
- **Thermal Fire & Ember Spotting (`ThermalFireEngine`)**: Wind-directed flame spread, convective fire-whirl updrafts, downwind ember spotting across rivers, and rain extinguishing.
- **Fibonacci-Sphere Shockwave Explosions (`ExplosionShockwaveEngine`)**: Raycast blast attenuation, overpressure glass/ice shattering out to 2.2x crater radius, ballistic ejecta curtains, and radial knockback.
- **Granular Angle-of-Repose (`GranularPhysicsEngine`)**: Realistic sliding for sand, gravel, snow, ash, and mudslides.

### 9 Multi-Stage Disasters
Every disaster runs through the unified state machine: `CALM → PRECURSOR → ACTIVE_PEAK → AFTERMATH → CALM`.

| ID | Disaster | Highlights |
|---|---|---|
| `tornado` | Tornado / Waterspout | EF0–EF5 scale, green-slate wall cloud, ground scouring, waterspout mode over water |
| `earthquake` | Tectonic Earthquake | P-wave/S-wave tremor, fault fissures, structural collapse waves, offshore tsunami chaining |
| `volcano` | Volcanic Eruption | Plinian ash column, ballistic incandescent lava bombs, summit magma pool, ash fallout |
| `tsunami` | Megatsunami | Coastal drawdown precursor, breaking foam wall, persistent flooding, wave push |
| `supercell` | Supercell Thunderstorm | Dark anvil storm, forked lightning, **speed-of-sound delayed thunder**, flash flooding |
| `wildfire` | Firestorm Wildfire | Convective updraft plumes, wind-driven spread, long-range ember spotting |
| `blizzard` | Polar Blizzard & Hail | Arctic plunge (-18 to -34°C), whiteout drift, snow accumulation, water freezing |
| `meteor` | Supersonic Meteor Impact | Blazing atmospheric entry trail, blinding impact flash, tiered crater & ejecta |
| `sinkhole` | Karst Sinkhole & Mudslide | Subsidence precursors, concentric vertical shaft collapse, cascading overhangs |

## Commands
- `/cataclysm start <type> [intensity 1-5]` — Trigger any disaster immediately
- `/cataclysm random [intensity 1-5]` — Trigger a random disaster
- `/cataclysm stop` — Stop all active disasters
- `/cataclysm status` — Live barometric pressure, temperature, wind, and active disaster phases
- `/cataclysm preset <LOW|MEDIUM|HIGH|ULTRA>` — Adjust physics tick budgets
- `/cataclysm autocycle <true|false>` — Toggle autonomous survival disasters

## Building the Mod JAR
Requires **Java 25** and **Gradle 9.8.0** (with internet access to pull Fabric/Minecraft dependencies):
```bash
gradle build
```
The compiled JAR will appear in `build/libs/cataclysm-realism-1.0.0.jar`. Drop it alongside **Fabric API `>=0.169.3+26.4`** into your Minecraft `mods/` folder.

## Configuration
Auto-generated on first launch at `config/cataclysm-realism.json`.
