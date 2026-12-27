package ua.trillion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import ua.trillion.entity.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Shop {
    public enum Good {
        KIRSHEN(0), MOLE(100), SPONGE(500), NOOB(1500), SUCKER(2500), CART(5000), PRO(15000),
        BULLDOZER(50000), LUCKY(100000), BALL(350000), CHEATER(500000), CRANE(1_000_000),
        ALIENS(10_000_000), DESTROYER(100_000_000);

        public final double defaultPrice;

        Good(double price) {
            this.defaultPrice = price;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final Map<UUID, FxEntity> BALLS = new HashMap<>();
    private static final Map<UUID, BlockPos> BALL_POS = new HashMap<>();
    private static final Map<UUID, Integer> NO_WORMS = new HashMap<>();

    private Shop() {}

    public static void clear() {
        BALLS.clear();
        BALL_POS.clear();
        NO_WORMS.clear();
    }

    public static double price(PlayerData d, Good g) {
        if (g == Good.BULLDOZER && d.discountBulldozer) return Config.get().discountBulldozerPrice;
        return Config.get().prices.getOrDefault(g.id(), g.defaultPrice);
    }

    public static void sound(ServerPlayerEntity p, SoundEvent s, float pitch) {
        p.getServerWorld().playSound(null, p.getBlockPos(), s, SoundCategory.PLAYERS, 1f, pitch);
    }

    public static void spawnKeeper(ServerWorld world, BlockPos pos) {
        if (world.getEntitiesByClass(ShopkeeperEntity.class, new Box(pos).expand(16), e -> true).isEmpty()) {
            Content.KEEPER.spawn(world, pos, SpawnReason.EVENT);
        }
    }

    private static <T extends OwnedEntity> T spawn(ServerPlayerEntity p, EntityType<T> type, BlockPos pos) {
        T e = type.spawn(p.getServerWorld(), pos, SpawnReason.EVENT);
        if (e != null) {
            e.setOwner(p.getUuid());
            p.getServerWorld().spawnParticles(ParticleTypes.POOF, e.getX(), e.getY() + 1, e.getZ(),
                    30, 1, 1, 1, 0.05);
        }
        return e;
    }

    public static void open(ServerPlayerEntity p) {
        PlayerData d = Economy.data(p);
        if (d.shopLost) {
            p.sendMessage(Text.translatable("message.trillion.shop_lost"), false);
            return;
        }
        NbtCompound n = d.toNbt();
        n.putBoolean("firstOpen", !d.shopUnlocked);
        NbtCompound prices = new NbtCompound();
        for (Good g : Good.values()) prices.putDouble(g.id(), price(d, g));
        n.put("prices", prices);
        n.putDouble("airPrice", Config.get().airPrice);
        n.putDouble("ufoPrice", Config.get().ufoRescuePrice);
        d.shopUnlocked = true;
        sound(p, Content.S_SHOP, 1f);
        Net.send(p, d.ufoStage == 1 ? "crash" : "shop", n);
    }

    public static void handle(ServerPlayerEntity p, String action) {
        PlayerData d = Economy.data(p);
        if (d.shopLost) return;
        if (action.equals("air")) {
            if (d.airStage == 1 && pay(p, Config.get().airPrice)) {
                d.airStage = 2;
                d.shopLocked = false;
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 6000));
                open(p);
            }
        } else if (action.equals("ufo_save")) {
            if (d.ufoStage == 1 && pay(p, Config.get().ufoRescuePrice)) rescue(p);
        } else if (action.equals("ufo_lose")) {
            if (d.ufoStage == 1) {
                d.ufoStage = 2;
                d.shopLost = true;
                sound(p, Content.S_BOOM, 0.5f);
                Net.shake(p, 40, 2f);
                p.sendMessage(Text.translatable("message.trillion.shop_lost"), false);
            }
        } else if (action.startsWith("buy:") && !d.shopLocked && d.ufoStage != 1) {
            for (Good g : Good.values()) {
                if (g.id().equals(action.substring(4))) buy(p, g);
            }
        }
        Economy.sync(p);
    }

    private static boolean pay(ServerPlayerEntity p, double cost) {
        PlayerData d = Economy.data(p);
        if (d.money < cost) {
            sound(p, Content.S_DENY, 1f);
            p.sendMessage(Text.translatable("message.trillion.no_money", Num.fmt(cost)), true);
            return false;
        }
        d.money -= cost;
        sound(p, Content.S_BUY, 1.2f);
        return true;
    }

    private static void buy(ServerPlayerEntity p, Good g) {
        PlayerData d = Economy.data(p);
        int required = g == Good.NOOB ? 0 : g == Good.PRO ? 1 : g == Good.CHEATER ? 2 : -1;
        if (required >= 0 && d.noobLevel != required) {
            p.sendMessage(Text.translatable("message.trillion.worker_order"), true);
            sound(p, Content.S_DENY, 1f);
            return;
        }
        if (!pay(p, price(d, g))) return;
        BlockPos near = p.getBlockPos().offset(p.getHorizontalFacing(), 4);
        switch (g) {
            case KIRSHEN -> give(p, Content.KIRSHEN);
            case SPONGE -> give(p, Content.SPONGE);
            case SUCKER -> give(p, Content.SUCKER);
            case LUCKY -> give(p, Content.LUCKY);
            case BALL -> give(p, Content.BALL_ITEM);
            case DESTROYER -> give(p, Content.DESTROYER);
            case MOLE -> {
                // Purchases cycle through the family: basic, pink-helmet pair, kid, grandparent.
                int kind = d.molesBought++ % 4;
                for (int i = 0; i < (kind == 1 ? 2 : 1); i++) worker(p, kind, near.add(i, 0, 0));
            }
            case NOOB, PRO, CHEATER -> {
                d.noobLevel++;
                WorkerEntity w = null;
                for (WorkerEntity found : p.getServerWorld().getEntitiesByClass(WorkerEntity.class,
                        p.getBoundingBox().expand(64),
                        e -> p.getUuid().equals(e.getOwnerId()) && e.getVariant() >= 4 && e.getVariant() <= 6)) {
                    w = found;
                }
                if (w != null) w.setVariant(3 + d.noobLevel);
                else worker(p, 3 + d.noobLevel, near);
            }
            case CART -> spawn(p, Content.CART, near);
            case BULLDOZER -> spawn(p, Content.BULLDOZER, near);
            case CRANE -> spawn(p, Content.CRANE, near.offset(p.getHorizontalFacing(), 2));
            case ALIENS -> {
                spawn(p, Content.UFO, p.getBlockPos().up(18));
                sound(p, Content.S_UFO, 1f);
            }
        }
    }

    public static void worker(ServerPlayerEntity p, int variant, BlockPos pos) {
        WorkerEntity w = spawn(p, Content.WORKER, pos);
        if (w != null) w.setVariant(variant);
    }

    private static void give(ServerPlayerEntity p, Item item) {
        ItemStack stack = new ItemStack(item);
        if (!p.giveItemStack(stack)) p.dropItem(stack, false);
    }

    private static void rescue(ServerPlayerEntity p) {
        PlayerData d = Economy.data(p);
        d.ufoStage = 2;
        d.money = Config.get().ufoStartCapital;
        d.multiplier = 1;
        d.ball = false;
        d.ballBlocks = 0;
        for (int i = 0; i < p.getInventory().size(); i++) {
            Item item = p.getInventory().getStack(i).getItem();
            if (item == Content.BALL_ITEM || item == Content.LUCKY || item == Content.DESTROYER) {
                p.getInventory().removeStack(i);
            }
        }
        p.getServerWorld().getEntitiesByClass(CraneEntity.class, p.getBoundingBox().expand(256),
                e -> p.getUuid().equals(e.getOwnerId())).forEach(Entity::discard);
        sound(p, Content.S_UFO, 1.5f);
        Net.shake(p, 30, 1.5f);
        p.sendMessage(Text.translatable("message.trillion.rescued"), false);
    }

    public static void reset(ServerPlayerEntity p) {
        p.setAttached(Content.DATA, new PlayerData());
        Economy.data(p).starterGiven = true;
        Economy.sync(p);
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            tickBall(p);
            if (server.getTicks() % 20 == 0) tickEvents(p);
        }
    }

    private static void banner(ServerPlayerEntity p, String key) {
        NbtCompound n = new NbtCompound();
        n.putString("key", key);
        Net.send(p, "banner", n);
        sound(p, Content.S_DENY, 0.6f);
        Net.shake(p, 15, 1f);
    }

    private static void tickEvents(ServerPlayerEntity p) {
        PlayerData d = Economy.data(p);
        Config c = Config.get();
        if (d.shopLost) return;
        if (d.airStage == 0 && d.shopUnlocked && d.blocksMined >= c.airTriggerBlocks) {
            d.airStage = 1;
            d.shopLocked = true;
            banner(p, "event.trillion.air");
            Economy.dirty(p);
        }
        if (d.wormStage == 0 && d.airStage == 2 && d.blocksMined >= c.wormTriggerBlocks) {
            d.wormStage = 1;
            d.wormsKilled = 0;
            spawnWorms(p, c.wormCount);
            banner(p, "event.trillion.worms");
            Economy.dirty(p);
        } else if (d.wormStage == 1) {
            if (d.wormsKilled >= c.wormCount) {
                d.wormStage = 2;
                d.discountBulldozer = true;
                banner(p, "event.trillion.discount");
                Economy.dirty(p);
            } else if (p.getServerWorld().getEntitiesByClass(CentipedeEntity.class,
                    p.getBoundingBox().expand(64), e -> p.getUuid().equals(e.getOwnerId())).isEmpty()) {
                if (NO_WORMS.merge(p.getUuid(), 1, Integer::sum) >= 15) {
                    NO_WORMS.remove(p.getUuid());
                    spawnWorms(p, c.wormCount - d.wormsKilled);
                }
            }
        }
        if (d.ufoStage == 0 && d.wormStage == 2 && d.blocksMined >= c.ufoTriggerBlocks) {
            d.ufoStage = 1;
            banner(p, "event.trillion.crash");
            open(p);
            Economy.dirty(p);
        }
    }

    private static void spawnWorms(ServerPlayerEntity p, int count) {
        for (int i = 0; i < count; i++) {
            BlockPos at = p.getBlockPos().add(p.getRandom().nextBetween(-8, 8), 0, p.getRandom().nextBetween(-8, 8));
            at = p.getServerWorld().getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at);
            spawn(p, Content.CENTIPEDE, at);
        }
    }

    private static void tickBall(ServerPlayerEntity p) {
        PlayerData d = Economy.data(p);
        EntityAttributeInstance scale = p.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
        FxEntity ball = BALLS.get(p.getUuid());
        if (!d.ball) {
            if (ball != null) {
                ball.discard();
                BALLS.remove(p.getUuid());
                BALL_POS.remove(p.getUuid());
                if (scale != null) scale.setBaseValue(1);
                p.removeStatusEffect(StatusEffects.INVISIBILITY);
                p.removeStatusEffect(StatusEffects.RESISTANCE);
            }
            return;
        }
        int radius = Math.min(Config.get().ballMaxRadius, 2 + (int) Math.cbrt(d.ballBlocks / 200));
        if (ball == null || ball.isRemoved() || ball.getWorld() != p.getWorld()) {
            if (ball != null) ball.discard();
            ball = spawn(p, Content.FX, p.getBlockPos());
            if (ball == null) return;
            ball.configure(FxEntity.BALL, p.getId(), Integer.MAX_VALUE);
            BALLS.put(p.getUuid(), ball);
        }
        ball.setSize(radius);
        if (scale != null) scale.setBaseValue(1 + radius * 0.4);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40, 0, false, false));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 4, false, false));
        BlockPos pos = p.getBlockPos();
        if (!pos.equals(BALL_POS.get(p.getUuid()))) {
            BALL_POS.put(p.getUuid(), pos);
            ServerWorld world = p.getServerWorld();
            // Only carve at foot level and above, so the ball keeps its floor.
            Jobs.add(p, world, BlockPos.iterate(pos.add(-radius, 0, -radius), pos.add(radius, radius * 2, radius))
                            .iterator(), b -> {
                        int dx = b.getX() - pos.getX();
                        int dz = b.getZ() - pos.getZ();
                        int dy = Math.max(0, b.getY() - pos.getY() - radius);
                        return dx * dx + dy * dy + dz * dz <= radius * radius;
                    }, false, null);
            d.ballBlocks += radius * radius;
        }
    }
}
