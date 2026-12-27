package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import ua.trillion.Economy;
import ua.trillion.Jobs;

/** Variants: 0 mole, 1 pink-helmet mole, 2 kid mole, 3 grandparent mole, 4 noob, 5 pro, 6 cheater, 7 temporary noob. */
public class WorkerEntity extends OwnedEntity {
    private static final int[] INTERVAL = {40, 30, 50, 60, 30, 20, 10, 20};
    private static final int[] REACH = {1, 1, 0, 2, 1, 2, 5, 1};
    private static final double[] PASSIVE = {2, 3, 1, 8, 15, 150, 5000, 10};
    private int life;

    public WorkerEntity(EntityType<? extends WorkerEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new WanderAroundFarGoal(this, 0.9));
        goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 6f));
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        int v = Math.max(0, Math.min(7, getVariant()));
        if (v == 7 && ++life > 600) {
            discard();
            return;
        }
        ServerPlayerEntity p = owner();
        if (p == null || age % INTERVAL[v] != 0) return;
        if (squaredDistanceTo(p) > 24 * 24 && p.isOnGround()) requestTeleport(p.getX(), p.getY(), p.getZ());
        ServerWorld world = (ServerWorld) getWorld();
        int reach = REACH[v];
        Direction dir = getHorizontalFacing();
        Direction side = dir.rotateYClockwise();
        BlockPos base = getBlockPos().offset(dir);
        Jobs.box(p, world, base.offset(side, -reach),
                base.offset(side, reach).offset(dir, reach).up(Math.max(1, reach)));
        Economy.reward(p, PASSIVE[v]);
        swingHand(net.minecraft.util.Hand.MAIN_HAND);
        world.spawnParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 6, 0.4, 0.3, 0.4, 0.1);
    }
}
