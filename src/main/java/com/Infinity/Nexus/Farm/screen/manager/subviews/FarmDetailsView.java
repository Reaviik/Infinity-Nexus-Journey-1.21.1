package com.Infinity.Nexus.Farm.screen.manager.subviews;

import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.EnergyGeneratorBlockEntity;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.TurretInfo;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.manager.utils.NumberFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class FarmDetailsView {

    private static final int DETAIL_X = 349;
    private static final int DETAIL_Y = 152;

    private final ManagerScreen screen;

    public FarmDetailsView(ManagerScreen screen) {
        this.screen = screen;
    }

    public void render(GuiGraphics guiGraphics) {
        if (screen.getSelectedFarm() == null && screen.getSelectedTurret() == null) {
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.select_farm"), DETAIL_X, DETAIL_Y, 0xAAAAAA);
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.to_see_details"), DETAIL_X, DETAIL_Y + 12, 0xAAAAAA);
            return;
        }

        // Defesa (turret): detalhes próprios.
        if (screen.getSelectedTurret() != null) {
            renderTurretDetails(guiGraphics, screen.getSelectedTurret());
            return;
        }

        FarmInfo selectedFarm = screen.getSelectedFarm();
        String type = selectedFarm.getFarmType();
        if (type.length() > 18) type = type.substring(0, 16) + "...";
        guiGraphics.drawString(screen.getFont(), "§6" + type, DETAIL_X, DETAIL_Y, 0xFFFFFF);

        String status = selectedFarm.getStatus()
                ? Component.translatable("gui.farm.active").getString()
                : Component.translatable("gui.farm.inactive").getString();
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.status_label", status), DETAIL_X, DETAIL_Y + 14, 0xAAAAAA);

        String pos = selectedFarm.getPosition().getX() + ", " + selectedFarm.getPosition().getY() + ", " + selectedFarm.getPosition().getZ();
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.pos", pos), DETAIL_X, DETAIL_Y + 26, 0xAAAAAA);

        int energyPerOp = selectedFarm.getEnergyPerOperation();
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.energy_per_op", energyPerOp), DETAIL_X, DETAIL_Y + 38, 0xAAAAAA);

        int itemCount = 0;
        int fluidCount = 0;

        if (screen.getSelectedBlockEntity() instanceof BaseFarmBlockEntity baseFarm) {
            itemCount = baseFarm.getItemCount();
            fluidCount = baseFarm.getFluidList() != null ? baseFarm.getFluidList().size() : 0;
        } else {
            if (selectedFarm.getItems() != null) {
                itemCount = selectedFarm.getItems().stream().filter(s -> s != null && !s.isEmpty()).mapToInt(ItemStack::getCount).sum();
            }
            if (selectedFarm.getFluids() != null) {
                fluidCount = selectedFarm.getFluids().size();
            }
        }

        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.items", itemCount), DETAIL_X, DETAIL_Y + 50, 0xAAAAAA);
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.fluids", fluidCount), DETAIL_X, DETAIL_Y + 62, 0xAAAAAA);

        // Gerador de energia / Armazém de energia: mostra a energia armazenada no lugar da taxa de produção.
        if (screen.getSelectedBlockEntity() instanceof EnergyGeneratorBlockEntity generator) {
            long stored = generator.getVirtualEnergy();
            guiGraphics.drawString(screen.getFont(),
                    Component.translatable("gui.farm.energy_stored",
                            NumberFormatting.compact((int) Math.min(stored, Integer.MAX_VALUE))),
                    DETAIL_X, DETAIL_Y + 74, 0xAAAAAA);
        } else if (screen.getSelectedBlockEntity() instanceof com.Infinity.Nexus.Farm.block.entity.EnergyWarehouseBlockEntity energyWarehouse) {
            long stored = energyWarehouse.getStoredEnergy();
            int capacity = energyWarehouse.getEffectiveEnergyCapacity();
            guiGraphics.drawString(screen.getFont(),
                    Component.translatable("gui.farm.energy_stored_capacity",
                            NumberFormatting.compact((int) Math.min(stored, Integer.MAX_VALUE)),
                            NumberFormatting.compact(capacity)),
                    DETAIL_X, DETAIL_Y + 74, 0xAAAAAA);
        } else {
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.prod_rate", selectedFarm.getProductionRate()), DETAIL_X, DETAIL_Y + 74, 0xAAAAAA);
        }

        // Exibir Tier da Farm
        int farmTier = selectedFarm.getTier();
        String tierColor = switch (farmTier) {
            case 1 -> "§7";
            case 2 -> "§a";
            case 3 -> "§b";
            case 4 -> "§d";
            case 5 -> "§6";
            case 6 -> "§c";
            default -> "§f";
        };
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.tier", tierColor + farmTier), DETAIL_X, DETAIL_Y + 86, 0xAAAAAA);

        // Exibir total de processos
        int totalProc = selectedFarm.getTotalProcesses();
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.processes", NumberFormatting.compact(totalProc)), DETAIL_X, DETAIL_Y + 98, 0xAAAAAA);
    }

    private void renderTurretDetails(GuiGraphics guiGraphics, TurretInfo turret) {
        String type = turret.getName();
        if (type == null || type.isEmpty()) type = turret.getTurretId();
        if (type.length() > 18) type = type.substring(0, 16) + "...";
        guiGraphics.drawString(screen.getFont(), "§6" + type, DETAIL_X, DETAIL_Y, 0xFFFFFF);

        String status = turret.isBound()
                ? Component.translatable("gui.farm.active").getString()
                : Component.translatable("gui.farm.inactive").getString();
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.status_label", status), DETAIL_X, DETAIL_Y + 14, 0xAAAAAA);

        String pos = turret.getPosition().getX() + ", " + turret.getPosition().getY() + ", " + turret.getPosition().getZ();
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.pos", pos), DETAIL_X, DETAIL_Y + 26, 0xAAAAAA);

        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.turret.range", turret.getRange()), DETAIL_X, DETAIL_Y + 38, 0xAAAAAA);
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.turret.damage", turret.getDamage()), DETAIL_X, DETAIL_Y + 50, 0xAAAAAA);
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.turret.cooldown", turret.getCooldownTicks()), DETAIL_X, DETAIL_Y + 62, 0xAAAAAA);
    }
}