package com.jehomestead.block;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** As high and as deep as a counter, with four burners on top. */
public class StoveBlock extends AbstractFurnaceBlock {
	/** How far the middle of a burner is from the middle of the stove, to the side and to the back or front. */
	private static final double BURNER_DISTANCE = 3.5 / 16;

	public StoveBlock(Properties properties) {
		super(properties);
	}

	/** Where a burner is from the middle of the block, at the height of the top. Seen from the front, the first two are at the back, and the left one comes first. */
	public static Vec3 burner(int burner, Direction facing) {
		Direction left = facing.getClockWise();
		double toLeft = burner % 2 == 0 ? BURNER_DISTANCE : -BURNER_DISTANCE;
		double toFront = burner < 2 ? -BURNER_DISTANCE : BURNER_DISTANCE;
		return new Vec3(left.getStepX() * toLeft + facing.getStepX() * toFront, 0.5, left.getStepZ() * toLeft + facing.getStepZ() * toFront);
	}

	/** Whether something stands on the stove, where the pans would be. */
	public static boolean isCovered(Level level, BlockPos pos) {
		return !level.getBlockState(pos.above()).isAir();
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new StoveBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel server
				? createTickerHelper(type, ModBlocks.STOVE_ENTITY, (ticked, pos, current, stove) -> StoveBlockEntity.serverTick(server, pos, current, stove))
				: null;
	}

	@Override
	protected void openContainer(Level level, BlockPos pos, Player player) {
		if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove) {
			player.openMenu(stove);
		}
	}

	/** Smoke rises from every pan with food that is not done yet, and steam from what is done. A range hood takes in the smoke. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) {
			return;
		}

		boolean lit = state.getValue(LIT);

		if (lit && random.nextInt(10) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.SMOKER_SMOKE, SoundSource.BLOCKS, 1, 1, false);
		}

		if (isCovered(level, pos)) {
			return;
		}

		boolean smokes = lit && !RangeHoodBlock.isAbove(level, pos);

		// Only a little, to keep the food in view.
		for (int burner = 0; burner < StoveBlockEntity.BURNERS; burner++) {
			boolean cooks = !stove.getItem(burner).isEmpty();

			if (!stove.getFood(burner).isEmpty() && (smokes || !cooks) && random.nextInt(8) == 0) {
				Vec3 place = Vec3.atCenterOf(pos).add(burner(burner, state.getValue(FACING)));
				level.addParticle(cooks ? ParticleTypes.SMOKE : ParticleTypes.WHITE_SMOKE, place.x, place.y + 0.3, place.z, 0, 0, 0);
			}
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CounterBlock.SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
