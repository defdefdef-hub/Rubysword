package com.example.examplemod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class UniverseScannerItem extends Item {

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
            String type = generateType(hash);
            String tip = generateTip(hash);

            player.sendSystemMessage(Component.literal("=== Скан вселенной ===").withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.literal("Код: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(code).withStyle(ChatFormatting.AQUA)));
            player.sendSystemMessage(Component.literal("Тип: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(type).withStyle(ChatFormatting.YELLOW)));
            player.sendSystemMessage(Component.literal("Совет: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(tip).withStyle(ChatFormatting.WHITE)));

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.3F);

            // Небольшой кулдаун 1 секунда, чтобы не спамить в чат
            player.getCooldowns().addCooldown(this, 20);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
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

    private String generateType(int hash) {
        return switch (hash % 5) {
            case 0 -> "Обычная";
            case 1 -> "Богатая (повышенный шанс лута)";
            case 2 -> "Опасная (береги ресурсы)";
            case 3 -> "Аномальная (нестабильная)";
            default -> "Кроненберг";
        };
    }

    private String generateTip(int hash) {
        return switch (hash % 5) {
            case 0 -> "Отличное место для базы или гаража.";
            case 1 -> "Стоит обыскать постройки и пещеры.";
            case 2 -> "Держи портал наготове для побега.";
            case 3 -> "Проверяй высоту и свойства блоков.";
            default -> "Лучше долго здесь не задерживаться.";
        };
    }
}