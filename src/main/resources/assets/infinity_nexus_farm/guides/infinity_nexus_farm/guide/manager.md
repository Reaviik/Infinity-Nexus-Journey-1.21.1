---
navigation:
  title: Farm Manager
  position: 2
item_ids:
  - infinity_nexus_farm:farm_manager
---

# Farm Manager

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="farm_manager" scale="4" />
</Column>

The **Farm Manager** is the central block of the mod. Every farm machine must be placed within its scan area to be connected and processed.

## How it works

The manager ticks every few game ticks and:

- **Scans** for farms in a square radius around it (default **16 blocks**, configurable from 1 to 64).
- **Processes** each connected farm: it extracts the required energy and inputs from its own inventory and lets the farm run its selected recipe.
- **Stores energy** (default capacity **150,000 FE**, transfer **100,000 FE/t**).
- **Generates energy passively** (default **1,000 FE/t**) and accepts FE from cables.
- Stores the resources collected from farms in its **inventory**.

## The manager screen

### Tabs

The screen has two tabs at the top:

- **Techs** — the technology/era progression grid. Unlock and buy machines here.
- **Recipes** — recipes you can unlock for the recipes of connected machines.

### Eras

At the top of the screen, era buttons (`Start`, `Era II`, ...) switch the displayed era. Each era holds its own technologies and recipes.

### Farm list

The left panel lists every connected farm. Selecting one shows its details: tier, processes, stored items and fluids, production rate, energy per operation and position.

### Farm actions

With a farm selected you can:

- **Activate / Deactivate** — enable or disable processing.
- **Collect** — move the farm's virtual production into the manager inventory.
- **Tier + / Tier -** — upgrade or downgrade the farm's tier (upgrades require enough completed processes).

## Tier and upgrading

The **manager itself** also has a tier. You raise it by accumulating processes across all connected farms; the manager screen shows your progress and an **Upgrade Manager** button when ready. A higher manager tier unlocks technologies and recipes that require it.

## Energy and redstone

The manager runs on energy. Without it, farms pause. A redstone signal can be used to toggle the manager's processing (see the manager status panel).

## Breaking the manager

When you break the manager, its inventory and stored energy data are kept in the dropped item, so you can pick it up and place it elsewhere without losing your farms' data.