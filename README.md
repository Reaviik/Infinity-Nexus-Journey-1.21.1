# Infinity Nexus Farm

A NeoForge 1.21.1 mod about **automated farms** managed by a central machine,
with an era-based technology progression and full datapack-driven configuration.

## Features

- **Farm Manager** - a machine that manages every farm in a 33x1x33 area,
  provides energy, stores production in a 50 slot inventory and lets you
  activate/deactivate, collect, upgrade and downgrade each farm.
- **Ore Mine** - the reference farm. Consumes energy and chance-based inputs to
  produce resources according to its tier.
- **Era/Technology progression** - the manager GUI unlocks and sells machines
  through eras (Start ... Era VIII) using inventory items and farm-produced
  resources.
- **HUD overlay** - hover a farm to see its current recipe, production and
  requirements.
- **JEI integration** - automatic categories for every farm type.
- **Datapack-driven** - farm definitions, recipes and technologies can be added,
  changed or overridden with data packs.
- **Public addon API** - other mods can register new farm types via
  `RegisterFarmTypeEvent`.

## Getting Started

1. Place a **Farm Manager** and let it process to reach the required tier.
2. Open its GUI and use the **Start** era to unlock and buy the **Ore Mine**.
3. Place the Ore Mine inside the manager area and let it produce.
4. Collect the production into the manager inventory and use it to unlock new
   technologies.

The in-game GuideME book (craftable from the guide recipe) explains everything.

## Customization

See [ADDON_GUIDE.md](ADDON_GUIDE.md) for the full guide covering:

- `data/<namespace>/farm_type/<id>.json` - farm definitions
- `data/<namespace>/recipe/...` - farm recipes
- `data/<namespace>/era/<id>.json` - manager eras
- `data/<namespace>/technology/<id>.json` - technologies
- The Java API for adding new farm types

## Configuration

TOML configs are generated in `config/infinity_nexus_farm/`:

- `ManagerConfig.toml` - manager behavior (scan radius, energy, tier thresholds).
- `ManagerTuningConfig.toml` - tuning values (scan interval, process interval,
  passive energy generation).

Farms themselves are configured by datapacks, not config files.

## Building

Requirements: JDK 21, NeoForge 21.1.235, Minecraft 1.21.1.

```sh
gradlew build
```

## Dependencies

- NeoForge 21.1.235
- GuideME (for the in-game guide)
- JEI (optional, for recipe display)
- Infinity Nexus Core (shared library)