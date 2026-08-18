---
navigation:
  title: Copper Golem Press
  icon: infinity_nexus_farm:copper_golem_press
  parent: machines/index.md
  position: 1
item_ids:
  - infinity_nexus_farm:copper_golem_press
---

# Copper Golem Press

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="copper_golem_press" scale="4" />
</Column>

The **Copper Golem Press** mines ores and other resources, producing them at a rate based on its **tier** and the selected **recipe**. It is the reference machine of the mod and the perfect starting farm.

## How to get it

1. Open the <ItemLink id="farm_manager" /> and go to the **Techs** tab.
2. In the **Start** era, unlock the **Copper Golem Press** technology and buy it.
3. Place the machine inside the manager's scan area.

## How it works

- It requires **energy** from the manager to process (see the recipe's energy cost).
- It produces the outputs of the currently selected **recipe** into its virtual storage.
- Its recipes can also **consume inputs** from the manager inventory (for example, some recipes burn a torch or fuel).
- Its production is multiplied by the recipe's `count`, and each output has its own **chance**, so a single operation can yield several different results.

## Recipes

The machine ships with recipes for tiers 1 through 3 (higher tiers even produce fluids). Cycle between them with **Shift + Mouse Wheel** while looking at the machine — the HUD overlay shows what the selected recipe produces and how much energy it costs.

## Tier progression

Like every machine, its tier starts at 1 and is raised through the manager (**Tier +**), which requires enough completed processes. Higher tiers unlock the higher-tier recipes, so the machine keeps being useful as you advance.

## Collecting resources

Use the manager's **Collect** button to move its virtual production into the manager inventory, or break the block (hold **Shift** and confirm) to drop everything into the world. Be careful — a full farm needs to be emptied before it can be broken safely.