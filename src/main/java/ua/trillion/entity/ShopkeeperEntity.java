package ua.trillion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import ua.trillion.Shop;

public class ShopkeeperEntity extends OwnedEntity {
    public ShopkeeperEntity(EntityType<? extends ShopkeeperEntity> type, World world) {
        super(type, world);
        setCustomName(Text.translatable("entity.trillion.shopkeeper"));
        setCustomNameVisible(true);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 10f));
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (player instanceof ServerPlayerEntity p) Shop.open(p);
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
