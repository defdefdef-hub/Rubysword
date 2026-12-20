package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class AnimatedPortalBlock extends Block {

    private final String destinationKey;

    public AnimatedPortalBlock(Properties properties, String destinationKey) {
        super(properties);
        this.destinationKey = destinationKey;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 4; i++) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(
                    ParticleTypes.PORTAL,
                    x, y, z,
                    (random.nextDouble() - 0.5) * 0.6,
                    (random.nextDouble() - 0.5) * 0.4,
                    (random.nextDouble() - 0.5) * 0.6
            );
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (player.isPassenger() || player.isVehicle()) {
            return;
        }
        long now = level.getGameTime();
        long lastTeleport = player.getPersistentData().getLong("examplemod_portal_cd");
        if (now - lastTeleport < 60) {
            return;
        }
        player.getPersistentData().putLong("examplemod_portal_cd", now);
        PortalDestinationRouter.teleport(player, destinationKey);
    }
}