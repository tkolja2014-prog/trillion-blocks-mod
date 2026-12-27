package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import ua.trillion.Content;
import ua.trillion.Jobs;
import ua.trillion.Net;
import ua.trillion.Shop;

public class CraneEntity extends OwnedEntity {
    public CraneEntity(EntityType<? extends CraneEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!getWorld().isClient && getSize() == 0) {
            setYaw(player.getYaw());
            bodyYaw = headYaw = player.getYaw();
            setSize(96);
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || getSize() <= 0) return;
        setSize(getSize() - 1);
        ServerPlayerEntity p = owner();
        if (p == null || getSize() % 8 != 0) return;
        ServerWorld world = (ServerWorld) getWorld();
        int strike = 12 - getSize() / 8;
        Vec3d at = getPos().add(Vec3d.fromPolar(0, getYaw()).multiply(6 + strike * 3));
        BlockPos target = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, BlockPos.ofFloored(at)).down(3);
        Jobs.sphere(p, world, target, 5);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, target.getY() + 3, at.z, 1, 0, 0, 0, 0);
        Shop.sound(p, Content.S_BOOM, 0.7f);
        Net.shake(p, 8, 1.5f);
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
