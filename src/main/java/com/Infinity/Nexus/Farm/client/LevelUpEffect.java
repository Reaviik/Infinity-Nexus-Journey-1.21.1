package com.Infinity.Nexus.Farm.client;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import java.util.List;

/**
 * Efeito visual de level up: um pilar de partículas douradas que envolve e
 * ascende lentamente em torno do bloco (dando tempo de identificar qual upou),
 * seguido de uma bateria de fogos de artifício reais estourando no alto.
 */
public class LevelUpEffect {

    private LevelUpEffect() {
    }

    public static void spawn(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null)
            return;

        double cx = pos.getX() + 0.5;
        double cy = pos.getY();
        double cz = pos.getZ() + 0.5;

        spawnRisingPillar(level, cx, cy, cz);
        launchFireworks(level, cx, cy, cz);
    }

    /**
     * Pilar de partículas que envolve o bloco e sobe lentamente, persistindo
     * para o jogador identificar qual bloco upou.
     */
    private static void spawnRisingPillar(ServerLevel level, double cx, double cy, double cz) {
        // Anéis ascendentes: várias voltas em espiral subindo ao redor do bloco
        int rings = 10;
        int perRing = 14;
        double maxHeight = 2.8;
        for (int ring = 0; ring < rings; ring++) {
            double y = cy + 0.15 + (ring * (maxHeight / rings));
            double radius = 0.7 + (ring % 2) * 0.35;
            for (int i = 0; i < perRing; i++) {
                double angle = (Math.PI * 2 * i) / perRing + ring * 0.4;
                // Velocidade vertical baixa e aleatória: as partículas sobem devagar,
                // prolongando o efeito ao redor do bloco
                double vy = 0.03 + level.random.nextDouble() * 0.03;
                level.sendParticles(
                        ParticleTypes.END_ROD,
                        cx + Math.cos(angle) * radius,
                        y,
                        cz + Math.sin(angle) * radius,
                        1, 0, vy, 0, 0.01
                );
            }
        }

        // Coluna central subindo lentamente por todo o bloco
        for (int i = 0; i < 24; i++) {
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    cx + (level.random.nextDouble() - 0.5) * 0.4,
                    cy + 0.1 + level.random.nextDouble() * maxHeight,
                    cz + (level.random.nextDouble() - 0.5) * 0.4,
                    1, 0, 0.02 + level.random.nextDouble() * 0.03, 0, 0.01
            );
        }

        // Base brilhante ao redor do bloco no chão
        for (int i = 0; i < 12; i++) {
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    cx + (level.random.nextDouble() - 0.5) * 1.2,
                    cy + 0.1,
                    cz + (level.random.nextDouble() - 0.5) * 1.2,
                    1, 0, 0.04, 0, 0.01
            );
        }
    }

    /**
     * Fogos de artifício reais ascendendo do chão ao redor da farm.
     */
    private static void launchFireworks(ServerLevel level, double cx, double cy, double cz) {
        int[] colors = {
                DyeColor.YELLOW.getFireworkColor(),
                DyeColor.ORANGE.getFireworkColor(),
                DyeColor.BROWN.getFireworkColor(),
                DyeColor.WHITE.getFireworkColor(),
                DyeColor.LIME.getFireworkColor()
        };
        int[] fades = {
                DyeColor.WHITE.getFireworkColor(),
                DyeColor.YELLOW.getFireworkColor()
        };

        double launchY = cy + 0.3;
        for (int i = 0; i < 6; i++) {
            double angle = (Math.PI * 2 * i) / 6.0 + level.random.nextDouble() * 0.5;
            double spread = 0.8 + level.random.nextDouble() * 0.7;
            double x = cx + Math.cos(angle) * spread;
            double z = cz + Math.sin(angle) * spread;

            int color = colors[level.random.nextInt(colors.length)];

            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(
                    2 + level.random.nextInt(2),
                    List.of(new FireworkExplosion(
                            FireworkExplosion.Shape.BURST,
                            IntList.of(color, colors[level.random.nextInt(colors.length)]),
                            IntList.of(fades[level.random.nextInt(fades.length)]),
                            false,
                            true
                    ))
            ));

            FireworkRocketEntity entity = new FireworkRocketEntity(level, x, launchY, z, rocket);
            entity.setDeltaMovement(0, 0.9 + level.random.nextDouble() * 0.5, 0);
            level.addFreshEntity(entity);
        }
    }
}