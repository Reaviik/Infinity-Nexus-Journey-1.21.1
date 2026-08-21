// FarmRenderer.java - Renderiza o lastGen acima de qualquer farm
package com.Infinity.Nexus.Farm.block.entity.renderer;

import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.api.ItemRenderConfig;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.client.FarmToss;
import com.Infinity.Nexus.Farm.config.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class FarmRenderer implements BlockEntityRenderer<BaseFarmBlockEntity> {

    private static final Minecraft MC = Minecraft.getInstance();

    public FarmRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BaseFarmBlockEntity pBlockEntity, float pPartialTick, PoseStack pPoseStack,
                       MultiBufferSource pBufferSource, int pPackedLight, int pPackedOverlay) {

        // Farm destruída por raid: renderiza SÓ o overlay escuro (multipart no
        // blockstate), sem o item virtual "voando" por cima.
        if (pBlockEntity.isDestroyed()) {
            return;
        }

        // Verificação mais leve possível
        if (MC.player == null ||
                MC.player.distanceToSqr(
                        pBlockEntity.getBlockPos().getX() + 0.5,
                        pBlockEntity.getBlockPos().getY() + 0.5,
                        pBlockEntity.getBlockPos().getZ() + 0.5
                ) > Config.farm_item_render_distance * Config.farm_item_render_distance) {
            return;
        }

        ItemStack itemStack = pBlockEntity.getLastGen();
        if (itemStack.isEmpty()) {
            return;
        }

        // Configuração de render data-driven (farm_type/<id>.json), com fallback do default.
        FarmType farmType = FarmTypeRegistry.getByBlock(pBlockEntity.getBlockState().getBlock());
        FarmDefinition definition = farmType != null
                ? FarmDefinitionReloadListener.getOrDefault(farmType.id(), farmType.definition())
                : FarmDefinition.DEFAULT;
        ItemRenderConfig render = definition.render();
        if (!render.enabled()) {
            return;
        }

        ItemRenderer itemRenderer = MC.getItemRenderer();
        pPoseStack.pushPose();

        ItemRenderConfig.Position position = render.position();
        pPoseStack.translate(position.x(), position.y(), position.z());
        pPoseStack.scale(render.scale(), render.scale(), render.scale());

        ItemRenderConfig.Rotation rotation = render.rotation();
        if (rotation.x() != 0f) {
            pPoseStack.mulPose(Axis.XP.rotationDegrees(rotation.x()));
        }
        if (rotation.y() != 0f) {
            pPoseStack.mulPose(Axis.YP.rotationDegrees(rotation.y()));
        }
        if (rotation.z() != 0f) {
            pPoseStack.mulPose(Axis.ZP.rotationDegrees(rotation.z()));
        }

        if (rotation.speed() != 0f) {
            float spin = (pBlockEntity.getLevel().getGameTime() + pPartialTick) * rotation.speed();
            pPoseStack.mulPose(Axis.YP.rotationDegrees(spin));
        }

        itemRenderer.renderStatic(
                itemStack,
                ItemDisplayContext.FIXED,
                pPackedLight,
                OverlayTexture.NO_OVERLAY,
                pPoseStack,
                pBufferSource,
                pBlockEntity.getLevel(),
                0
        );

        pPoseStack.popPose();

        // Itens "voando" em arco entre a farm e o manager (consumo de input /
        // depósito da produção), implementado em todas as farms.
        FarmToss.renderForFarm(pBlockEntity, pPartialTick, pPoseStack, pBufferSource, pPackedLight, pPackedOverlay);
    }

    @Override
    public boolean shouldRenderOffScreen(BaseFarmBlockEntity pBlockEntity) {
        return false;
    }
}