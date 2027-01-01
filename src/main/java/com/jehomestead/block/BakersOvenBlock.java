package com.jehomestead.block;

import java.util.List;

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

/** As high and as deep as a counter, with a worktop where the finished food waits. */
public class BakersOvenBlock extends AbstractFurnaceBlock {
	/** In pixels, when facing north: the middle of each place on the worktop. */
	public static final List<Vec3> PLACES = List.of(new Vec3(11.75, 16, 3.5), new Vec3(4.25, 16, 3.5), new Vec3(11.75, 16, 8.75), new Vec3(4.25, 16, 8.75));

	public BakersOvenBlock(Properties properties) {
		super(properties);
	}

	/** The fire crackles, and a little smoke comes out above the door, if there is no range hood. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		steam(state, level, pos, random);

		if (!state.getValue(LIT)) {
			return;
		}

		if (random.nextInt(10) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 1, false);
		}

		if (random.nextInt(4) == 0 && !RangeHoodBlock.isAbove(level, pos)) {
			Direction facing = state.getValue(FACING);
			double aside = random.nextDouble() * 0.5 - 0.25;
			level.addParticle(ParticleTypes.SMOKE,
					pos.getX() + 0.5 + facing.getStepX() * 0.5 + facing.getStepZ() * aside, pos.getY() + 0.7,
					pos.getZ() + 0.5 + facing.getStepZ() * 0.5 + facing.getStepX() * aside, 0, 0, 0);
		}
	}

	/** Finished food steams until someone takes it. */
	private static void steam(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(8) != 0 || StoveBlock.isCovered(level, pos) || !(level.getBlockEntity(pos) instanceof BakersOvenBlockEntity oven)) {
			return;
		}

		int place = random.nextInt(PLACES.size());

		if (!oven.getCooling(place).isEmpty()) {
			Vec3 middle = PLACES.get(place).subtract(8, 0, 8).scale(1 / 16.0).yRot((float) Math.toRadians(180 - state.getValue(FACING).toYRot()));
			level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5 + middle.x, pos.getY() + middle.y + 0.35, pos.getZ() + 0.5 + middle.z, 0, 0, 0);
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return ModBlocks.BAKERS_OVEN_ENTITY.create(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel server
				? createTickerHelper(type, ModBlocks.BAKERS_OVEN_ENTITY, (ticked, pos, current, oven) -> BakersOvenBlockEntity.serverTick(server, pos, current, oven))
				: null;
	}

	@Override
	protected void openContainer(Level level, BlockPos pos, Player player) {
		if (level.getBlockEntity(pos) instanceof BakersOvenBlockEntity oven) {
			player.openMenu(oven);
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
