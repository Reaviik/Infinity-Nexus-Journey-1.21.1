---
navigation:
  title: Getting Started
  position: 1
---

# Getting Started

This page walks you through your first farm, from placing the manager to collecting resources.

## 1. Place the Farm Manager

Place the <ItemLink id="farm_manager" /> anywhere in the world. Right-click it to open the manager screen.

The manager is the hub of your farm network:

- It **scans a 16 block radius** (configurable) for placed farm machines.
- It **stores energy** (up to 150,000 FE by default) and feeds it to every connected farm.
- It can **generate energy passively** and also accept FE from cables and generators.
- It processes all connected farms every few ticks.

## 2. Unlock a technology

Open the manager and look at the **Techs** tab. Technologies are grouped into **eras** — the vertical progression rows at the top of the screen.

Find a machine you want, for example the **Copper Golem Press**, and click it:

- **Unlock** — pays the unlock cost from your inventory to make the technology available.
- **Buy** — pays the buy cost to obtain the machine item.

Some technologies have prerequisites (`requires`) or need a minimum **manager tier**.

## 3. Place the machine

Place the machine you bought inside the manager's scan area (16 blocks around it by default). The manager detects it automatically and lists it in the **Farm List**.

## 4. Power the manager

The manager needs energy to run farms. It can generate a small amount passively, but for steady production connect it to a FE source with cables. Each farm consumes energy per operation based on its selected recipe.

## 5. Let the farms produce

Farms run continuously while they have energy and the required inputs. Produced resources are stored **virtually** inside the farm (up to its item/fluid capacity) and shown in the manager GUI.

## 6. Collect

Use the **Collect** button in the manager GUI to move the farm's virtual production into the manager inventory. You can also break the farm (hold **Shift** and break, or confirm the prompt) to drop its stored resources into the world.

## Next steps

- Read about the [Farm Manager](manager.md) in detail.
- Learn how [Recipes](recipes.md) and tiers work.
- See the full [Machines](machines/index.md) list.