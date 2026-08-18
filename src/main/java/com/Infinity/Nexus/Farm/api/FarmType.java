package com.Infinity.Nexus.Farm.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Identifica um tipo de farm registrado na Infinity Nexus Farm.
 * <p>
 * Addons criam um {@link FarmType} e o registram através do
 * {@link RegisterFarmTypeEvent}. O Copper Golem Press nativo é a referência
 * de implementação.
 *
 * @param id               identificador único (ex: {@code "infinity_nexus_farm:copper_golem_press"})
 * @param displayNameKey   chave de tradução do nome da farm
 * @param block            bloco da farm (usado pelo JEI e pelo registry lookup)
 * @param blockEntityType  tipo de block entity da farm
 * @param recipeType       tipo de receita usada pela farm
 * @param recipeSerializer serializer das receitas da farm
 * @param definition       definição base (capacidades e thresholds de tier)
 */
public record FarmType(
        ResourceLocation id,
        String displayNameKey,
        Supplier<? extends Block> block,
        Supplier<? extends BlockEntityType<?>> blockEntityType,
        Supplier<? extends RecipeType<?>> recipeType,
        Supplier<? extends RecipeSerializer<?>> recipeSerializer,
        FarmDefinition definition
) {

    public FarmType {
        Objects.requireNonNull(id, "FarmType id cannot be null");
        Objects.requireNonNull(displayNameKey, "FarmType displayNameKey cannot be null");
        Objects.requireNonNull(definition, "FarmType definition cannot be null");
        if (block.get() == null) {
            throw new IllegalArgumentException("FarmType block cannot be null: " + id);
        }
        if (blockEntityType.get() == null) {
            throw new IllegalArgumentException("FarmType blockEntityType cannot be null: " + id);
        }
        if (recipeType.get() == null) {
            throw new IllegalArgumentException("FarmType recipeType cannot be null: " + id);
        }
        if (recipeSerializer.get() == null) {
            throw new IllegalArgumentException("FarmType recipeSerializer cannot be null: " + id);
        }
    }

    public String getId() {
        return id.toString();
    }

    /**
     * Nome de exibição traduzido da farm.
     */
    public Component getDisplayName() {
        return Component.translatable(displayNameKey);
    }
}