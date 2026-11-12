package local.plaincraft.hyperspeed;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HyperSpeedCruiseClient implements ClientModInitializer {
    public static final String MOD_ID = "plaincraft_hyperspeed_lod_cruise";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        CruiseConfig.load();
        // 以 RoadWeaver 标准 API 暴露本 mod 的负载状态。
        // 时机必须早于任何世界加载：RoadWeaver 的 initial generation 在服务端启动时就跑，
        // 晚注册会让它在该阶段读到「无 provider」而退回默认线程数。
        RoadWeaverLoadSignals.register();
        // 反方向：把本 mod 的资源档位公布给消费方（替代 chunkier 侧 Class.forName 反射
        // 进来取 Method 每 25ms 反射调用）。同样是「越早越好」，但要早于第一次渲染。
        CruiseSignalsProvider.register();
        ClientTickEvents.END_CLIENT_TICK.register(CruiseController::tick);
        ClientTickEvents.END_CLIENT_TICK.register(CruiseLightUpdateScheduler::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> CruiseController.onJoin(client));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CruiseController.onDisconnect(client));
        ClientLifecycleEvents.CLIENT_STOPPING.register(CruiseController::onClientStopping);
        LOGGER.info("HyperSpeed LOD Cruise {} initialized: wingBridge=auto(wings_ac>fantasticwings), sessionEnterSpeed={}, sessionExitSpeed={}, recoveryStableTicks={}, clientRender=6, simulationDistance=6 unchanged, playerListViewDistance=untouched, serverChunkCacheTarget={}/{} above {} blocks/tick, chunkCacheRadiusPacket=none, realChunkPrediction=disabled, collisionProbe=disabled, automaticBrake=disabled, hugeTreeGeneration=blocked, lightMeshFreeze={}, lightMeshRecoveryBatch={}, voxyOnlyTerrainDuringCruise={}, pauseSodiumTerrainBuilds={}, normalVoxySubdivision={}, tuneVoxySubdivision={}, dynamicVoxySubdivision={}, cruiseVoxySubdivisionStart={}, cruiseVoxyRange={}-{}, cruiseVoxyTargetFps={}-{}, waterSeamGuard={}, waterSubdivisionMax={}, waterSampleInterval={}, waterRequiredColumns={}, waterExitSamples={}, VSS corridor={}x{}",
                version(),
                CruiseConfig.INSTANCE.enterSpeedBlocksPerTick,
                CruiseConfig.INSTANCE.exitSpeedBlocksPerTick,
                CruiseConfig.INSTANCE.recoveryStableTicks,
                CruiseConfig.INSTANCE.cruiseServerViewDistance,
                CruiseConfig.INSTANCE.highSpeedServerViewDistance,
                CruiseConfig.INSTANCE.highSpeedViewEnterBlocksPerTick,
                CruiseConfig.INSTANCE.freezeClientLightMeshUpdatesDuringCruise,
                CruiseConfig.INSTANCE.lightMeshRecoveryBatchPerTick,
                CruiseConfig.INSTANCE.useVoxyOnlyTerrainDuringCruise,
                CruiseConfig.INSTANCE.pauseSodiumTerrainBuildsDuringVoxyOnly,
                CruiseConfig.INSTANCE.normalVoxySubdivisionSize,
                CruiseConfig.INSTANCE.tuneVoxySubdivisionDuringCruise,
                CruiseConfig.INSTANCE.dynamicVoxySubdivisionDuringCruise,
                CruiseConfig.INSTANCE.cruiseVoxySubdivisionSize,
                CruiseConfig.INSTANCE.cruiseVoxySubdivisionMinimumSize,
                CruiseConfig.INSTANCE.cruiseVoxySubdivisionMaximumSize,
                CruiseConfig.INSTANCE.cruiseVoxyLowFpsThreshold,
                CruiseConfig.INSTANCE.cruiseVoxyHighFpsThreshold,
                CruiseConfig.INSTANCE.protectVoxyWaterLodSeamsDuringCruise,
                CruiseConfig.INSTANCE.cruiseVoxyWaterSubdivisionMaximumSize,
                CruiseConfig.INSTANCE.voxyWaterSeamSampleIntervalTicks,
                CruiseConfig.INSTANCE.voxyWaterSeamRequiredWaterColumns,
                CruiseConfig.INSTANCE.voxyWaterSeamExitStableSamples,
                CruiseCorridor.HALF_WIDTH_CHUNKS * 2 + 1,
                CruiseCorridor.FORWARD_CHUNKS);
    }

    /**
     * 本 mod 的实际版本，运行时从 {@code fabric.mod.json} 读。
     *
     * <p>原先这里硬编码 {@code 0.1.27}，之后版本一路涨到 0.2.x 而日志纹丝不动 ——
     * 日志说 0.1.27、模组列表说 0.2.3，排查时完全没法判断跑的到底是哪一版。
     * 现在读 {@code FabricLoader} 的 mod metadata，跟着 {@code gradle.properties}
     * 的 {@code mod_version} 自动走，不会再漂。</p>
     */
    private static String version() {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getModContainer(MOD_ID)
                    .map(container -> container.getMetadata().getVersion().getFriendlyString())
                    .orElse("unknown");
        } catch (Throwable failure) {
            // 版本读不到绝不能影响初始化。
            return "unknown";
        }
    }
}
