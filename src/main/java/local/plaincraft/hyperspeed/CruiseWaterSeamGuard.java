package local.plaincraft.hyperspeed;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;

public final class CruiseWaterSeamGuard {
    private static final int SAMPLE_RADIUS_BLOCKS = 16;
    private static final int[][] SAMPLE_OFFSETS = {
        {-SAMPLE_RADIUS_BLOCKS, -SAMPLE_RADIUS_BLOCKS},
        {0, -SAMPLE_RADIUS_BLOCKS},
        {SAMPLE_RADIUS_BLOCKS, -SAMPLE_RADIUS_BLOCKS},
        {-SAMPLE_RADIUS_BLOCKS, 0},
        {0, 0},
        {SAMPLE_RADIUS_BLOCKS, 0},
        {-SAMPLE_RADIUS_BLOCKS, SAMPLE_RADIUS_BLOCKS},
        {0, SAMPLE_RADIUS_BLOCKS},
        {SAMPLE_RADIUS_BLOCKS, SAMPLE_RADIUS_BLOCKS}
    };

    private static CruiseWaterSeamPolicy.State state =
            new CruiseWaterSeamPolicy.State(false, 0);
    private static int ticksUntilSample;
    private static int waterColumns;
    private static int sampledColumns;
    private static boolean waterBiome;
    private static long transitions;

    private CruiseWaterSeamGuard() {
    }

    public static boolean tick(Minecraft client, LocalPlayer player) {
        CruiseConfig config = CruiseConfig.INSTANCE;
        if (!config.protectVoxyWaterLodSeamsDuringCruise
                || client.level == null
                || player == null) {
            reset();
            return false;
        }
        if (ticksUntilSample > 0) {
            --ticksUntilSample;
            return state.active();
        }
        ticksUntilSample = Math.max(1, config.voxyWaterSeamSampleIntervalTicks) - 1;

        Detection detection = detect(
                client.level,
                player,
                config.voxyWaterSeamRequiredWaterColumns);
        boolean previousActive = state.active();
        state = CruiseWaterSeamPolicy.update(
                state,
                detection.waterDetected(),
                config.voxyWaterSeamExitStableSamples);
        waterColumns = detection.waterColumns();
        sampledColumns = detection.sampledColumns();
        waterBiome = detection.waterBiome();
        if (state.active() != previousActive) {
            ++transitions;
            HyperSpeedCruiseClient.LOGGER.info(
                    "HyperSpeed Voxy water seam guard {}: waterBiome={}, waterColumns={}/{}, drySamples={}, transitions={}",
                    state.active() ? "engaged" : "released",
                    waterBiome,
                    waterColumns,
                    sampledColumns,
                    state.drySamples(),
                    transitions);
        }
        return state.active();
    }

    public static void reset() {
        state = new CruiseWaterSeamPolicy.State(false, 0);
        ticksUntilSample = 0;
        waterColumns = 0;
        sampledColumns = 0;
        waterBiome = false;
    }

    public static boolean isActive() {
        return state.active();
    }

    public static int waterColumns() {
        return waterColumns;
    }

    public static int sampledColumns() {
        return sampledColumns;
    }

    public static boolean waterBiome() {
        return waterBiome;
    }

    public static long transitions() {
        return transitions;
    }

    private static Detection detect(
            ClientLevel level,
            LocalPlayer player,
            int requiredWaterColumns) {
        BlockPos playerPosition = player.blockPosition();
        boolean biomeMatches = level.getBiome(playerPosition).is(BiomeTags.IS_OCEAN)
                || level.getBiome(playerPosition).is(BiomeTags.IS_RIVER);
        int wet = 0;
        int sampled = 0;
        for (int[] offset : SAMPLE_OFFSETS) {
            int x = player.getBlockX() + offset[0];
            int z = player.getBlockZ() + offset[1];
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            ++sampled;
            int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (surfaceY >= level.getMinBuildHeight()
                    && level.getFluidState(new BlockPos(x, surfaceY, z)).is(FluidTags.WATER)) {
                ++wet;
            }
        }
        return new Detection(
                biomeMatches || wet >= Math.max(1, requiredWaterColumns),
                biomeMatches,
                wet,
                sampled);
    }

    private record Detection(
            boolean waterDetected,
            boolean waterBiome,
            int waterColumns,
            int sampledColumns) {
    }
}
