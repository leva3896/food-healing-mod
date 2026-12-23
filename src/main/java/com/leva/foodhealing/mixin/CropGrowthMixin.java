package com.leva.foodhealing.mixin;

import com.leva.foodhealing.production.CropGrowth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class CropGrowthMixin {
    @Inject(method = "randomTick", at = @At("RETURN"))
    private void foodhealing$afterGrowth(ServerLevel level, BlockPos pos, RandomSource rng, CallbackInfo ci) {
        CropGrowth.afterTick((BlockState)(Object)this, level, pos, rng);
    }
}
