package net.blooptank.gratepassthrough.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.blooptank.gratepassthrough.block.CustomGrate;
import net.blooptank.gratepassthrough.block.ModBlocks;
import net.blooptank.gratepassthrough.util.BubbleColumnProperties;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BubbleColumnBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldAccess;


@Mixin(BubbleColumnBlock.class)
public class BubbleColumnMixin {
    @Redirect(method = "isStillWater", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isOf" +
        "(Lnet/minecraft/block/Block;)Z"))
    private static boolean isStillWater_BlockState(BlockState state, Block block) {
        return checkBlockState(state, block, false);
    }

    @Redirect(method = "canPlaceAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isOf" +
        "(Lnet/minecraft/block/Block;)Z"))
    private static boolean canPlateAt_BlockState(BlockState state, Block block) {
        return checkBlockState(state, block, true);
    }

    @Redirect(method = "getStateForNeighborUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isOf" +
        "(Lnet/minecraft/block/Block;)Z"))
    private static boolean getStateForNeighborUpdate_BlockState(BlockState state, Block block) {
        return checkBlockState(state, block, true);
    }

    @Inject(method = "getBubbleState(Lnet/minecraft/block/BlockState;)Lnet/minecraft/block/BlockState;", at = @At("HEAD"), cancellable = true)
    private static void getBubbleState_BlockState(BlockState state, CallbackInfoReturnable<BlockState> cir) {
        if (CustomGrate.checkWaterState(state, true)) {
            cir.setReturnValue(Blocks.BUBBLE_COLUMN.getDefaultState().with(BubbleColumnBlock.DRAG, state.get(CustomGrate.BUBBLE_COLUMN_PROP) == BubbleColumnProperties.DOWNWARDS));
        }
    }

    private static boolean checkBlockState(BlockState state, Block block, boolean isBubbleColumn) {
        if (block == Blocks.BUBBLE_COLUMN) {
            return state.isOf(block) || CustomGrate.checkWaterState(state, isBubbleColumn);
        }
        return state.isOf(block);
    }

    @Redirect(method = "update(Lnet/minecraft/world/WorldAccess;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;" +
        "Lnet/minecraft/block/BlockState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldAccess;setBlockState" +
        "(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z"))
    private static boolean updateBubbleColumn(WorldAccess world, BlockPos pos, BlockState state, int flags) {
        if (world.getBlockState(pos).isOf(ModBlocks.TEST_GRATE_BLOCK)) {
            if (state.isOf(Blocks.WATER))
                return world.setBlockState(pos, world.getBlockState(pos).with(CustomGrate.BUBBLE_COLUMN_PROP,
                    BubbleColumnProperties.FALSE), flags);
            return world.setBlockState(pos, world.getBlockState(pos).with(CustomGrate.BUBBLE_COLUMN_PROP,
                state.get(BubbleColumnBlock.DRAG) ? BubbleColumnProperties.DOWNWARDS : BubbleColumnProperties.UPWARDS), flags);
        }
        return world.setBlockState(pos, state, flags);
    }
}
