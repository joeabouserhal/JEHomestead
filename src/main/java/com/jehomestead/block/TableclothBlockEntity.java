package com.jehomestead.block;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers the color of a tablecloth. As a property of the table it would make over 100,000 block states. */
public class TableclothBlockEntity extends BlockEntity {
	private static final String COLOR_KEY = "color";

	private DyeColor color = DyeColor.WHITE;

	public TableclothBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.TABLECLOTH_ENTITY, pos, state);
	}

	public DyeColor getColor() {
		return color;
	}

	void setColor(DyeColor color) {
		this.color = color;
		setChanged();
		redraw();
	}

	private void redraw() {
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	/** For TableclothModel in the client. */
	@Override
	public @Nullable Object getRenderData() {
		return color;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		color = input.read(COLOR_KEY, DyeColor.CODEC).orElse(DyeColor.WHITE);

		if (level != null && level.isClientSide()) {
			redraw();
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(COLOR_KEY, DyeColor.CODEC, color);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
