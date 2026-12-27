package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import ua.trillion.Content;
import ua.trillion.Economy;
import ua.trillion.Jobs;
import ua.trillion.Shop;

public class UfoEntity extends OwnedEntity {
    private int life;

    public UfoEntity(EntityType<? extends UfoEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
        setAiDisabled(true);
        noClip = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        if (++life > 2400) {
            discard();
            return;
        }
        ServerPlayerEntity p = owner();
        if (p == null) return;
        Vec3d goal = p.getPos().add(Math.cos(life / 40.0) * 14, 18, Math.sin(life / 40.0) * 14);
        setPosition(getPos().lerp(goal, 0.08));
        if (life % 10 != 0) return;
        ServerWorld world = (ServerWorld) getWorld();
        BlockPos ground = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, getBlockPos()).down();
        Jobs.add(p, world, BlockPos.iterate(ground.add(-5, -10, -5), ground.add(5, 0, 5)).iterator(), b -> {
            int dx = b.getX() - ground.getX();
            int dz = b.getZ() - ground.getZ();
            return dx * dx + dz * dz <= 25;
        }, false, null);
        Economy.reward(p, 250_000);
        for (double y = ground.getY(); y < getY(); y += 1) {
            world.spawnParticles(ParticleTypes.END_ROD, getX(), y, getZ(), 2, 0.6, 0.2, 0.6, 0.01);
        }
        if (life % 40 == 0) Shop.sound(p, Content.S_UFO, 1.2f);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Life", life);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        life = nbt.getInt("Life");
    }
}
