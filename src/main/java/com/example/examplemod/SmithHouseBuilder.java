package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.AABB;

public final class SmithHouseBuilder {

    private SmithHouseBuilder() {}

    public record BuildResult(BlockPos spawnPos, SmithFamilyData.Family family) {}

    public static BuildResult ensureHouseAndGarage(ServerLevel level, BlockPos anchor, String universeCode) {
        SmithFamilyData.Family family = SmithFamilyData.forUniverse(universeCode);

        BlockPos floorBase = anchor.below();
        BlockPos markerChest = floorBase.offset(5, 1, -3);

        if (!level.getBlockState(markerChest).is(Blocks.CHEST)) {
            buildShell(level, floorBase);
            placeGarageLoot(level, floorBase);
        }

        spawnSmithFamily(level, floorBase, family);

        BlockPos spawnPos = floorBase.offset(-3, 1, 0);
        return new BuildResult(spawnPos, family);
    }

    private static void buildShell(ServerLevel level, BlockPos base) {
        for (int dx = -6; dx <= 8; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                boolean isGarage = dx >= 1;
                var floorBlock = isGarage ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
                var wallBlock = isGarage ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
                var roofBlock = isGarage ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();

                level.setBlockAndUpdate(base.offset(dx, 0, dz), floorBlock);

                boolean outerX = dx == -6 || dx == 8;
                boolean outerZ = dz == -5 || dz == 5;
                boolean dividerWall = dx == 0;

                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (dy == 4) {
                        level.setBlockAndUpdate(p, roofBlock);
                    } else if (dividerWall && Math.abs(dz) <= 1 && dy <= 2) {
                        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                    } else if (outerX || outerZ || dividerWall) {
                        boolean window = !dividerWall && dy == 2 && (dz == 0 || dx == -3 || dx == 4);
                        level.setBlockAndUpdate(p, window ? Blocks.GLASS_PANE.defaultBlockState() : wallBlock);
                    } else {
                        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        level.setBlockAndUpdate(base.offset(-3, 3, 0), Blocks.LANTERN.defaultBlockState());
        level.setBlockAndUpdate(base.offset(4, 3, 0), Blocks.SEA_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(base.offset(4, 1, 3), Blocks.CRAFTING_TABLE.defaultBlockState());
    }

    private static void placeGarageLoot(ServerLevel level, BlockPos base) {
        BlockPos chestPos = base.offset(5, 1, -3);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());

        BlockEntity be = level.getBlockEntity(chestPos);
        if (be instanceof ChestBlockEntity chest) {
            Item gun = BuiltInRegistries.ITEM
                    .getOptional(ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "portal_gun"))
                    .orElse(Items.COMPASS);
            chest.setItem(0, new ItemStack(gun, 1));
            chest.setItem(1, new ItemStack(Items.TORCH, 16));
            chest.setChanged();
        }
    }

    private static void spawnSmithFamily(ServerLevel level, BlockPos base, SmithFamilyData.Family family) {
        BlockPos min = base.offset(-7, 0, -6);
        BlockPos max = base.offset(7, 4, 6);
        var existing = level.getEntitiesOfClass(
                SmithNpcEntity.class,
                new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1)
        );
        if (!existing.isEmpty()) {
            return;
        }

        spawnOne(level, base.offset(-2, 1, -3), family.universeCode(), "rick", family.rick());
        spawnOne(level, base.offset(-4, 1, -3), family.universeCode(), "morty", family.morty());
        spawnOne(level, base.offset(-2, 1, 3), family.universeCode(), "beth", family.beth());
        spawnOne(level, base.offset(-4, 1, 3), family.universeCode(), "jerry", family.jerry());
        spawnOne(level, base.offset(-5, 1, 0), family.universeCode(), "summer", family.summer());
    }

    private static void spawnOne(ServerLevel level, BlockPos pos, String code, String role, String name) {
        SmithNpcEntity npc = ExampleMod.SMITH_NPC.get().create(level);
        if (npc == null) return;
        npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        npc.configureFamilyMember(code, role, name);
        level.addFreshEntity(npc);
    }

    @SuppressWarnings("unused")
    private static void placeFamilySigns(ServerLevel level, BlockPos base, SmithFamilyData.Family family) {
        BlockPos signPos = base.offset(-1, 1, -3);
        level.setBlockAndUpdate(signPos, Blocks.OAK_SIGN.defaultBlockState());
        BlockEntity be = level.getBlockEntity(signPos);
        if (be instanceof SignBlockEntity sign) {
            SignText front = new SignText()
                    .setMessage(0, Component.literal(family.universeCode()))
                    .setMessage(1, Component.literal(family.rick()))
                    .setMessage(2, Component.literal(family.morty()))
                    .setMessage(3, Component.literal(family.beth() + ", " + family.jerry()));
            SignText back = new SignText()
                    .setMessage(0, Component.literal("Семья Смитов"))
                    .setMessage(1, Component.literal("Саммер: " + family.summer()))
                    .setMessage(2, Component.literal("Гараж ->"))
                    .setMessage(3, Component.literal("Пушка в сундуке"));
            sign.setText(front, true);
            sign.setText(back, false);
            sign.setChanged();
        }
    }
}