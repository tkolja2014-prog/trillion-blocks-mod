package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import ua.trillion.Economy;

public class CentipedeEntity extends OwnedEntity {
    public CentipedeEntity(EntityType<? extends CentipedeEntity> type, World world) {
        super(type, world);
        setInvulnerable(false);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new WanderAroundFarGoal(this, 0.8, 0.02f));
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        ServerPlayerEntity p = owner();
        if (p != null) {
            Economy.data(p).wormsKilled++;
            Economy.reward(p, 500);
        }
    }
}
