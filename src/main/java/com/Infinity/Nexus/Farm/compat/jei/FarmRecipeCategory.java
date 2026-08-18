package com.Infinity.Nexus.Farm.compat.jei;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.compat.TierIcon;
import com.Infinity.Nexus.Farm.recipe.FarmIngredient;
import com.Infinity.Nexus.Farm.recipe.FarmOutput;
import com.Infinity.Nexus.Farm.recipe.FluidInput;
import com.Infinity.Nexus.Farm.recipe.FluidOutput;
import com.Infinity.Nexus.Farm.recipe.IFarmRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Categoria JEI genérica: uma categoria por {@link FarmType} registrado no
 * {@link com.Infinity.Nexus.Farm.api.FarmTypeRegistry}. Consome apenas
 * {@link IFarmRecipe}, então farms de addons ganham JEI automaticamente.
 */
public class FarmRecipeCategory implements IRecipeCategory<IFarmRecipe> {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "textures/gui/jei/copper_golem_press_gui_jei.png");

    /**
     * Textura do fundo específica da farm (ex.: {@code textures/gui/jei/washer_gui_jei.png}),
     * ou a genérica se não existir uma para o id.
     */
    public static ResourceLocation getBackgroundTexture(FarmType farmType) {
        ResourceLocation specific = ResourceLocation.fromNamespaceAndPath(
                InfinityNexusFarm.MOD_ID, "textures/gui/jei/" + farmType.id().getPath() + "_gui_jei.png");
        if (Minecraft.getInstance().getResourceManager().getResource(specific).isPresent()) {
            return specific;
        }
        return TEXTURE;
    }

    public static final int WIDTH = 176;
    public static final int HEIGHT = 98;

    private static final int TIER_SLOT_X = 12;
    private static final int TIER_SLOT_Y = 61;
    private static final int MACHINE_SLOT_X = 30;
    private static final int MACHINE_SLOT_Y = 61;

    private static final int INPUT_START_X = 66;
    private static final int INPUT_START_Y = 7;
    private static final int INPUT_SLOT_SPACING = 18;
    private static final int INPUT_SLOTS_PER_PAGE = 3;

    private static final int OUTPUT_START_X = 95;
    private static final int OUTPUT_START_Y = 7;
    private static final int OUTPUT_SLOT_SPACING = 18;
    private static final int OUTPUTS_PER_ROW = 4;
    private static final int OUTPUT_ROWS = 3;
    private static final int OUTPUT_SLOTS_PER_PAGE = OUTPUTS_PER_ROW * OUTPUT_ROWS;

    private static final int FLUID_INPUT_X = 48;
    private static final int FLUID_INPUT_Y = 61;
    private static final int FLUID_OUTPUT_X = 95;
    private static final int FLUID_OUTPUT_Y = 61;
    private static final int FLUID_SLOT_SPACING = 18;

    private final RecipeType<IFarmRecipe> recipeType;
    private final FarmType farmType;
    private final IDrawable background;
    private final IDrawable icon;

    private final Map<IFarmRecipe, Integer> inputOffset = new HashMap<>();
    private final Map<IFarmRecipe, Integer> outputOffset = new HashMap<>();

    private long lastUpdateTime = 0;
    private static final long AUTO_SCROLL_INTERVAL = 1000;

    public FarmRecipeCategory(IGuiHelper helper, FarmType farmType) {
        this.farmType = farmType;
        this.recipeType = new RecipeType<>(farmType.id(), IFarmRecipe.class);
        this.background = helper.createDrawable(getBackgroundTexture(farmType), 0, 0, WIDTH, HEIGHT);
        this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(farmType.block().get()));
    }

    public static RecipeType<IFarmRecipe> jeiRecipeType(FarmType farmType) {
        return new RecipeType<>(farmType.id(), IFarmRecipe.class);
    }

    @Override
    public RecipeType<IFarmRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return farmType.getDisplayName();
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void draw(IFarmRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        Minecraft minecraft = Minecraft.getInstance();

        background.draw(guiGraphics);

        String tierInfo = " Tier " + recipe.tier();
        String energyInfo = " " + String.format("%.1f", recipe.energy());
        String countInfo = " " + String.format("%.1f", recipe.count()) + "x";

        guiGraphics.drawString(minecraft.font, energyInfo, 20, 86, 0xAAAAAA, false);
        guiGraphics.drawString(minecraft.font, tierInfo, 70, 86, 0xAAAAAA, false);
        guiGraphics.drawString(minecraft.font, countInfo, 116, 86, 0xAAAAAA, false);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, IFarmRecipe recipe, IFocusGroup focuses) {
        updateOffsetFromFocus(recipe, focuses);
        autoScroll(recipe);

        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, MACHINE_SLOT_X, MACHINE_SLOT_Y)
                .addItemStack(new ItemStack(farmType.block().get()));

        builder.addSlot(RecipeIngredientRole.CATALYST, TIER_SLOT_X, TIER_SLOT_Y)
                .addItemStack(getTierIcon(recipe.tier()));

        setupInputSlots(builder, recipe);
        setupOutputSlots(builder, recipe);
        setupFluidInputSlots(builder, recipe);
        setupFluidOutputSlots(builder, recipe);
    }

    // ============ ROLAGEM CONTÍNUA ============

    private void updateOffsetFromFocus(IFarmRecipe recipe, IFocusGroup focuses) {
        if (!focuses.isEmpty()) {
            for (var focus : focuses.getAllFocuses()) {
                ItemStack focusedStack = focus.getTypedValue().getItemStack().orElse(ItemStack.EMPTY);
                if (focusedStack.isEmpty()) continue;

                if (focus.getRole() == RecipeIngredientRole.INPUT) {
                    int index = findInputIndex(recipe.inputs(), focusedStack);
                    if (index >= 0) {
                        int newOffset = Math.max(0, Math.min(index, recipe.inputs().size() - INPUT_SLOTS_PER_PAGE));
                        inputOffset.put(recipe, newOffset);
                    }
                } else if (focus.getRole() == RecipeIngredientRole.OUTPUT) {
                    int index = findOutputIndex(recipe.outputs(), focusedStack);
                    if (index >= 0) {
                        int newOffset = Math.max(0, Math.min(index, recipe.outputs().size() - OUTPUT_SLOTS_PER_PAGE));
                        outputOffset.put(recipe, newOffset);
                    }
                }
            }
        }
    }

    private int findInputIndex(List<FarmIngredient> inputs, ItemStack target) {
        for (int i = 0; i < inputs.size(); i++) {
            for (ItemStack stack : inputs.get(i).ingredient().getItems()) {
                if (!stack.isEmpty() && ItemStack.isSameItem(stack, target)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private int findOutputIndex(List<FarmOutput> outputs, ItemStack target) {
        for (int i = 0; i < outputs.size(); i++) {
            for (ItemStack stack : outputs.get(i).ingredient().getItems()) {
                if (!stack.isEmpty() && ItemStack.isSameItem(stack, target)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void autoScroll(IFarmRecipe recipe) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastUpdateTime > AUTO_SCROLL_INTERVAL) {
            lastUpdateTime = currentTime;

            if (recipe.inputs().size() > INPUT_SLOTS_PER_PAGE) {
                int currentOffset = inputOffset.getOrDefault(recipe, 0);
                int maxOffset = recipe.inputs().size() - INPUT_SLOTS_PER_PAGE;
                inputOffset.put(recipe, (currentOffset + 1) % (maxOffset + 1));
            }

            if (recipe.outputs().size() > OUTPUT_SLOTS_PER_PAGE) {
                int currentOffset = outputOffset.getOrDefault(recipe, 0);
                int maxOffset = recipe.outputs().size() - OUTPUT_SLOTS_PER_PAGE;
                outputOffset.put(recipe, (currentOffset + 1) % (maxOffset + 1));
            }
        }
    }

    // ============ MÉTODOS DE CONFIGURAÇÃO DOS SLOTS ============

    private void setupInputSlots(IRecipeLayoutBuilder builder, IFarmRecipe recipe) {
        List<FarmIngredient> inputs = recipe.inputs();
        if (inputs.isEmpty()) return;

        int offset = inputOffset.getOrDefault(recipe, 0);

        for (int i = 0; i < INPUT_SLOTS_PER_PAGE; i++) {
            int index = offset + i;
            if (index >= inputs.size()) break;

            FarmIngredient input = inputs.get(index);
            if (input.ingredient().getItems().length == 0) continue;

            int x = INPUT_START_X;
            int y = INPUT_START_Y + (i * INPUT_SLOT_SPACING);

            IRecipeSlotBuilder slotBuilder = builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .addRichTooltipCallback((view, tooltip) -> {
                        if (input.chance() < 1.0f) {
                            tooltip.add(Component.translatable("jei.infinity_nexus_farm.chance", (int) (input.chance() * 100)));
                        }
                    });
            for (ItemStack stack : input.ingredient().getItems()) {
                ItemStack displayed = stack.copy();
                displayed.setCount(Math.max(1, input.count()));
                slotBuilder.addItemStack(displayed);
            }
        }
    }

    private void setupOutputSlots(IRecipeLayoutBuilder builder, IFarmRecipe recipe) {
        List<FarmOutput> outputs = recipe.outputs();
        if (outputs.isEmpty()) return;

        int offset = outputOffset.getOrDefault(recipe, 0);

        for (int i = 0; i < OUTPUT_SLOTS_PER_PAGE; i++) {
            int index = offset + i;
            if (index >= outputs.size()) break;

            FarmOutput output = outputs.get(index);
            if (output.ingredient().getItems().length == 0) continue;

            int row = i / OUTPUTS_PER_ROW;
            int col = i % OUTPUTS_PER_ROW;
            int x = OUTPUT_START_X + (col * OUTPUT_SLOT_SPACING);
            int y = OUTPUT_START_Y + (row * OUTPUT_SLOT_SPACING);

            IRecipeSlotBuilder slotBuilder = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addRichTooltipCallback((view, tooltip) -> {
                        if (output.chance() < 1.0f) {
                            tooltip.add(Component.translatable("jei.infinity_nexus_farm.chance", (int) (output.chance() * 100)));
                        }
                    });
            for (ItemStack stack : output.ingredient().getItems()) {
                ItemStack displayed = stack.copy();
                displayed.setCount(Math.max(1, output.count()));
                slotBuilder.addItemStack(displayed);
            }
        }
    }

    // ============ MÉTODOS AUXILIARES ============

    private void setupFluidInputSlots(IRecipeLayoutBuilder builder, IFarmRecipe recipe) {
        List<FluidInput> fluidInputs = recipe.fluidInputs();
        if (fluidInputs.isEmpty()) return;

        for (int i = 0; i < fluidInputs.size(); i++) {
            FluidInput input = fluidInputs.get(i);
            FluidStack fluid = input.fluid();
            if (fluid.isEmpty()) continue;

            int x = FLUID_INPUT_X;
            int y = FLUID_INPUT_Y + (i * FLUID_SLOT_SPACING);

            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .addFluidStack(fluid.getFluid(), fluid.getAmount())
                    .addRichTooltipCallback((view, tooltip) -> {
                        tooltip.add(Component.literal(fluid.getAmount() + " mB"));
                        if (input.chance() < 1.0f) {
                            tooltip.add(Component.translatable("jei.infinity_nexus_farm.chance", (int) (input.chance() * 100)));
                        }
                    });
        }
    }

    private void setupFluidOutputSlots(IRecipeLayoutBuilder builder, IFarmRecipe recipe) {
        List<FluidOutput> fluidOutputs = recipe.fluidOutputs();
        if (fluidOutputs.isEmpty()) return;

        for (int i = 0; i < fluidOutputs.size(); i++) {
            FluidOutput output = fluidOutputs.get(i);
            FluidStack fluid = output.fluid();
            if (fluid.isEmpty()) continue;

            int x = FLUID_OUTPUT_X + (i * FLUID_SLOT_SPACING);
            int y = FLUID_OUTPUT_Y;

            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addFluidStack(fluid.getFluid(), fluid.getAmount())
                    .addRichTooltipCallback((view, tooltip) -> {
                        tooltip.add(Component.literal(fluid.getAmount() + " mB"));
                        if (output.chance() < 1.0f) {
                            tooltip.add(Component.translatable("jei.infinity_nexus_farm.chance", (int) (output.chance() * 100)));
                        }
                    });
        }
    }

    private ItemStack getTierIcon(int tier) {
        return TierIcon.get(tier);
    }
}