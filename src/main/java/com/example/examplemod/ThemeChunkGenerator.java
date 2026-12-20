package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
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
                    Block.CODEC.fieldOf("top_block").forGetter(g -> g.topBlock),
                    Block.CODEC.fieldOf("filler_block").forGetter(g -> g.fillerBlock),
                    Block.CODEC.fieldOf("ore_block").forGetter(g -> g.oreBlock)
            ).apply(inst, ThemeChunkGenerator::new));

    private final Block topBlock;
    private final Block fillerBlock;
    private final Block oreBlock;

    public ThemeChunkGenerator(BiomeSource biomeSource, Block topBlock, Block fillerBlock, Block oreBlock) {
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
        // требуется абстрактным ChunkGenerator
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                       StructureManager structureManager, ChunkAccess chunk) {
        LevelChunkSection[] sections = chunk.getSections();

        for (int i = 0; i < sections.length; i++) {
            if (sections[i] == null) continue;
            int baseY = i * 16;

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

                        if (worldY > surfaceY) {
                            state = Blocks.AIR.defaultBlockState();
                        } else if (worldY == surfaceY) {
                            state = topBlock.defaultBlockState();
                        } else if (worldY > surfaceY - 5) {
                            state = fillerBlock.defaultBlockState();
                        } else {
                            int hash = (worldX * 31 + worldY * 17 + worldZ * 13);
                            state = (Math.abs(hash) % 20 == 0)
                                    ? oreBlock.defaultBlockState()
                                    : Blocks.STONE.defaultBlockState();
                        }
                        sections[i].setBlockState(x, dy, z, state, false);
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        double height = 64 + Math.sin(x * 0.05) * 8 + Math.cos(z * 0.05) * 8;
        return (int) height;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        return new NoiseColumn(0, new BlockState[0]);
    }
}