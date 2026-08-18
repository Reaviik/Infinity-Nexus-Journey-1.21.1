package com.Infinity.Nexus.Farm.utils;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Tanque de fluido de tanque único usado pelo Farm Manager para a logística de
 * fluidos da cadeia de produção (ex.: lava do Lava Generator para a Copper
 * Golem Press). Espelha o {@code ModEnergyStorage} da Core lib, mas para fluidos.
 */
public class ModFluidStorage implements IFluidHandler {

    protected FluidStack fluid = FluidStack.EMPTY;
    protected final int capacity;
    protected Runnable onChange = () -> {};

    public ModFluidStorage(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange != null ? onChange : () -> {};
    }

    public FluidStack getFluid() {
        return fluid;
    }

    public void setFluid(FluidStack stack) {
        fluid = (stack == null || stack.isEmpty()) ? FluidStack.EMPTY : stack.copy();
        onChange.run();
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return fluid;
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack != null && !stack.isEmpty();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty() || !isFluidValid(0, resource)) {
            return 0;
        }
        if (!fluid.isEmpty() && !fluid.getFluid().isSame(resource.getFluid())) {
            return 0;
        }
        int space = capacity - fluid.getAmount();
        int toFill = Math.min(space, resource.getAmount());
        if (action.execute() && toFill > 0) {
            if (fluid.isEmpty()) {
                fluid = resource.copyWithAmount(toFill);
            } else {
                fluid.setAmount(fluid.getAmount() + toFill);
            }
            onChange.run();
        }
        return toFill;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty() || !resource.getFluid().isSame(fluid.getFluid())) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (fluid.isEmpty() || maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        int toDrain = Math.min(fluid.getAmount(), maxDrain);
        FluidStack drained = fluid.copyWithAmount(toDrain);
        if (action.execute() && toDrain > 0) {
            fluid.setAmount(fluid.getAmount() - toDrain);
            if (fluid.getAmount() <= 0) {
                fluid = FluidStack.EMPTY;
            }
            onChange.run();
        }
        return drained;
    }
}