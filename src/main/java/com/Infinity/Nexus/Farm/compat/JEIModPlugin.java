package com.Infinity.Nexus.Farm.compat;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.compat.jei.FarmRecipeCategory;
import com.Infinity.Nexus.Farm.recipe.IFarmRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.List;

/**
 * Plugin JEI genérico: gera uma categoria + catalisador por {@link FarmType}.
 * Farms de addons registradas via {@link com.Infinity.Nexus.Farm.api.RegisterFarmTypeEvent}
 * aparecem no JEI automaticamente.
 */
@JeiPlugin
public class JEIModPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (FarmType farmType : FarmTypeRegistry.getAll()) {
            registration.addRecipeCategories(
                    new FarmRecipeCategory(registration.getJeiHelpers().getGuiHelper(), farmType)
            );
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;

        var recipeManager = level.getRecipeManager();

        for (FarmType farmType : FarmTypeRegistry.getAll()) {
            List<IFarmRecipe> recipes = getFarmRecipes(recipeManager, farmType.recipeType().get());

            if (!recipes.isEmpty()) {
                registration.addRecipes(FarmRecipeCategory.jeiRecipeType(farmType), recipes);

                recipes.stream()
                        .sorted((a, b) -> Integer.compare(a.tier(), b.tier()))
                        .forEach(recipe -> registration.addItemStackInfo(
                                getTierIcon(recipe.tier()),
                                Component.translatable("jei.infinity_nexus_farm.tier_info", recipe.tier())
                        ));
            }

            registration.addItemStackInfo(
                    new ItemStack(farmType.block().get()),
                    getMachineInfo(farmType).toArray(new Component[0])
            );
        }
    }

    /**
     * Informação do JEI de uma máquina: descrição geral breve + capacidades de
     * armazenamento (itens, fluido e energia) quando aplicável.
     */
    private static List<Component> getMachineInfo(FarmType farmType) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + InfinityNexusFarm.MOD_ID + "." + farmType.id().getPath() + ".description"));

        FarmDefinition definition = FarmDefinitionReloadListener.getOrDefault(farmType.id(), farmType.definition());
        if (definition.itemCapacity() > 0) {
            lines.add(Component.translatable("jei.infinity_nexus_farm.item_storage", definition.itemCapacity()));
        }
        if (definition.fluidCapacity() > 0) {
            lines.add(Component.translatable("jei.infinity_nexus_farm.fluid_storage", definition.fluidCapacity()));
        }
        if (definition.energyCapacity() > 0) {
            lines.add(Component.translatable("jei.infinity_nexus_farm.energy_storage", definition.energyCapacity()));
        }
        return lines;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (FarmType farmType : FarmTypeRegistry.getAll()) {
            registration.addRecipeCatalyst(
                    farmType.block().get().asItem().getDefaultInstance(),
                    FarmRecipeCategory.jeiRecipeType(farmType)
            );
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static List<IFarmRecipe> getFarmRecipes(RecipeManager manager, RecipeType<?> type) {
        List<RecipeHolder<?>> holders = (List<RecipeHolder<?>>) (List<?>) manager.getAllRecipesFor((RecipeType) type);
        return holders.stream()
                .map(holder -> holder.value())
                .filter(IFarmRecipe.class::isInstance)
                .map(IFarmRecipe.class::cast)
                .toList();
    }

    private ItemStack getTierIcon(int tier) {
        return TierIcon.get(tier);
    }
}