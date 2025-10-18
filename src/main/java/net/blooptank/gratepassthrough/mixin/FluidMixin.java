package net.blooptank.gratepassthrough.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import net.blooptank.gratepassthrough.block.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidFillable;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

@Mixin(FlowableFluid.class)
public class FluidMixin {
    @Redirect(method = "receivesFlow", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;getCollisionShape" +
    "(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/shape/VoxelShape;"))
    private static VoxelShape flowCollisionBox(BlockState blockState, BlockView world, BlockPos pos) {
        if (blockState.isOf(ModBlocks.TEST_GRATE_BLOCK)) {
            return VoxelShapes.empty();
        }
        else
            return blockState.getCollisionShape(world, pos);
    }

    @Inject(method = "onScheduledTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;setBlockState" +
        "(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z"), cancellable = true)
    private static void setWaterloggedState(ServerWorld world, BlockPos pos, BlockState blockState, FluidState fluidState, CallbackInfo ci) {
        if (world.getBlockState(pos).getBlock() instanceof FluidFillable fluidFillable)
        {
			fluidFillable.tryFillWithFluid(world, pos, world.getBlockState(pos), fluidState);
            ci.cancel();
        }
    }
}
