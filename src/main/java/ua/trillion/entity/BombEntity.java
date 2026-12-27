package ua.trillion.entity;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import ua.trillion.Content;
import ua.trillion.Economy;
import ua.trillion.Jobs;
import ua.trillion.Net;
import ua.trillion.Shop;

/** Thrown explosive sponge and cannon shot. */
public class BombEntity extends OwnedEntity {
    public static final int SPONGE = 0;
    public static final int SHOT = 1;

    private Vec3d flight = Vec3d.ZERO;
    private int payload = -1;
    private int life;
    private int soaking;
    private int absorbed;

    public BombEntity(EntityType<? extends BombEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
        setAiDisabled(true);
        noClip = true;
    }

    public void launch(Vec3d from, Vec3d velocity, int kind) {
        refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
        flight = velocity;
        setVariant(kind);
    }

    public void setPayload(int value) {
        payload = value;
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        ServerWorld world = (ServerWorld) getWorld();
        ServerPlayerEntity p = owner();
        if (p == null || ++life > 300) {
            discard();
            return;
        }
        BlockPos here = getBlockPos();
        if (getVariant() == SPONGE && (soaking > 0 || world.getFluidState(here).isIn(FluidTags.WATER))) {
            soak(world, p, here);
            return;
        }
        flight = flight.multiply(0.99).add(0, -0.05, 0);
        Vec3d next = getPos().add(flight);
        BlockPos nextPos = BlockPos.ofFloored(next);
        boolean hit = life > 2 && !world.getBlockState(nextPos).getCollisionShape(world, nextPos).isEmpty();
        setPosition(next);
        world.spawnParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 2, 0.1, 0.1, 0.1, 0);
        if (hit) explode(world, p, getVariant() == SHOT ? 5 : 2);
    }

    private void soak(ServerWorld world, ServerPlayerEntity p, BlockPos here) {
        soaking++;
        int r = Math.min(7, 1 + soaking / 8);
        setSize(r);
        if (soaking % 4 == 0) {
            for (BlockPos b : BlockPos.iterate(here.add(-r, -r, -r), here.add(r, r, r))) {
                if (world.getBlockState(b).isOf(Blocks.WATER)) {
                    world.setBlockState(b, Blocks.AIR.getDefaultState());
                    absorbed++;
                }
            }
            Shop.sound(p, Content.S_SUCK, 0.8f);
        }
        if (soaking >= 60) explode(world, p, 3 + Math.min(8, (int) Math.cbrt(absorbed)));
    }

    private void explode(ServerWorld world, ServerPlayerEntity p, int radius) {
        Jobs.sphere(p, world, getBlockPos(), radius);
        Economy.reward(p, absorbed * 3.0);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        Shop.sound(p, Content.S_BOOM, 1f);
        Net.shake(p, 12, radius / 4f);
        if (payload >= 0) Shop.worker(p, payload, getBlockPos().up());
        discard();
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    public boolean canHit() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void tickCramming() {
    }
}
