package com.Infinity.Nexus.Farm.component;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Dados que a farm guarda sobre si e retorna para o manager.
 * <pre>
 * farmType;             Nome da Farm ex: Extrator de Elexir
 * productionRate;       Calculado com base no nivel
 * status;               on/off
 * energyPerOperation;   calculado com base no nivel
 * position;             blockpos
 * resource;             recurso produzido ex: Elexir
 * resourceCapacity;     quanto do recurso consegue armazenar
 * fluids;               se o recurso for fluido
 * fluidCapacity;        quanto do fluido consegue armazenar
 * totalProcesses;       quantidade de operações executadas
 * tier;                 upa conforme operações mas NÃO incrementa automático (apenas GUI do manager)
 * lastGen;              ultimo recurso gerado caso gere mais de 1 tipo
 * </pre>
 */
public class FarmInfo {
    private final String farmType;
    private final double productionRate;
    private final boolean status;
    private final int energyPerOperation;
    private final BlockPos position;
    private final List<ItemStack> resources;
    private final int resourceItemCapacity;
    private final List<FluidStack> fluids;
    private final int resourceFluidCapacity;
    private final int tier;
    private final int totalProcesses;
    private final ItemStack lastGen;


    public FarmInfo(
            String farmType,
            double productionRate,
            boolean status,
            int energyPerOperation,
            BlockPos position,
            List<ItemStack> resources,
            int resourceItemCapacity,
            List<FluidStack> fluids,
            int resourceFluidCapacity,
            int tier,
            int totalProcesses,
            ItemStack lastGen) {

        this.farmType = farmType;
        this.productionRate = productionRate;
        this.status = status;
        this.energyPerOperation = energyPerOperation;
        this.position = position;
        this.resources = resources;
        this.resourceItemCapacity = resourceItemCapacity;
        this.fluids = fluids;
        this.resourceFluidCapacity = resourceFluidCapacity;
        this.tier = tier;
        this.totalProcesses = totalProcesses;
        this.lastGen = lastGen != null ? lastGen.copy() : ItemStack.EMPTY;
    }


    // Getters
    public String getFarmType() { return farmType; }
    public double getProductionRate() { return productionRate; }
    public boolean getStatus() { return status; }
    public int getEnergyPerOperation() { return energyPerOperation; }
    public BlockPos getPosition() { return position; }
    public List<ItemStack> getItemsResources() { return resources; }
    public List<ItemStack> getItems() { return resources; }
    public int getItemsResourcesCapacity() { return resourceItemCapacity; }
    public List<FluidStack> getFluidsResources() { return fluids; }
    public List<FluidStack> getFluids() { return fluids; }
    public int getItemsFluidCapacity() { return resourceFluidCapacity; }
    public int getTier() { return tier; }
    public int getTotalProcesses() { return totalProcesses; }
    public ItemStack getLastGen() {return lastGen;}
}