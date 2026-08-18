package com.Infinity.Nexus.Farm.component;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class FarmResult {
    private final List<ItemStack> producedItems;
    private final List<FluidStack> producedFluids;
    private final boolean success;
    private final String message;

    public FarmResult() {
        this.producedItems = new ArrayList<>();
        this.producedFluids = new ArrayList<>();
        this.success = false;
        this.message = "";
    }

    public FarmResult(List<ItemStack> items, List<FluidStack> fluids, boolean success, String message) {
        this.producedItems = items != null ? items : new ArrayList<>();
        this.producedFluids = fluids != null ? fluids : new ArrayList<>();
        this.success = success;
        this.message = message;
    }

    // Getters
    public List<ItemStack> getProducedItems() { return producedItems; }
    public List<FluidStack> getProducedFluids() { return producedFluids; }
    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
}