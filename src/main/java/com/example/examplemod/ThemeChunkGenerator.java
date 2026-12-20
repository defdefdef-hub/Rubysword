package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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

    public static final MapCodec<ThemeChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            ResourceLocation.CODEC.fieldOf("top_block").forGetter(g -> g.topBlockId),
            ResourceLocation.CODEC.fieldOf("filler_block").forGetter(g -> g.fillerBlockId),
            ResourceLocation.CODEC.fieldOf("ore_block").forGetter(g -> g.oreBlockId)
    ).apply(inst, ThemeChunkGenerator::new));

    private final ResourceLocation topBlockId;
    private final ResourceLocation fillerBlockId;
    private final ResourceLocation oreBlockId;

    private volatile BlockState cachedTopState;
    private volatile BlockState cachedFillerState;
    private volatile BlockState cachedOreState;

    public ThemeChunkGenerator(
            BiomeSource biomeSource,
            ResourceLocation topBlockId,
            ResourceLocation fillerBlockId,
            ResourceLocation oreBlockId
    ) {
        super(biomeSource);
        this.topBlockId = topBlockId;
        this.fillerBlockId = fillerBlockId;
        this.oreBlockId = oreBlockId;
    }

    private BlockState resolveBlockState(ResourceLocation id, Block fallback) {
        Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(fallback);
        return block.defaultBlockState();
    }

    private BlockState topState() {
        BlockState state = this.cachedTopState;
        if (state == null) {
            state = resolveBlockState(this.topBlockId, Blocks.STONE);
            this.cachedTopState = state;
        }
        return state;
    }

    private BlockState fillerState() {
        BlockState state = this.cachedFillerState;
        if (state == null) {
            state = resolveBlockState(this.fillerBlockId, Blocks.STONE);
            this.cachedFillerState = state;
        }
        return state;
    }

    private BlockState oreState() {
        BlockState state = this.cachedOreState;
        if (state == null) {
            state = resolveBlockState(this.oreBlockId, Blocks.STONE);
            this.cachedOreState = state;
        }
        return state;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(
            WorldGenRegion region,
            long seed,
            RandomState randomState,
            BiomeManager biomeManager,
            StructureManager structureManager,
            ChunkAccess chunk,
            GenerationStep.Carving carving
    ) {}

    @Override
    public void buildSurface(
            WorldGenRegion region,
            StructureManager structureManager,
            RandomState randomState,
            ChunkAccess chunk
    ) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public int getSeaLevel() {
        return 63;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos blockPos) {
        list.add("ThemeChunkGenerator: top=" + topBlockId + ", filler=" + fillerBlockId + ", ore=" + oreBlockId);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            ChunkAccess chunk
    ) {
        LevelChunkSection[] sections = chunk.getSections();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState top = topState();
        BlockState filler = fillerState();
        BlockState ore = oreState();

        int minY = chunk.getMinBuildHeight();
        int chunkMinX = chunk.getPos().getMinBlockX();
        int chunkMinZ = chunk.getPos().getMinBlockZ();

        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null) continue;
            int baseY = minY + i * 16;

            for (int x = 0; x < 16; x++) {
                int worldX = chunkMinX + x;
                for (int z = 0; z < 16; z++) {
                    int worldZ = chunkMinZ + z;
                    int surfaceY = computeSurfaceY(worldX, worldZ);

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
                            int hash = worldX * 31 + worldY * 17 + worldZ * 13;
                            state = (Math.abs(hash) % 20 == 0) ? ore : stone;
                        }

                        section.setBlockState(x, dy, z, state, false);
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    private int computeSurfaceY(int x, int z) {
        double height = 64
                + Math.sin(x * 0.05) * 8
                + Math.cos(z * 0.05) * 8
                + Math.sin((x + z) * 0.02) * 4;
        return (int) height;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        return computeSurfaceY(x, z);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int depth = getGenDepth();
        int minY = getMinY();
        int surfaceY = computeSurfaceY(x, z);

        BlockState[] states = new BlockState[depth];
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState top = topState();
        BlockState filler = fillerState();

        for (int i = 0; i < depth; i++) {
            int y = minY + i;
            if (y == minY) {
                states[i] = bedrock;
            } else if (y > surfaceY) {
                states[i] = air;
            } else if (y == surfaceY) {
                states[i] = top;
            } else if (y > surfaceY - 5) {
                states[i] = filler;
            } else {
                states[i] = stone;
            }
        }

        return new NoiseColumn(minY, states);
    }
}
