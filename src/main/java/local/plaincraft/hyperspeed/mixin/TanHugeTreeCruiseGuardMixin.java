package local.plaincraft.hyperspeed.mixin;

import local.plaincraft.hyperspeed.CruiseController;
import local.plaincraft.hyperspeed.CruiseState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ConfiguredFeature.class, priority = 3000)
abstract class TanHugeTreeCruiseGuardMixin<FC extends FeatureConfiguration, F extends Feature<FC>> {
    @Shadow
    @Final
    public F feature;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void plaincraft$blockHugeTreesDuringCruise(
            WorldGenLevel level,
            ChunkGenerator generator,
            RandomSource random,
            BlockPos origin,
            CallbackInfoReturnable<Boolean> callbackInfo) {
        if (!CruiseState.isCpuProtectionActive() || feature == null) {
            return;
        }
        if (feature.getClass().getName().startsWith("tannyjung.tanshugetrees")) {
            CruiseController.recordHugeTreeGenerationSuppressed(origin);
            callbackInfo.setReturnValue(false);
        }
    }
}
