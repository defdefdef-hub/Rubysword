package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ThemeChunkGenerator extends ChunkGenerator {
    public static final MapCodec<ThemeChunkGenerator> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
                    BuiltInRegistries.BLOCK.holderByNameCodec().fieldOf("top_block").forGetter(g -> g.topBlock),
                    BuiltInRegistries.BLOCK.holderByNameCodec().fieldOf("filler_block").forGetter(g -> g.fillerBlock),
                    BuiltInRegistries.BLOCK.holderByNameCodec().fieldOf("ore_block").forGetter(g -> g.oreBlock)
            ).apply(inst, ThemeChunkGenerator::new));

    private final Holder<Block> topBlock;
    private final Holder<Block> fillerBlock;
    private final Holder<Block> oreBlock;

    public ThemeChunkGenerator(
            BiomeSource biomeSource,
            Holder<Block> topBlock,
            Holder<Block> fillerBlock,
            Holder<Block> oreBlock
    ) {
        super(biomeSource);
        this.topBlock = topBlock;
        this.fillerBlock = fillerBlock;
        this.oreBlock = oreBlock;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState,
                             BiomeManager biomeManager, StructureManager structureManager,
                             ChunkAccess chunk, GenerationStep.Carving carving) {}

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager,
                             RandomState randomState, ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    @Override
    public int getGenDepth() { return 384; }

    @Override
    public int getSeaLevel() { return 63; }

    @Override
    public int getMinY() { return -64; }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos blockPos) {
        list.add("ThemeChunkGenerator: top=" + topBlock.unwrapKey().map(k -> k.location().toString()).orElse("?"));
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                       StructureManager structureManager, ChunkAccess chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState top = topBlock.value().defaultBlockState();
        BlockState filler = fillerBlock.value().defaultBlockState();
        BlockState ore = oreBlock.value().defaultBlockState();

        int minY = chunk.getMinBuildHeight();

        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null) continue;
            int baseY = minY + i * 16;

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int worldX = chunk.getPos().getMinBlockX() + x;
                    int worldZ = chunk.getPos().getMinBlockZ() + z;

                    double height = 64
                            + Math.sin(worldX * 0.05) * 8
                            + Math.cos(worldZ * 0.05) * 8
                            + Math.sin((worldX + worldZ) * 0.02) * 4;
                    int surfaceY = (int) height;

                    for (int dy = 0; dy < 16; dy++) {
                        int worldY = baseY + dy;
                        BlockState state;

                        if (worldY == minY) {
                            state = bedrock;
                        } else if (worldY > surfaceY) {
                            state = air;
                        } else if (worldY == surfaceY) {
                            state = top;
                        } else if (worldY > surfaceY - 5) {
                            state = filler;
                        } else {
                            int hash = (worldX * 31 + worldY * 17 + worldZ * 13);
                            state = (Math.abs(hash) % 20 == 0) ? ore : stone;
                        }
                        section.setBlockState(x, dy, z, state, false);
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        double height = 64
                + Math.sin(x * 0.05) * 8
                + Math.cos(z * 0.05) * 8
                + Math.sin((x + z) * 0.02) * 4;
        return (int) height;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int depth = getGenDepth();
        BlockState[] states = new BlockState[depth];
        int surfaceY = getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
        for (int i = 0; i < depth; i++) {
            int y = getMinY() + i;
            if (y == getMinY()) states[i] = Blocks.BEDROCK.defaultBlockState();
            else if (y > surfaceY) states[i] = Blocks.AIR.defaultBlockState();
            else if (y == surfaceY) states[i] = topBlock.value().defaultBlockState();
            else if (y > surfaceY - 5) states[i] = fillerBlock.value().defaultBlockState();
            else states[i] = Blocks.STONE.defaultBlockState();
        }
        return new NoiseColumn(getMinY(), states);
    }
}