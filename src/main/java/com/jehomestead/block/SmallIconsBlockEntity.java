package com.jehomestead.block;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Remembers which small icons are in a block. As properties they would make over 300,000 block states. */
public class SmallIconsBlockEntity extends BlockEntity {
	private final NonNullList<ItemStack> icons = NonNullList.withSize(SmallIconsBlock.PLACES, ItemStack.EMPTY);
	private @Nullable VoxelShape shape;

	public SmallIconsBlockEntity(BlockPos pos, BlockState state) {
		super(Icons.SMALL_ENTITY, pos, state);
	}

	public ItemStack get(int place) {
		return icons.get(place);
	}

	void set(int place, ItemStack icon) {
		icons.set(place, icon);
		changed();
	}

	void clear() {
		icons.clear();
		changed();
	}

	boolean isEmpty() {
		return icons.stream().allMatch(ItemStack::isEmpty);
	}

	boolean isFull() {
		return icons.stream().noneMatch(ItemStack::isEmpty);
	}

	ItemStack first() {
		return icons.stream().filter(icon -> !icon.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
	}

	private void changed() {
		setChanged();
		redraw();
	}

	private void redraw() {
		shape = null;

		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	/** Around the icons that are there, so that the wall can be reached between them. */
	VoxelShape getShape() {
		if (shape == null) {
			shape = Shapes.empty();

			for (int place = 0; place < icons.size(); place++) {
				Icons.Icon icon = Icons.ofSmall(icons.get(place).getItem());

				if (icon != null) {
					AABB large = icon.block().defaultBlockState().setValue(IconBlock.FACING, getBlockState().getValue(IconBlock.FACING))
							.setValue(IconBlock.STANDING, getBlockState().getValue(IconBlock.STANDING)).getShape(level, worldPosition).bounds();
					Vec3 middle = SmallIconsBlock.offset(getBlockState(), place).add(0.5);
					shape = Shapes.or(shape, Shapes.create(
							(large.minX - 0.5) * SmallIconsBlock.SCALE + middle.x, (large.minY - 0.5) * SmallIconsBlock.SCALE + middle.y, (large.minZ - 0.5) * SmallIconsBlock.SCALE + middle.z,
							(large.maxX - 0.5) * SmallIconsBlock.SCALE + middle.x, (large.maxY - 0.5) * SmallIconsBlock.SCALE + middle.y, (large.maxZ - 0.5) * SmallIconsBlock.SCALE + middle.z));
				}
			}
		}

		return shape;
	}

	/** For SmallIconsModel in the client: the item in each place. */
	@Override
	public @Nullable Object getRenderData() {
		List<Item> shown = icons.stream().map(ItemStack::getItem).toList();
		return shown;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		shape = null;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		icons.clear();
		ContainerHelper.loadAllItems(input, icons);
		shape = null;

		if (level != null && level.isClientSide()) {
			redraw();
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		// Stored even when empty, so clients hear about icons being taken.
		ContainerHelper.saveAllItems(output, icons, true);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);

		if (level != null) {
			Containers.dropContents(level, pos, icons);
		}
	}
}
