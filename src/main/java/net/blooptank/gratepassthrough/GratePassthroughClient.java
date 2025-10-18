package net.blooptank.gratepassthrough;

import net.blooptank.gratepassthrough.block.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.render.BlockRenderLayer;

public class GratePassthroughClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.putBlock(ModBlocks.TEST_GRATE_BLOCK, BlockRenderLayer.CUTOUT);
    }
    
}
