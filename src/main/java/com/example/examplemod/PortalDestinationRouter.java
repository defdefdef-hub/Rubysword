package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PortalDestinationRouter {

    private static final Pattern C_DIMENSION = Pattern.compile("^c-(\\d{1,4})$");

    public static final ResourceKey<Level> C_137 = key("c_137");
    public static final ResourceKey<Level> CITADEL = key("citadel");
    public static final ResourceKey<Level> CRONENBERG = key("cronenberg");
    public static final ResourceKey<Level> BIRDPERSON = key("birdperson");
    public static final ResourceKey<Level> PURGE = key("purge");

    public static final ResourceKey<Level> DIAMOND = key("diamond");
    public static final ResourceKey<Level> PIZZA = key("pizza");
    public static final ResourceKey<Level> REDSTONE = key("redstone");

    private PortalDestinationRouter() {}

    private static ResourceKey<Level> key(String path) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("examplemod", path));
    }

    public record Target(ServerLevel level, BlockPos pos, String label, SmithFamilyData.Family family) {}

    public static Target resolve(ServerLevel currentLevel, String rawInput) {
        String input = rawInput == null ? "" : rawInput.trim().toLowerCase(Locale.ROOT);

        return switch (input) {
            case "overworld" -> toLevel(currentLevel, Level.OVERWORLD, 0, "Overworld");
            case "nether" -> toLevel(currentLevel, Level.NETHER, 0, "Nether");
            case "end" -> toLevel(currentLevel, Level.END, 0, "The End");
            case "diamond" -> toLevel(currentLevel, DIAMOND, 0, "Diamond");
            case "pizza" -> toLevel(currentLevel, PIZZA, 0, "Pizza");
            case "redstone" -> toLevel(currentLevel, REDSTONE, 0, "Redstone");
            case "citadel" -> toLevel(currentLevel, CITADEL, 777, "Citadel of Ricks");
            case "cronenberg" -> toLevel(currentLevel, CRONENBERG, 666, "Cronenberg World");
            case "birdperson" -> toLevel(currentLevel, BIRDPERSON, 303, "Bird World");
            case "purge" -> toLevel(currentLevel, PURGE, 911, "Purge Planet");
            default -> resolveNumberedDimension(currentLevel, input);
        };
    }

    private static Target resolveNumberedDimension(ServerLevel currentLevel, String input) {
        String normalized = input.equals("c137") ? "c-137" : input;
        Matcher matcher = C_DIMENSION.matcher(normalized);
        if (matcher.matches()) {
            int number = Integer.parseInt(matcher.group(1));
            if (number >= 1 && number <= 9999) {
                String code = "c-" + number;
                ResourceKey<Level> pool = (number == 137)
                        ? C_137
                        : switch (number % 3) {
                            case 0 -> DIAMOND;
                            case 1 -> PIZZA;
                            default -> REDSTONE;
                        };

                ServerLevel targetLevel = currentLevel.getServer().getLevel(pool);
                if (targetLevel == null) {
                    targetLevel = currentLevel;
                }

                int anchorX = (number == 137) ? 0 : ((number * 512) % 200_000);
                int anchorZ = (number == 137) ? 0 : (((number / 3) * 512) % 200_000);
                int groundY = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, anchorX, anchorZ);
                if (groundY <= targetLevel.getMinBuildHeight()) {
                    groundY = 70;
                }

                BlockPos anchor = new BlockPos(anchorX, groundY, anchorZ);
                SmithHouseBuilder.BuildResult built = SmithHouseBuilder.ensureHouseAndGarage(targetLevel, anchor, code);

                return new Target(
                        targetLevel,
                        built.spawnPos(),
                        built.family().universeCode() + " (Дом Смитов)",
                        built.family()
                );
            }
        }
        return new Target(currentLevel, currentLevel.getSharedSpawnPos(), "Unknown: " + input, null);
    }

    private static Target toLevel(ServerLevel currentLevel, ResourceKey<Level> targetKey, int seedOffset, String label) {
        ServerLevel targetLevel = currentLevel.getServer().getLevel(targetKey);
        if (targetLevel == null) {
            return new Target(currentLevel, currentLevel.getSharedSpawnPos(), label + " (fallback)", null);
        }
        int x = seedOffset * 16;
        int z = seedOffset * 16;
        int y = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= targetLevel.getMinBuildHeight()) {
            y = 70;
        }
        return new Target(targetLevel, new BlockPos(x, y + 1, z), label, null);
    }

    public static void teleport(ServerPlayer player, String rawInput) {
        ServerLevel current = player.serverLevel();
        Target target = resolve(current, rawInput);
        player.teleportTo(
                target.level(),
                target.pos().getX() + 0.5,
                target.pos().getY(),
                target.pos().getZ() + 0.5,
                Set.of(),
                player.getYRot(),
                player.getXRot()
        );
        if (target.family() != null) {
            SmithFamilyData.Family f = target.family();
            player.sendSystemMessage(Component.literal(
                    "[" + f.universeCode() + "] Дом Смитов: "
                            + f.rick() + ", " + f.morty() + ", " + f.beth() + ", " + f.jerry() + ", " + f.summer()
            ));
        }
    }
}