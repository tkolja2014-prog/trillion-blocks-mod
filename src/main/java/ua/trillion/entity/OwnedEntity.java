package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

import java.util.UUID;

public class OwnedEntity extends PathAwareEntity {
    private static final TrackedData<Integer> VARIANT =
            DataTracker.registerData(OwnedEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> SIZE =
            DataTracker.registerData(OwnedEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private UUID ownerId;

    public OwnedEntity(EntityType<? extends OwnedEntity> type, World world) {
        super(type, world);
        setPersistent();
        setInvulnerable(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, 0);
        builder.add(SIZE, 0);
    }

    public int getVariant() {
        return dataTracker.get(VARIANT);
    }

    public void setVariant(int value) {
        dataTracker.set(VARIANT, value);
    }

    public int getSize() {
        return dataTracker.get(SIZE);
    }

    public void setSize(int value) {
        dataTracker.set(SIZE, value);
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public void setOwner(UUID id) {
        ownerId = id;
    }

    protected ServerPlayerEntity owner() {
        if (ownerId == null || !(getWorld() instanceof ServerWorld sw)) return null;
        ServerPlayerEntity p = sw.getServer().getPlayerManager().getPlayer(ownerId);
        return p != null && p.getServerWorld() == sw ? p : null;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (ownerId != null) nbt.putUuid("Owner", ownerId);
        nbt.putInt("Variant", getVariant());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Owner")) ownerId = nbt.getUuid("Owner");
        setVariant(nbt.getInt("Variant"));
    }
}
