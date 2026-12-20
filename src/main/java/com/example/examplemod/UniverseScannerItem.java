package com.example.examplemod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class UniverseScannerItem extends Item {

    private static final int RADIUS = 32;

    public UniverseScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            String dimId = level.dimension().location().toString();
            int hash = Math.abs(dimId.hashCode());
            String code = generateCode(dimId, hash);

            AABB area = player.getBoundingBox().inflate(RADIUS);
            List<Monster> monsters = level.getEntitiesOfClass(Monster.class, area);
            int monsterCount = monsters.size();

            ScanStats stats = scanBlocks(level, player.blockPosition(), RADIUS);

            String type;
            ChatFormatting typeColor;
            String tip;

            if (monsterCount >= 10) {
                type = "Критическая (мобов рядом: " + monsterCount + ")";
                typeColor = ChatFormatting.RED;
                tip = "Держи портал открытым и не задерживайся.";
            } else if (monsterCount >= 3) {
                type = "Опасная (мобов рядом: " + monsterCount + ")";
                typeColor = ChatFormatting.GOLD;
                tip = "Зачисти периметр перед строительством базы.";
            } else if (stats.chests >= 2 || stats.ores >= 12) {
                type = "Богатая (сундуков: " + stats.chests + ", руд: " + stats.ores + ")";
                typeColor = ChatFormatting.YELLOW;
                tip = "Стоит обыскать постройки и стены поблизости.";
            } else if (monsterCount == 0 && stats.chests == 0 && stats.ores == 0) {
                type = "Пустая / Спокойная (угроз не найдено)";
                typeColor = ChatFormatting.AQUA;
                tip = "Коридоры тихие — можно спокойно исследовать дальше.";
            } else {
                type = "Обычная (мобов: " + monsterCount + ", руд: " + stats.ores + ")";
                typeColor = ChatFormatting.GREEN;
                tip = "Неплохое место для разведки.";
            }

            player.sendSystemMessage(Component.literal("=== Скан вселенной (R=" + RADIUS + ") ===").withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.literal("Измерение: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(dimId).withStyle(ChatFormatting.DARK_GRAY)));
            player.sendSystemMessage(Component.literal("Код: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(code).withStyle(ChatFormatting.AQUA)));
            player.sendSystemMessage(Component.literal("Статус: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(type).withStyle(typeColor)));
            player.sendSystemMessage(Component.literal("Совет: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(tip).withStyle(ChatFormatting.WHITE)));

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.3F);

            player.getCooldowns().addCooldown(this, 20);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private ScanStats scanBlocks(Level level, BlockPos center, int radius) {
        int chests = 0;
        int ores = 0;

        // Лёгкий шаг по сетке (каждый 2-й блок), чтобы не просаживать TPS на телефоне
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minY = Math.max(level.getMinBuildHeight(), center.getY() - 16);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + 16);
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x += 2) {
            for (int y = minY; y <= maxY; y += 2) {
                for (int z = minZ; z <= maxZ; z += 2) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;

                    if (isOre(state)) {
                        ores++;
                    }

                    BlockEntity be = level.getBlockEntity(pos);
                    if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) {
                        chests++;
                    }
                }
            }
        }

        return new ScanStats(chests, ores);
    }

    private boolean isOre(BlockState state) {
        ResourceLocation oreTag = ResourceLocation.fromNamespaceAndPath("c", "ores");
        boolean inTag = state.getTags().anyMatch(tag -> tag.location().equals(oreTag));
        if (inTag) return true;

        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.endsWith("_ore") || path.contains("ore_");
    }

    private String generateCode(String dimId, int hash) {
        if (dimId.equals("minecraft:overworld")) return "C-137";
        if (dimId.equals("minecraft:the_nether")) return "N-666";
        if (dimId.equals("minecraft:the_end")) return "E-001";

        char prefix = switch (hash % 4) {
            case 0 -> 'C';
            case 1 -> 'J';
            case 2 -> 'D';
            default -> 'X';
        };
        int number = (hash % 9000) + 100;
        return prefix + "-" + number;
    }

    private record ScanStats(int chests, int ores) {}
}