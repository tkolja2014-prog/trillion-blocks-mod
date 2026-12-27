package ua.trillion;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import ua.trillion.entity.*;

public final class Content {
    public static final AttachmentType<PlayerData> DATA = AttachmentRegistry.<PlayerData>builder()
            .persistent(PlayerData.CODEC)
            .copyOnDeath()
            .initializer(PlayerData::new)
            .buildAndRegister(TrillionMod.id("data"));

    public static final Block SHOP_BLOCK = Registry.register(Registries.BLOCK, TrillionMod.id("super_shop"),
            new ShopBlock(AbstractBlock.Settings.create().strength(3f).luminance(s -> 10)));
    public static final Item SHOP_ITEM = item("super_shop", new BlockItem(SHOP_BLOCK, new Item.Settings()));

    public static final Item KIRSHEN = item("kirshen", new Tools.Kirshen(single()));
    public static final Item SPONGE = item("sponge_bomb", new Tools.Sponge(new Item.Settings().maxCount(16)));
    public static final Item SUCKER = item("sucker", new Tools.Sucker(single()));
    public static final Item LUCKY = item("lucky_pickaxe", new Tools.Lucky(single()));
    public static final Item BALL_ITEM = item("giant_ball", new Tools.Ball(single()));
    public static final Item DESTROYER = item("world_destroyer", new Tools.Destroyer(single()));

    public static final SoundEvent S_PISTON = sound("piston");
    public static final SoundEvent S_BOOM = sound("boom");
    public static final SoundEvent S_BUY = sound("buy");
    public static final SoundEvent S_DENY = sound("deny");
    public static final SoundEvent S_SUCK = sound("suck");
    public static final SoundEvent S_ANOMALY = sound("anomaly");
    public static final SoundEvent S_WAVE = sound("wave");
    public static final SoundEvent S_SHOP = sound("shop_open");
    public static final SoundEvent S_UFO = sound("ufo");

    public static final EntityType<WorkerEntity> WORKER = entity("worker",
            EntityType.Builder.create(WorkerEntity::new, SpawnGroup.MISC).dimensions(0.7f, 1.1f));
    public static final EntityType<ShopkeeperEntity> KEEPER = entity("shopkeeper",
            EntityType.Builder.create(ShopkeeperEntity::new, SpawnGroup.MISC).dimensions(0.8f, 2.4f));
    public static final EntityType<CentipedeEntity> CENTIPEDE = entity("centipede",
            EntityType.Builder.create(CentipedeEntity::new, SpawnGroup.MISC).dimensions(1.2f, 0.6f));
    public static final EntityType<BulldozerEntity> BULLDOZER = entity("bulldozer",
            EntityType.Builder.create(BulldozerEntity::new, SpawnGroup.MISC).dimensions(3.0f, 2.0f));
    public static final EntityType<CartEntity> CART = entity("cannon_cart",
            EntityType.Builder.create(CartEntity::new, SpawnGroup.MISC).dimensions(1.8f, 1.4f));
    public static final EntityType<CraneEntity> CRANE = entity("giant_crane",
            EntityType.Builder.create(CraneEntity::new, SpawnGroup.MISC).dimensions(3.0f, 8.0f));
    public static final EntityType<UfoEntity> UFO = entity("ufo",
            EntityType.Builder.create(UfoEntity::new, SpawnGroup.MISC).dimensions(5.0f, 2.0f));
    public static final EntityType<BombEntity> BOMB = entity("bomb",
            EntityType.Builder.create(BombEntity::new, SpawnGroup.MISC).dimensions(0.6f, 0.6f));
    public static final EntityType<FxEntity> FX = entity("fx",
            EntityType.Builder.create(FxEntity::new, SpawnGroup.MISC).dimensions(0.5f, 0.5f));

    private Content() {}

    private static Item.Settings single() {
        return new Item.Settings().maxCount(1);
    }

    private static Item item(String name, Item item) {
        return Registry.register(Registries.ITEM, TrillionMod.id(name), item);
    }

    private static SoundEvent sound(String name) {
        return Registry.register(Registries.SOUND_EVENT, TrillionMod.id(name), SoundEvent.of(TrillionMod.id(name)));
    }

    private static <T extends net.minecraft.entity.Entity> EntityType<T> entity(String name, EntityType.Builder<T> b) {
        return Registry.register(Registries.ENTITY_TYPE, TrillionMod.id(name), b.maxTrackingRange(10).build(name));
    }

    public static void register() {
        for (EntityType<? extends OwnedEntity> type : java.util.List.<EntityType<? extends OwnedEntity>>of(
                WORKER, KEEPER, CENTIPEDE, BULLDOZER, CART, CRANE, UFO, BOMB, FX)) {
            FabricDefaultAttributeRegistry.register(type, OwnedEntity.createMobAttributes()
                    .add(EntityAttributes.GENERIC_MAX_HEALTH, type == CENTIPEDE ? 30 : 20)
                    .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
                    .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.2));
        }
        Registry.register(Registries.ITEM_GROUP, TrillionMod.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(KIRSHEN))
                .displayName(Text.translatable("itemGroup.trillion"))
                .entries((context, entries) -> {
                    for (Item i : new Item[]{SHOP_ITEM, KIRSHEN, SPONGE, SUCKER, LUCKY, BALL_ITEM, DESTROYER}) {
                        entries.add(i);
                    }
                })
                .build());
    }
}
