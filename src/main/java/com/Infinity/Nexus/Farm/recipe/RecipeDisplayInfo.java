package com.Infinity.Nexus.Farm.recipe;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Dados prontos para exibição de uma receita de farm (overlay/JEI).
 * <p>
 * Desacopla o cliente de qualquer tipo de receita específica: a farm
 * expõe uma lista destes registros via
 * {@code BaseFarmBlockEntity#getRecipeDisplayInfoList()}.
 *
 * @param id            id da receita (ex: {@code "infinity_nexus_farm:tier1"})
 * @param name          nome de exibição (hover name do primeiro output, quando houver)
 * @param outputs       itens de saída já resolvidos
 * @param inputs        itens de entrada já resolvidos
 * @param fluidOutputs  fluidos de saída
 * @param fluidInputs   fluidos de entrada
 * @param energy        energia por operação
 * @param tier          tier da receita
 */
public record RecipeDisplayInfo(
        String id,
        String name,
        List<ItemStack> outputs,
        List<ItemStack> inputs,
        List<FluidStack> fluidOutputs,
        List<FluidStack> fluidInputs,
        int energy,
        int tier
) {
    public RecipeDisplayInfo {
        outputs = List.copyOf(outputs);
        inputs = List.copyOf(inputs);
        fluidOutputs = List.copyOf(fluidOutputs);
        fluidInputs = List.copyOf(fluidInputs);
    }
}