package net.blooptank.gratepassthrough.block;

import org.jetbrains.annotations.Nullable;

import net.blooptank.gratepassthrough.GratePassthrough;
import net.blooptank.gratepassthrough.util.BubbleColumnProperties;
import net.blooptank.gratepassthrough.util.ModTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BubbleColumnBlock;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

public class CustomGrate extends TransparentBlock implements Waterloggable{

	/* Properties */

    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public static final IntProperty WATER_LEVEL = IntProperty.of("water_level", 0, 8);
	public static final EnumProperty<BubbleColumnProperties> BUBBLE_COLUMN_PROP = EnumProperty.of("bubble_column", BubbleColumnProperties.class);

    public CustomGrate(Settings settings) {
		super(settings);
        this.setDefaultState(this.getDefaultState().with(WATERLOGGED, false));
		this.setDefaultState(this.getDefaultState().with(WATER_LEVEL, 0));
		this.setDefaultState(this.getDefaultState().with(BUBBLE_COLUMN_PROP, BubbleColumnProperties.FALSE));
    }
    
    @Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED, WATER_LEVEL, BUBBLE_COLUMN_PROP);
	}

	/* Place Block, Move Block */

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
		BlockState blockState = ctx.getWorld().getBlockState(ctx.getBlockPos());
		return super.getPlacementState(ctx).with(WATERLOGGED, fluidState.isOf(Fluids.WATER))
			.with(WATER_LEVEL, fluidState.isOf(Fluids.WATER) || fluidState.isOf(Fluids.FLOWING_WATER) ? fluidState.getLevel() : 0)
			.with(BUBBLE_COLUMN_PROP, blockState.isOf(Blocks.BUBBLE_COLUMN) ? (blockState.get(BubbleColumnBlock.DRAG) ?
				BubbleColumnProperties.DOWNWARDS : BubbleColumnProperties.UPWARDS) : BubbleColumnProperties.FALSE);
	}

	//PISTON BLOCK ENTITY -> tick

	/*@Override
	public void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
		GratePassthrough.LOGGER.info("Test " + moved);
		if (moved) {
			world.setBlockState(pos, state.with(BUBBLE_COLUMN_PROP, BubbleColumnProperties.DOWNWARDS), Block.NOTIFY_ALL);
		}
	}*/

	/*@Override
	public void prepare(BlockState state, WorldAccess world, BlockPos pos, int flags, int maxUpdateDepth) {
		GratePassthrough.LOGGER.info("Test " + pos);
		world.setBlockState(pos, state.with(BUBBLE_COLUMN_PROP, BubbleColumnProperties.DOWNWARDS), Block.NOTIFY_ALL);
	}*/

	/* Block Updates */

	@Override
	protected BlockState getStateForNeighborUpdate(
		BlockState state,
		WorldView world,
		ScheduledTickView tickView,
		BlockPos pos,
		Direction direction,
		BlockPos neighborPos,
		BlockState neighborState,
		Random random
	) {
		if ((Boolean)state.get(WATERLOGGED)) {
			tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
		}
		else if (state.get(WATER_LEVEL) > 0) {
			tickView.scheduleFluidTick(pos, Fluids.FLOWING_WATER, Fluids.FLOWING_WATER.getTickRate(world));
		}

		if (checkWaterState(state, true) && (
			!canBubbleColumnPlaceAt(state, world, pos)
			|| direction == Direction.DOWN
			|| direction == Direction.UP && !(neighborState.isOf(Blocks.BUBBLE_COLUMN) || checkWaterState(neighborState, true)) &&
			isStillWater(neighborState))) {
			tickView.scheduleBlockTick(pos, this, 5);
		}

		return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		BubbleColumnBlock.update(world, pos, state, world.getBlockState(pos.down()));
	}



	/* Fluid Properties */

    @Override
	protected FluidState getFluidState(BlockState state) {
		return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) :
            state.get(WATER_LEVEL) > 0 ? Fluids.WATER.getFlowing(Math.min(state.get(WATER_LEVEL), 8), state.get(WATER_LEVEL) == 8) :
            super.getFluidState(state);
	}

	@Override
	public boolean canFillWithFluid(@Nullable LivingEntity filler, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
		return fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
	}

    @Override
	public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluidState) {
        if (fluidState.getFluid() == Fluids.EMPTY) {
            world.setBlockState(pos, state.with(WATER_LEVEL, 0), Block.NOTIFY_ALL);
			return true;
		}
		else if (fluidState.getFluid() == Fluids.FLOWING_WATER) {
            world.setBlockState(pos, state.with(WATER_LEVEL, fluidState.getLevel()), Block.NOTIFY_ALL);
            world.scheduleFluidTick(pos, fluidState.getFluid(), fluidState.getFluid().getTickRate(world));
            return true;
        }
		else if (!state.get(WATERLOGGED) && fluidState.getFluid() == Fluids.WATER) {
			if (!world.isClient()) {
				world.setBlockState(pos, state.with(WATERLOGGED, true).with(WATER_LEVEL, 8), Block.NOTIFY_ALL);
				world.scheduleFluidTick(pos, fluidState.getFluid(), fluidState.getFluid().getTickRate(world));
				if (world.getBlockState(pos.down()).isOf(Blocks.MAGMA_BLOCK) || world.getBlockState(pos.down()).isOf(Blocks.SOUL_SAND)) {
					world.scheduleBlockTick(pos, this, 5);
				}
			}

			return true;
		} else {
			return false;
		}
	}

	@Override
	public ItemStack tryDrainFluid(@Nullable LivingEntity drainer, WorldAccess world, BlockPos pos, BlockState state) {
		if (state.get(WATERLOGGED)) {
			world.setBlockState(pos, state.with(WATERLOGGED, false).with(WATER_LEVEL, 0)
				.with(BUBBLE_COLUMN_PROP, BubbleColumnProperties.FALSE), Block.NOTIFY_ALL);
			if (!state.canPlaceAt(world, pos)) {
				world.breakBlock(pos, true);
			}

			return new ItemStack(Items.WATER_BUCKET);
		} else {
			return ItemStack.EMPTY;
		}
	}

	/* Item, Particle, and Projectile Collision */

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		if (context instanceof EntityShapeContext entityShapeContext) {
			Entity entity = entityShapeContext.getEntity();
			if (entity == null)
				return VoxelShapes.empty();
			if (entity != null && (entity.getType() == EntityType.ITEM || entity.getType().isIn(ModTags.Entity.PASSTHROUGH_PROJECTILES)))
				return VoxelShapes.empty();
		}

		return super.getCollisionShape(state, world, pos, context);
	}

	/* Bubble Column Functionality */

	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		if (state.get(BUBBLE_COLUMN_PROP) == BubbleColumnProperties.FALSE)
			return;
		/* Taken straight from source */
		double d = pos.getX();
		double e = pos.getY();
		double f = pos.getZ();
		if (state.get(BUBBLE_COLUMN_PROP) == BubbleColumnProperties.DOWNWARDS) {
			world.addImportantParticleClient(ParticleTypes.CURRENT_DOWN, d + 0.5, e + 0.8, f, 0.0, 0.0, 0.0);
			if (random.nextInt(200) == 0) {
				world.playSoundClient(
					d,
					e,
					f,
					SoundEvents.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT,
					SoundCategory.BLOCKS,
					0.2F + random.nextFloat() * 0.2F,
					0.9F + random.nextFloat() * 0.15F,
					false
				);
			}
		} else {
			world.addImportantParticleClient(ParticleTypes.BUBBLE_COLUMN_UP, d + 0.5, e, f + 0.5, 0.0, 0.04, 0.0);
			world.addImportantParticleClient(ParticleTypes.BUBBLE_COLUMN_UP, d + random.nextFloat(), e + random.nextFloat(), f + random.nextFloat(), 0.0, 0.04, 0.0);
			if (random.nextInt(200) == 0) {
				world.playSoundClient(
					d, e, f, SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundCategory.BLOCKS, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false
				);
			}
		}
	}

	@Override
	protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler) {
		if (state.get(BUBBLE_COLUMN_PROP) == BubbleColumnProperties.FALSE)
			return;
		/* Taken straight from source */
		BlockState blockState = world.getBlockState(pos.up());
		boolean bl = blockState.getCollisionShape(world, pos).isEmpty() && blockState.getFluidState().isEmpty();
		if (bl) {
			entity.onBubbleColumnSurfaceCollision(state.get(BUBBLE_COLUMN_PROP) == BubbleColumnProperties.DOWNWARDS, pos);
		} else {
			entity.onBubbleColumnCollision(state.get(BUBBLE_COLUMN_PROP) == BubbleColumnProperties.DOWNWARDS);
		}
	}

	/* Bubble Column Helper Functions */

	protected boolean canBubbleColumnPlaceAt(BlockState state, WorldView world, BlockPos pos) {
		BlockState blockState = world.getBlockState(pos.down());
		return blockState.isOf(Blocks.BUBBLE_COLUMN) || CustomGrate.checkWaterState(blockState, true) || blockState.isOf(Blocks.MAGMA_BLOCK) || blockState.isOf(Blocks.SOUL_SAND);
	}

	private static boolean isStillWater(BlockState state) {
		return state.isOf(Blocks.BUBBLE_COLUMN) || checkWaterState(state, false) || state.isOf(Blocks.WATER) && state.getFluidState().getLevel() >= 8 && state.getFluidState().isStill();
	}

	public static boolean checkWaterState(BlockState state, boolean isBubbleColumn) {
		return state.isOf(ModBlocks.TEST_GRATE_BLOCK) && state.get(WATERLOGGED) &&
			(!isBubbleColumn || state.get(BUBBLE_COLUMN_PROP) != BubbleColumnProperties.FALSE);
	}
}
