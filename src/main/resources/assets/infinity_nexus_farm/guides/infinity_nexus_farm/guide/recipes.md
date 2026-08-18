---
navigation:
  title: Recipes
  position: 4
---

# Recipes

Farms work by running **recipes**. A recipe defines what a machine produces, what it consumes, how much energy it needs and from which tier it is available.

## Recipe anatomy

Every recipe has:

- **Tier** — the minimum farm tier required to run it.
- **Energy** — FE consumed per operation.
- **Count** — an output multiplier (supports decimals, e.g. `1.2` = 120%).
- **Outputs** — items (and fluids) produced, each with a count and a **chance**.
- **Inputs** — items (and fluids) consumed from the manager inventory, each with a count and a chance.

A recipe may have multiple outputs with different chances, so a single operation can yield several results.

## Tiers

Each machine has a **tier** starting at 1. The recipe's tier tells you how advanced the machine must be before it can run that recipe. The tier is **not** increased automatically — you raise it through the manager screen (**Tier +**), which requires enough completed processes.

## Selecting a recipe

Machines can have multiple recipes. While looking at the farm (or its HUD overlay), use **Shift + Mouse Wheel** to cycle through the available recipes. The overlay shows the currently selected recipe, its energy cost and what it produces.

## Unlockable recipes

Some recipes are locked behind the manager's progression. In the **Recipes** tab you can spend resources to **unlock** a recipe, much like technologies. Until unlocked, connected farms will not run that recipe — the unlocked state is saved per player, so it follows you between sessions.