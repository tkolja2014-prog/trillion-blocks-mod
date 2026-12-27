package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import ua.trillion.Content;
import ua.trillion.Net;
import ua.trillion.Shop;

import java.util.Arrays;

public class CartEntity extends OwnedEntity {
    /** Each entry is a worker variant, or -1 for any other living mob. */
    private int[] ammo = new int[0];

    public CartEntity(EntityType<? extends CartEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!(player instanceof ServerPlayerEntity p)) return ActionResult.success(true);
        if (p.isSneaking()) {
            load(p);
        } else if (ammo.length == 0) {
            p.sendMessage(Text.translatable("message.trillion.cart_empty"), true);
        } else {
            BombEntity shot = Content.BOMB.spawn((ServerWorld) getWorld(), getBlockPos(), SpawnReason.EVENT);
            if (shot != null) {
                shot.setOwner(p.getUuid());
                shot.launch(getPos().add(0, 2, 0), p.getRotationVec(1f).multiply(1.5).add(0, 0.35, 0), BombEntity.SHOT);
                shot.setPayload(ammo[ammo.length - 1]);
                ammo = Arrays.copyOf(ammo, ammo.length - 1);
                setSize(ammo.length);
                setYaw(p.getYaw());
                bodyYaw = headYaw = p.getYaw();
                Shop.sound(p, Content.S_BOOM, 1.4f);
                Net.shake(p, 6, 1f);
            }
        }
        return ActionResult.SUCCESS;
    }

    private void load(ServerPlayerEntity p) {
        for (MobEntity mob : getWorld().getEntitiesByClass(MobEntity.class, getBoundingBox().expand(6),
                m -> !(m instanceof OwnedEntity) || (m instanceof WorkerEntity w && p.getUuid().equals(w.getOwnerId())))) {
            if (ammo.length >= 16) break;
            ammo = Arrays.copyOf(ammo, ammo.length + 1);
            ammo[ammo.length - 1] = mob instanceof WorkerEntity w ? w.getVariant() : -1;
            mob.discard();
        }
        setSize(ammo.length);
        p.sendMessage(Text.translatable("message.trillion.cart_loaded", ammo.length), true);
        Shop.sound(p, Content.S_PISTON, 0.8f);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putIntArray("Ammo", ammo);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        ammo = nbt.getIntArray("Ammo");
        setSize(ammo.length);
    }
}
