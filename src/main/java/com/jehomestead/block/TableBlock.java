package com.jehomestead.block;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Tables of the same wood become one in every direction. Only the outer corners have legs. A carpet makes a tablecloth, and shears take it off. */
public class TableBlock extends Block implements SimpleWaterloggedBlock, EntityBlock {
	/** Whether there is a cloth on it. Its color is in the {@link TableclothBlockEntity}. */
	public static final BooleanProperty CLOTH = BooleanProperty.create("cloth");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	/** Whether the table goes on there. */
	public static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
	/** Whether the edge bends inwards between this side and the next one clockwise, as in the middle of an L. */
	public static final Map<Direction, BooleanProperty> BENDS = Map.of(
			Direction.NORTH, BooleanProperty.create("north_east_bend"), Direction.EAST, BooleanProperty.create("south_east_bend"),
			Direction.SOUTH, BooleanProperty.create("south_west_bend"), Direction.WEST, BooleanProperty.create("north_west_bend"));
	/** The leg between a side and the next one clockwise. */
	private static final Map<Direction, VoxelShape> LEGS = Shapes.rotateHorizontal(Block.box(13, 0, 1, 15, 14, 3));

	private final Function<BlockState, VoxelShape> shapes;

	public TableBlock(Properties properties) {
		super(properties);
		BlockState state = stateDefinition.any().setValue(WATERLOGGED, false).setValue(CLOTH, false);

		for (Direction side : Direction.Plane.HORIZONTAL) {
			state = state.setValue(SIDES.get(side), false).setValue(BENDS.get(side), false);
		}

		registerDefaultState(state);
		shapes = getShapeForEachState(TableBlock::shape, Stream.concat(BENDS.values().stream(), Stream.of(WATERLOGGED, CLOTH)).toArray(BooleanProperty[]::new));
	}

	private static VoxelShape shape(BlockState state) {
		VoxelShape shape = Block.box(0, 12, 0, 16, 16, 16);

		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (hasLeg(state, side)) {
				shape = Shapes.or(shape, LEGS.get(side));
			}
		}

		return shape;
	}

	private static boolean hasLeg(BlockState state, Direction side) {
		return !state.getValue(SIDES.get(side)) && !state.getValue(SIDES.get(side.getClockWise()));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.apply(state);
	}

	/** A block that is placed diagonally changes the tables beside it, and those then update this one. */
	private BlockState joined(BlockState state, LevelReader level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			Direction next = side.getClockWise();
			boolean joined = level.getBlockState(pos.relative(side)).is(this);
			boolean bend = joined && level.getBlockState(pos.relative(next)).is(this) && !level.getBlockState(pos.relative(side).relative(next)).is(this);
			state = state.setValue(SIDES.get(side), joined).setValue(BENDS.get(side), bend);
		}

		return state;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		return joined(defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER)), level, pos);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		return side.getAxis().isHorizontal() ? joined(state, level, pos) : super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!player.mayBuild()) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		DyeColor old = clothColor(level.getBlockEntity(pos));

		if (Block.byItem(stack.getItem()) instanceof WoolCarpetBlock carpet) {
			// Otherwise, a second carpet would be placed on top when many tables are covered at once.
			if (carpet.getColor() == old) {
				return InteractionResult.CONSUME;
			}

			if (level instanceof ServerLevel server) {
				takeCloth(server, pos, state, old, player);
				level.setBlockAndUpdate(pos, state.setValue(CLOTH, true));

				if (level.getBlockEntity(pos) instanceof TableclothBlockEntity cloth) {
					cloth.setColor(carpet.getColor());
				}

				level.playSound(null, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS);
				player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
				stack.consume(1, player);
			}

			return InteractionResult.SUCCESS;
		}

		if (stack.is(Items.SHEARS) && old != null) {
			if (level instanceof ServerLevel server) {
				takeCloth(server, pos, state, old, player);
				level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS);
				player.awardStat(Stats.ITEM_USED.get(Items.SHEARS));
				stack.hurtAndBreak(1, player, hand);
			}

			return InteractionResult.SUCCESS;
		}

		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	private static @Nullable DyeColor clothColor(@Nullable BlockEntity entity) {
		return entity instanceof TableclothBlockEntity cloth && cloth.getBlockState().getValue(CLOTH) ? cloth.getColor() : null;
	}

	/** Drops the carpet, if there is one. */
	private static void takeCloth(ServerLevel level, BlockPos pos, BlockState state, @Nullable DyeColor color, Player player) {
		if (color != null && !player.hasInfiniteMaterials()) {
			popResourceFromFace(level, pos, Direction.UP, new ItemStack(Items.CARPET.pick(color)));
		}

		level.removeBlockEntity(pos);
		level.setBlockAndUpdate(pos, state.setValue(CLOTH, false));
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		DyeColor color = clothColor(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY));
		List<ItemStack> drops = super.getDrops(state, params);
		return color == null ? drops : Stream.concat(drops.stream(), Stream.of(new ItemStack(Items.CARPET.pick(color)))).toList();
	}

	/** Only tables with a cloth need one. */
	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(CLOTH) ? new TableclothBlockEntity(pos, state) : null;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		BlockState turned = state;

		for (Direction side : Direction.Plane.HORIZONTAL) {
			turned = turned.setValue(SIDES.get(rotation.rotate(side)), state.getValue(SIDES.get(side)))
					.setValue(BENDS.get(rotation.rotate(side)), state.getValue(BENDS.get(side)));
		}

		return turned;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE) {
			return state;
		}

		BlockState mirrored = state;

		for (Direction side : Direction.Plane.HORIZONTAL) {
			// The next side clockwise is the previous one in the mirror.
			mirrored = mirrored.setValue(SIDES.get(mirror.mirror(side)), state.getValue(SIDES.get(side)))
					.setValue(BENDS.get(mirror.mirror(side.getClockWise())), state.getValue(BENDS.get(side)));
		}

		return mirrored;
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED, CLOTH);

		for (Direction side : Direction.Plane.HORIZONTAL) {
			builder.add(SIDES.get(side), BENDS.get(side));
		}
	}
}
