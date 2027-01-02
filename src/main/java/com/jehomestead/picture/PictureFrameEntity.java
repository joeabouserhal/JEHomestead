package com.jehomestead.picture;

import java.util.Arrays;
import java.util.Comparator;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A picture frame on a wall, or a small one that stands on a block and leans back. Its owner can change it. */
public class PictureFrameEntity extends HangingEntity {
	/** How far it stands out from the wall. */
	public static final double DEPTH = 1.5 / 16;
	/** How much room a standing one takes. */
	private static final double STANDING_HEIGHT = 15.0 / 16;
	private static final double STANDING_DEPTH = 8.0 / 16;
	private static final double REACH = 4;
	private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(PictureFrameEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(PictureFrameEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> STANDING = SynchedEntityData.defineId(PictureFrameEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<String> PHOTO = SynchedEntityData.defineId(PictureFrameEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> PHOTO_FROM = SynchedEntityData.defineId(PictureFrameEntity.class, EntityDataSerializers.STRING);

	private @Nullable UUID owner;
	private String ownerName = "";
	/** The block where it was put up, which it covers in every size. */
	private @Nullable BlockPos hungAt;
	/** For trying out whether another size fits in place of this one. */
	private @Nullable PictureFrameEntity replaced;

	public PictureFrameEntity(EntityType<? extends PictureFrameEntity> type, Level level) {
		super(type, level);
	}

	PictureFrameEntity(Level level, BlockPos pos, Direction facing, boolean standing, PictureFrames.Style style) {
		super(PictureFrames.ENTITY, level, pos);
		entityData.set(STYLE, style.name());
		entityData.set(STANDING, standing);
		setDirection(facing);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(STYLE, "");
		data.define(SIZE, 0);
		data.define(STANDING, false);
		data.define(PHOTO, "");
		data.define(PHOTO_FROM, "");
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);

		if ((SIZE.equals(accessor) || STANDING.equals(accessor)) && pos != null) {
			recalculateBoundingBox();
			setOldPos();
		}
	}

	public PictureFrames.Style getStyle() {
		return PictureFrames.byName(entityData.get(STYLE));
	}

	public boolean isStanding() {
		return entityData.get(STANDING);
	}

	public FrameSize getSize() {
		return isStanding() ? FrameSize.SMALL_SQUARE : FrameSize.byId(entityData.get(SIZE));
	}

	private void setSize(FrameSize size) {
		entityData.set(SIZE, size.ordinal());
	}

	/** The name of its photo in {@link PhotoStore}, or nothing. */
	public String getPhoto() {
		return entityData.get(PHOTO);
	}

	/** Empty instead if an operator removed it. */
	void setPhoto(String photo) {
		UUID from = null;

		if (!photo.isEmpty() && level() instanceof ServerLevel level) {
			PhotoUploads uploads = PhotoUploads.of(level.getServer());
			photo = uploads.isRemoved(photo) ? "" : photo;
			from = uploads.whoUploaded(photo);
		}

		entityData.set(PHOTO, photo);
		entityData.set(PHOTO_FROM, from == null ? "" : from.toString());
	}

	/** The player who uploaded the photo. It may be somebody else's frame by now. */
	public @Nullable UUID whoUploadedPhoto() {
		String from = entityData.get(PHOTO_FROM);
		return from.isEmpty() ? null : UUID.fromString(from);
	}

	/** @param pos one from {@link #findRoom} */
	void resize(FrameSize size, BlockPos pos) {
		hungAt = getHungAt();
		this.pos = pos;
		setSize(size);
		recalculateBoundingBox();
	}

	/** Not that block anymore if something else moved or turned it. */
	private BlockPos getHungAt() {
		return hungAt != null && hungAt.closerThan(pos, 4) && hungAt.get(getDirection().getAxis()) == pos.get(getDirection().getAxis()) ? hungAt : pos;
	}

	private FrameContents contents() {
		return new FrameContents(getSize(), getPhoto());
	}

	/** Whoever puts it up owns it. */
	void setOwner(Player owner) {
		this.owner = owner.getUUID();
		ownerName = owner.getPlainTextName();
	}

	/** Those without an owner, such as summoned ones, are everybody's. */
	public boolean canBeChangedBy(ServerPlayer player) {
		return isAlive() && !player.isSpectator() && player.mayBuild() && level().mayInteract(player, pos) && player.isWithinEntityInteractionRange(this, REACH)
				&& (owner == null || owner.equals(player.getUUID()) || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
	}

	/** Where there is room for it in another size. It moves over if something is in the way, as long as it still covers the block where it was put up. */
	public @Nullable BlockPos findRoom(FrameSize size) {
		BlockPos start = getHungAt();
		PictureFrameEntity other = new PictureFrameEntity(level(), start, getDirection(), isStanding(), getStyle());
		other.replaced = this;

		if (isStanding()) {
			return size == FrameSize.SMALL_SQUARE && other.canBePlaced() ? start : null;
		}

		Direction left = getDirection().getCounterClockWise();
		return BlockPos.betweenClosedStream(-size.width() / 2, -size.height() / 2, 0, (size.width() - 1) / 2, (size.height() - 1) / 2, 0)
				.map(BlockPos::immutable).sorted(Comparator.comparingInt(moved -> moved.distManhattan(BlockPos.ZERO)))
				.map(moved -> start.relative(left, moved.getX()).above(moved.getY()))
				.filter(place -> {
					other.resize(size, place);
					return other.canBePlaced();
				}).findFirst().orElse(null);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (player instanceof ServerPlayer serverPlayer) {
			if (canBeChangedBy(serverPlayer)) {
				ServerPlayNetworking.send(serverPlayer, new FramePackets.Open(getId(), Arrays.stream(FrameSize.values()).filter(size -> findRoom(size) != null).toList(),
						serverPlayer.level().getGameRules().get(PictureFrames.PHOTO_UPLOADS)));
			} else if (owner != null && !owner.equals(player.getUUID())) {
				player.sendOverlayMessage(Component.translatable("jehomestead.picture_frame.owner", ownerName));
			}
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected AABB calculateBoundingBox(BlockPos pos, Direction facing) {
		if (isStanding()) {
			boolean alongX = facing.getAxis() == Direction.Axis.Z;
			return AABB.ofSize(Vec3.atBottomCenterOf(pos).add(0, STANDING_HEIGHT / 2, 0), alongX ? 1 : STANDING_DEPTH, STANDING_HEIGHT, alongX ? STANDING_DEPTH : 1);
		}

		FrameSize size = getSize();
		// Like paintings, those of an even size reach half a block further up and to the left.
		Vec3 center = Vec3.atCenterOf(pos).relative(facing, DEPTH / 2 - 0.5)
				.relative(facing.getCounterClockWise(), size.width() % 2 == 0 ? 0.5 : 0).relative(Direction.UP, size.height() % 2 == 0 ? 0.5 : 0);
		boolean alongX = facing.getAxis() == Direction.Axis.Z;
		return AABB.ofSize(center, alongX ? size.width() : DEPTH, size.height(), alongX ? DEPTH : size.width());
	}

	@Override
	public boolean survives() {
		if (!isStanding()) {
			return super.survives();
		}

		// Only its own block has to be free, because fences reach into it from below.
		return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && Block.canSupportCenter(level(), pos.below(), Direction.UP) && canCoexist(false);
	}

	@Override
	protected boolean canCoexist(boolean allowIntersectingSameType) {
		return !level().hasEntities(EntityTypeTest.forClass(HangingEntity.class), getPopBox(),
				other -> other != this && other != replaced && (other.getType() == getType() || other.getDirection() == getDirection()));
	}

	@Override
	public void dropItem(ServerLevel level, @Nullable Entity causedBy) {
		if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
			playSound(SoundEvents.PAINTING_BREAK);

			if (!(causedBy instanceof Player player && player.hasInfiniteMaterials())) {
				ItemStack stack = getPickResult();
				stack.set(DataComponents.CUSTOM_NAME, getCustomName());
				spawnAtLocation(level, stack);
			}
		}
	}

	/** With everything that is in it. */
	@Override
	public ItemStack getPickResult() {
		ItemStack stack = new ItemStack(getStyle().item());

		if (!contents().equals(FrameContents.EMPTY)) {
			stack.set(PictureFrames.CONTENTS, contents());
		}

		return stack;
	}

	@Override
	public void playPlacementSound() {
		playSound(SoundEvents.PAINTING_PLACE);
	}

	@Override
	public void snapTo(double x, double y, double z, float yRot, float xRot) {
		setPos(x, y, z);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.store("facing", Direction.LEGACY_ID_CODEC_2D, getDirection());
		super.addAdditionalSaveData(output);
		output.putString("style", getStyle().name());
		output.putBoolean("standing", isStanding());
		output.store("hung_at", BlockPos.CODEC, getHungAt());
		output.store("contents", FrameContents.CODEC, contents());
		output.storeNullable("owner", UUIDUtil.CODEC, owner);
		output.putString("owner_name", ownerName);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);

		if (pos == null) {
			pos = blockPosition();
		}

		hungAt = input.read("hung_at", BlockPos.CODEC).orElse(null);
		FrameContents contents = input.read("contents", FrameContents.CODEC).orElse(FrameContents.EMPTY);
		setSize(contents.size());
		setPhoto(contents.photo());
		entityData.set(STYLE, input.getStringOr("style", ""));
		entityData.set(STANDING, input.getBooleanOr("standing", false));
		setDirection(input.read("facing", Direction.LEGACY_ID_CODEC_2D).orElse(Direction.SOUTH));
		owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
		ownerName = input.getStringOr("owner_name", "");
	}
}
