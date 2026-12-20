package com.example.examplemod;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class RickBlasterItem extends Item {

    private static final double RANGE = 32.0;
    private static final float DAMAGE = 24.0F; // 12 сердец
    private static final int COOLDOWN_TICKS = 10; // 0.5 секунды

    // Ярко-зелёный цвет плазмы (RGB от 0 до 1)
    private static final DustParticleOptions LASER_PARTICLE =
            new DustParticleOptions(new Vector3f(0.1F, 1.0F, 0.35F), 1.1F);

    public RickBlasterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eyePos = player.getEyePosition(1.0F);
            Vec3 lookVec = player.getLookAngle();
            Vec3 endPos = eyePos.add(lookVec.scale(RANGE));

            // 1. Проверяем, не упёрся ли луч в блок
            BlockHitResult blockHit = level.clip(new ClipContext(
                    eyePos, endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            double maxDist = blockHit.getType() != HitResult.Type.MISS
                    ? blockHit.getLocation().distanceTo(eyePos)
                    : RANGE;
            Vec3 targetEnd = eyePos.add(lookVec.scale(maxDist));

            // 2. Ищем сущность на пути луча
            AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(maxDist)).inflate(1.0);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    level, player, eyePos, targetEnd, searchBox,
                    e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable());

            Vec3 hitPoint = targetEnd;
            if (entityHit != null) {
                Entity hitEntity = entityHit.getEntity();
                hitPoint = entityHit.getLocation();

                hitEntity.hurt(player.damageSources().playerAttack(player), DAMAGE);
                hitEntity.push(lookVec.x * 0.4, 0.15, lookVec.z * 0.4);
            }

            // 3. Рисуем лазерный луч из частиц
            spawnLaserBeam(serverLevel, eyePos.add(0, -0.15, 0), hitPoint);

            // 4. Звук выстрела и кулдаун
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.6F, 1.8F);

            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void spawnLaserBeam(ServerLevel level, Vec3 start, Vec3 end) {
        double distance = start.distanceTo(end);
        int steps = (int) (distance * 2.5);
        Vec3 diff = end.subtract(start);

        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 point = start.add(diff.scale(t));
            level.sendParticles(LASER_PARTICLE, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
    }
}