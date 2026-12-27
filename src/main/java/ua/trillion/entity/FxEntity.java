package ua.trillion.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.world.World;

/** Visual-only entity: the Kirshen piston and the giant ball around a player. */
public class FxEntity extends OwnedEntity {
    public static final int PISTON = 0;
    public static final int BALL = 1;
    private static final TrackedData<Integer> TARGET =
            DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private int life = 20;

    public FxEntity(EntityType<? extends FxEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
        setAiDisabled(true);
        noClip = true;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(TARGET, -1);
    }

    public void configure(int kind, int targetId, int ticks) {
        setVariant(kind);
        dataTracker.set(TARGET, targetId);
        life = ticks;
    }

    public Entity target() {
        return getWorld().getEntityById(dataTracker.get(TARGET));
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        Entity t = target();
        if (age > life || (getVariant() == BALL && (t == null || t.isRemoved()))) {
            discard();
        } else if (getVariant() == BALL) {
            setPosition(t.getPos());
        }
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
