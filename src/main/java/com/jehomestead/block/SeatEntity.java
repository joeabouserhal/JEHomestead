package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Players can only sit on entities, so an invisible one is on the chair while somebody sits there. */
public class SeatEntity extends Entity {
	/** As far as players can turn their heads in a boat. */
	private static final float MAX_TURN = 105;
	private static final double SEAT = 0.5;
	private static final double CUSHION = 1.5 / 16;

	public SeatEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** @return false if the chair is taken */
	static boolean sit(ServerLevel level, BlockPos pos, BlockState state, Player player) {
		if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
			return false;
		}

		SeatEntity seat = new SeatEntity(ModBlocks.SEAT, level);
		float facing = state.getValue(ChairBlock.FACING).toYRot();
		seat.snapTo(pos.getX() + 0.5, pos.getY() + SEAT + (state.getValue(ChairBlock.CUSHION) == Cushion.NONE ? 0 : CUSHION), pos.getZ() + 0.5, facing, 0);
		level.addFreshEntity(seat);

		if (!player.startRiding(seat)) {
			seat.discard();
			return false;
		}

		return true;
	}

	@Override
	public void tick() {
		if (!level().isClientSide() && (getPassengers().isEmpty() || !(level().getBlockState(blockPosition()).getBlock() instanceof ChairBlock))) {
			discard();
		}
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		super.positionRider(passenger, move);
		clampRotation(passenger);
	}

	@Override
	public void onPassengerTurned(Entity passenger) {
		passenger.yRotO += clampRotation(passenger);
	}

	/** Keeps the body straight on the chair, like in a boat. */
	private float clampRotation(Entity passenger) {
		passenger.setYBodyRot(getYRot());
		float turned = Mth.wrapDegrees(passenger.getYRot() - getYRot());
		float correction = Math.clamp(turned, -MAX_TURN, MAX_TURN) - turned;
		passenger.setYRot(passenger.getYRot() + correction);
		return correction;
	}

	/** In front of the chair, or beside or behind it when there is a table. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		Direction facing = Direction.fromYRot(getYRot());

		for (Direction side : new Direction[] {facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()}) {
			for (BlockPos pos : new BlockPos[] {blockPosition().relative(side), blockPosition().relative(side).below()}) {
				double floor = level().getBlockFloorHeight(pos);
				Vec3 target = Vec3.upFromBottomCenterOf(pos, floor);

				if (DismountHelper.isBlockFloorValid(floor) && DismountHelper.canDismountTo(level(), target, passenger, Pose.STANDING)) {
					return target;
				}
			}
		}

		// On top of the chair's back, where there is always room if somebody could sit there.
		return Vec3.upFromBottomCenterOf(blockPosition(), 1);
	}

	/** Looks ahead, because players usually sit down while looking at the back. */
	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		passenger.setYRot(getYRot());
		passenger.yRotO = getYRot();
		passenger.setYHeadRot(getYRot());
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
	}

	@Override
	public PushReaction getPistonPushReaction() {
		return PushReaction.IGNORE_ENTITY;
	}

	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
