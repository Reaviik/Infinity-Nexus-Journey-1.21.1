package com.Infinity.Nexus.Farm.client;

import com.Infinity.Nexus.Farm.client.PlayerFarmData.ItemEntry;
import com.Infinity.Nexus.Farm.utils.FarmCoreResources;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Overlay compacta: para cada item salvo na data do player renderiza o ícone
 * à esquerda (sem fundo) e um pequeno fundo apenas na parte do valor/quantidade,
 * empilhados verticalmente no canto inferior direito.
 */
public class FarmHudOverlay {

    private static final long DELTA_DURATION_MS = 1000;

    private FarmHudOverlay() {
    }

    public static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null)
            return;

        PlayerFarmData.pruneClientDeltas(DELTA_DURATION_MS);

        List<ItemEntry> entries = PlayerFarmData.getClientItems();
        if (entries.isEmpty())
            return;

        GuiGraphics guiGraphics = event.getGuiGraphics();

        int iconSize = 16;
        int gap = 2;
        int valueHeight = 13;
        int rowGap = 2;
        int margin = 6;

        // Prepara as linhas (ícone + quantidade) filtrando itens inválidos
        record Row(ItemStack stack, String amount, String itemId, int valueWidth, int rowWidth) {
        }
        List<Row> rows = new ArrayList<>();
        for (ItemEntry entry : entries) {
            ItemStack stack = entry.toStack();
            if (stack.isEmpty())
                continue;
            // Whitelist de recursos core (tag core_resources): só o que está na
            // lista aparece na overlay (mesma whitelist do botão "Coletar" do warehouse).
            if (!FarmCoreResources.isCoreItem(stack))
                continue;
            String amount = formatAmount(entry.amount());
            int textWidth = mc.font.width(amount);
            int valuePadX = 3;
            int valueWidth = valuePadX + textWidth + valuePadX;
            rows.add(new Row(stack, amount, entry.itemId(), valueWidth, iconSize + gap + valueWidth));
        }
        if (rows.isEmpty())
            return;

        int totalWidth = 0;
        for (Row row : rows) {
            totalWidth = Math.max(totalWidth, row.rowWidth());
        }

        int guiWidth = guiGraphics.guiWidth();
        int guiHeight = guiGraphics.guiHeight();

        int x = guiWidth - margin - totalWidth;
        int baseY = guiHeight - margin;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int rowTop = baseY - (i + 1) * iconSize - i * rowGap;

            int iconY = rowTop;
            int valueX = x + iconSize + gap;
            int valueY = rowTop + (iconSize - valueHeight);

            // Fundo apenas na parte do valor
            guiGraphics.fill(valueX, valueY, valueX + row.valueWidth(), valueY + valueHeight, 0x8C000000);
            guiGraphics.fill(valueX, valueY, valueX + row.valueWidth(), valueY + 1, 0xFFAAAAAA);
            guiGraphics.fill(valueX, valueY + valueHeight - 1, valueX + row.valueWidth(), valueY + valueHeight, 0xFF555555);

            // Ícone do item (antes do fundo)
            guiGraphics.renderItem(row.stack(), x, iconY);

            // Quantidade
            guiGraphics.drawString(
                    mc.font,
                    row.amount(),
                    valueX + 3,
                    valueY + (valueHeight - mc.font.lineHeight) / 2,
                    0xFFFFFFFF,
                    true
            );

            // Efeito de mudança (+N / -N) flutuando e sumindo em ~1s, antes do ícone
            PlayerFarmData.ResourceDelta delta = PlayerFarmData.getClientDelta(row.itemId());
            if (delta != null && delta.delta() != 0) {
                long age = System.currentTimeMillis() - delta.timestamp();
                if (age >= 0 && age < DELTA_DURATION_MS) {
                    float t = age / (float) DELTA_DURATION_MS;
                    int alpha = (int) (255 * (1f - t));
                    String deltaText = (delta.delta() > 0 ? "+" : "-") + formatAmount(Math.abs((long) delta.delta()));
                    int color = (alpha << 24) | (delta.delta() > 0 ? 0x55FF55 : 0xFF5555);
                    int deltaWidth = mc.font.width(deltaText);
                    int deltaX = x - deltaWidth - 2;
                    int deltaY = iconY + (iconSize - mc.font.lineHeight) / 2 - (int) (t * 8);
                    guiGraphics.drawString(mc.font, deltaText, deltaX, deltaY, color, true);
                }
            }
        }

        RenderSystem.disableBlend();
    }

    private static String formatAmount(long value) {
        if (value < 1000)
            return Long.toString(value);

        double v = value;
        char[] suffixes = {'k', 'm', 'b', 't'};
        int index = -1;
        while (v >= 1000 && index < suffixes.length - 1) {
            v /= 1000;
            index++;
        }

        String formatted = String.format("%.1f", v);
        if (formatted.endsWith(".0"))
            formatted = formatted.substring(0, formatted.length() - 2);
        return formatted + suffixes[index];
    }
}