---
navigation:
  title: Water Condenser
  icon: infinity_nexus_farm:water_condenser
  parent: machines/index.md
  position: 7
item_ids:
  - infinity_nexus_farm:water_condenser
---

# Water Condenser

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="water_condenser" scale="4" />
</Column>

The **Water Condenser** captures water from the atmosphere and condenses it using energy from the manager. It is the backbone of the fluid chain in Era I: it feeds water to the **Fluid Warehouse** and to the machines of later eras (such as the Steam Generator).

## How to get it

1. Open the <ItemLink id="farm_manager" /> and go to the **Techs** tab.
2. In the **Era I** tree, unlock the **Water Condenser** technology and buy it.
3. Place the machine inside the manager's scan area.

## How it works

- It requires **energy** from the manager to process (see the recipe's energy cost).
- It does **not** consume water or any item: it only needs energy.
- Each successful operation stores the recipe's water output into its virtual **fluid** storage.
- It stops producing when its internal tank is full — transfer the water to a **Fluid Warehouse** (auto, manual or with the manager's transfer button) to keep it running.

## Recipes

The machine ships with recipes for tiers 1 through 3. Cycle between them with **Shift + Mouse Wheel** while looking at the machine — the HUD overlay shows what the selected recipe produces and how much energy it costs.

## Tier progression

Like every machine, its tier starts at 1 and is raised through the manager (**Tier +**), which requires enough completed processes. Higher tiers unlock the higher-tier recipes, so the machine keeps being useful as you advance.

## Collecting resources

The condensed water lives in the machine's virtual storage. Transfer it to a **Fluid Warehouse** or collect it with a bucket — right-click the machine with a bucket in hand to fill it.