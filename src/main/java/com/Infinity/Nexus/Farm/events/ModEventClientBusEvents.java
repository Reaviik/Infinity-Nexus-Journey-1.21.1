package com.Infinity.Nexus.Farm.events;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.block.entity.ModBlockEntities;
import com.Infinity.Nexus.Farm.block.entity.renderer.FarmRenderer;
import com.Infinity.Nexus.Farm.block.entity.renderer.WarehouseRenderer;
import com.Infinity.Nexus.Farm.client.FarmHudOverlay;
import com.Infinity.Nexus.Farm.client.FarmLookOverlay;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.entity.ModEntities;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = InfinityNexusFarm.MOD_ID, value = Dist.CLIENT)
public class ModEventClientBusEvents {

    @SubscribeEvent
    public static void registerBER(EntityRenderersEvent.RegisterRenderers event) {
        BlockEntityRenderers.register(ModBlockEntities.COPPER_GOLEM_PRESS_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.GRAVEL_WASHER_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.LAVA_GENERATOR_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.WAREHOUSE_BE.get(), WarehouseRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.FLUID_WAREHOUSE_BE.get(), WarehouseRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.ENERGY_GENERATOR_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.ENERGY_WAREHOUSE_BE.get(), WarehouseRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.WATER_CONDENSER_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.GREENHOUSE_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.FURNACE_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.CRUSHER_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.QUARRY_BE.get(), FarmRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.MELTER_BE.get(), FarmRenderer::new);
        event.registerEntityRenderer(ModEntities.RAID_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.RAID_ARROW.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
        FarmDefinitionReloadListener.registerClient(event);
    }

    @SubscribeEvent
    public static void renderFarmHud(RenderGuiEvent.Post event) {
        FarmHudOverlay.render(event);
        FarmLookOverlay.render(event);
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        FarmLookOverlay.handleScroll(event);
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PlayerFarmData.clearClientCache();
    }
}
