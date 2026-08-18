package com.Infinity.Nexus.Farm.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.function.Function;

/**
 * Helpers para resolver {@link Ingredient} (itens/tags) em {@link ItemStack}
 * para exibição e para o inventário virtual das farms.
 */
public final class FarmRecipeUtils {

    private FarmRecipeUtils() {
    }

    /**
     * Codec de {@link Ingredient} que aceita tanto a forma curta (string) quanto
     * a forma completa (objeto {@code {"item": ...}}/{@code {"tag": ...}} ou array).
     * <pre>
     * "ingredient": "minecraft:coal"
     * "ingredient": "#minecraft:coals"
     * "ingredient": { "item": "minecraft:coal" }
     * "ingredient": [ "minecraft:coal", "minecraft:charcoal" ]
     * </pre>
     */
    public static final Codec<Ingredient> INGREDIENT_CODEC = Codec.either(Codec.STRING, Ingredient.CODEC)
            .xmap(
                    either -> either.map(FarmRecipeUtils::parseIngredient, ingredient -> ingredient),
                    ingredient -> Either.right(ingredient)
            );

    private static Ingredient parseIngredient(String value) {
        String s = value.trim();
        if (s.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(s.substring(1));
            return id != null ? Ingredient.of(TagKey.create(Registries.ITEM, id)) : Ingredient.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(s);
        Item item = id != null ? BuiltInRegistries.ITEM.get(id) : null;
        return item != null ? Ingredient.of(item) : Ingredient.EMPTY;
    }

    /**
     * Codec de {@link ItemStack} tolerante para JSONs, aceitando três formas:
     * <pre>
     * "minecraft:coal"                                  → stack de count 1
     * { "item": "minecraft:coal", "count": 4 }          → forma usada nos JSONs do mod
     * { "id": "minecraft:coal", "count": 4 }            → forma vanilla ({@link ItemStack#CODEC})
     * </pre>
     */
    private static final MapCodec<ItemStack> ITEM_OBJECT_CODEC = RecordCodecBuilder.mapCodec(inst ->
            inst.group(
                    BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("item").forGetter(ItemStack::getItemHolder),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("count", 1).forGetter(ItemStack::getCount)
            ).apply(inst, ItemStack::new)
    );

    public static final Codec<ItemStack> ITEM_STACK_CODEC = Codec.either(
            Codec.either(ItemStack.SIMPLE_ITEM_CODEC, ITEM_OBJECT_CODEC.codec()),
            ItemStack.CODEC
    ).xmap(
            either -> either.map(
                    inner -> inner.map(Function.identity(), Function.identity()),
                    Function.identity()
            ),
            stack -> Either.left(Either.right(stack))
    );

    /**
     * Codec de {@link FluidStack} tolerante para JSONs, aceitando duas formas:
     * <pre>
     * { "fluid": "minecraft:water", "amount": 50 }     → forma usada nos JSONs do mod
     * { "id": "minecraft:water", "amount": 50 }         → forma vanilla ({@link FluidStack#CODEC})
     * </pre>
     */
    private static final MapCodec<FluidStack> FLUID_OBJECT_CODEC = RecordCodecBuilder.mapCodec(inst ->
            inst.group(
                    BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("fluid").forGetter(FluidStack::getFluidHolder),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("amount", 1).forGetter(FluidStack::getAmount)
            ).apply(inst, FluidStack::new)
    );

    public static final Codec<FluidStack> FLUID_STACK_CODEC = Codec.either(
            FLUID_OBJECT_CODEC.codec(),
            FluidStack.CODEC
    ).xmap(
            either -> either.map(Function.identity(), Function.identity()),
            stack -> Either.right(stack)
    );

    /**
     * Resolve o primeiro item de um ingredient (para exibição).
     */
    public static ItemStack getItemFromIngredient(Ingredient ingredient, int count) {
        if (ingredient == null) {
            return ItemStack.EMPTY;
        }
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = items[0].copy();
        stack.setCount(Math.max(1, count));
        return stack;
    }

    public static ItemStack getItemFromIngredient(Ingredient ingredient) {
        return getItemFromIngredient(ingredient, 1);
    }
}