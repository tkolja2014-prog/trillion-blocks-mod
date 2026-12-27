package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import ua.trillion.Jobs;

public class BulldozerEntity extends OwnedEntity {
    public BulldozerEntity(EntityType<? extends BulldozerEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!getWorld().isClient) player.startRiding(this);
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof PlayerEntity p ? p : null;
    }

    @Override
    protected void tickControlled(PlayerEntity player, Vec3d input) {
        super.tickControlled(player, input);
        float yaw = getYaw() - player.sidewaysSpeed * 5f;
        setRotation(yaw, 0);
        prevYaw = bodyYaw = headYaw = yaw;
    }

    /** W/S drives; under water the camera pitch also dives and surfaces. */
    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity player, Vec3d input) {
        double y = isTouchingWater() ? -player.getPitch() / 90.0 * player.forwardSpeed : 0;
        return new Vec3d(0, y, player.forwardSpeed);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity player) {
        return 0.25f;
    }

    @Override
    public void travel(Vec3d input) {
        if (getControllingPassenger() != null && isTouchingWater() && isLogicalSideForUpdatingMovement()) {
            updateVelocity(0.12f, input);
            move(MovementType.SELF, getVelocity());
            setVelocity(getVelocity().multiply(0.8));
        } else {
            super.travel(input);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || age % 2 != 0) return;
        if (!(getControllingPassenger() instanceof ServerPlayerEntity p)) return;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 60, 0, false, false));
        Vec3d ahead = getPos().add(Vec3d.fromPolar(0, getYaw()).multiply(3));
        BlockPos c = BlockPos.ofFloored(ahead);
        int down = p.getPitch() > 40 ? -2 : 0;
        ServerWorld world = (ServerWorld) getWorld();
        Jobs.box(p, world, c.add(-2, down, -2), c.add(2, 3, 2));
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2.5, getZ(), 2, 0.2, 0.1, 0.2, 0.02);
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
