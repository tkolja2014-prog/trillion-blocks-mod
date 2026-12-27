package ua.trillion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import ua.trillion.entity.BombEntity;
import ua.trillion.entity.FxEntity;
import ua.trillion.entity.OwnedEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

public final class Tools {
    private Tools() {}

    /** Shared right-click plumbing: the action runs on the server only. */
    public abstract static class Active extends Item {
        protected Active(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user instanceof ServerPlayerEntity p) act(p, stack);
            return TypedActionResult.success(stack, world.isClient);
        }

        protected abstract void act(ServerPlayerEntity p, ItemStack stack);
    }

    public static class Kirshen extends Active {
        public Kirshen(Settings s) {
            super(s);
        }

        @Override
        protected void act(ServerPlayerEntity p, ItemStack stack) {
            boolean charged = p.isSneaking();
            int half = charged ? 3 : 1;
            int length = charged ? 24 : 5;
            Direction dir = p.getHorizontalFacing();
            Direction side = dir.rotateYClockwise();
            BlockPos base = p.getBlockPos().offset(dir);
            Jobs.box(p, p.getServerWorld(), base.offset(side, -half),
                    base.offset(side, half).offset(dir, length - 1).up(half * 2));
            FxEntity fx = Content.FX.spawn(p.getServerWorld(), base, SpawnReason.EVENT);
            if (fx != null) {
                fx.configure(FxEntity.PISTON, p.getId(), 12);
                fx.setSize(length);
                fx.refreshPositionAndAngles(p.getX(), p.getY() + 0.5, p.getZ(), dir.asRotation(), 0);
            }
            Shop.sound(p, Content.S_PISTON, charged ? 0.6f : 1.2f);
            if (charged) Net.shake(p, 12, 1.2f);
            p.getItemCooldownManager().set(this, charged ? 200 : 8);
        }
    }

    public static class Sponge extends Active {
        public Sponge(Settings s) {
            super(s);
        }

        @Override
        protected void act(ServerPlayerEntity p, ItemStack stack) {
            BombEntity bomb = Content.BOMB.spawn(p.getServerWorld(), p.getBlockPos(), SpawnReason.EVENT);
            if (bomb == null) return;
            bomb.setOwner(p.getUuid());
            bomb.launch(p.getEyePos(), p.getRotationVec(1f).multiply(0.9), BombEntity.SPONGE);
            stack.decrementUnlessCreative(1, p);
            p.getItemCooldownManager().set(this, 20);
        }
    }

    public static class Sucker extends Item {
        public Sucker(Settings s) {
            super(s);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            user.setCurrentHand(hand);
            return TypedActionResult.consume(user.getStackInHand(hand));
        }

        @Override
        public int getMaxUseTime(ItemStack stack, LivingEntity user) {
            return 72000;
        }

        @Override
        public UseAction getUseAction(ItemStack stack) {
            return UseAction.BOW;
        }

        @Override
        public void usageTick(World world, LivingEntity user, ItemStack stack, int remaining) {
            if (!(user instanceof ServerPlayerEntity p) || remaining % 5 != 0) return;
            ServerWorld sw = p.getServerWorld();
            Vec3d eye = p.getEyePos();
            Vec3d look = p.getRotationVec(1f);
            BlockPos c = p.getBlockPos();
            Jobs.add(p, sw, BlockPos.iterate(c.add(-9, -9, -9), c.add(9, 9, 9)).iterator(), b -> {
                Vec3d to = Vec3d.ofCenter(b).subtract(eye);
                double len = to.length();
                return len > 1.5 && len < 9 && to.dotProduct(look) / len > 0.85;
            }, false, null);
            for (Entity e : sw.getOtherEntities(p, p.getBoundingBox().expand(10),
                    other -> other instanceof MobEntity || other instanceof ItemEntity)) {
                Vec3d to = e.getPos().subtract(eye);
                double len = to.length();
                if (len > 10 || to.dotProduct(look) / Math.max(len, 0.01) < 0.7) continue;
                if (e instanceof OwnedEntity && e.getType() != Content.CENTIPEDE) continue;
                e.setVelocity(to.normalize().multiply(-0.8));
                e.velocityModified = true;
                if (len < 3) {
                    if (e.getType() == Content.CENTIPEDE) {
                        e.damage(sw.getDamageSources().playerAttack(p), 100f);
                    } else {
                        e.discard();
                    }
                    Economy.reward(p, 25);
                }
            }
            for (int i = 1; i < 9; i++) {
                Vec3d at = eye.add(look.multiply(i));
                sw.spawnParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 3, i * 0.12, i * 0.12, i * 0.12, 0);
            }
            if (remaining % 10 == 0) Shop.sound(p, Content.S_SUCK, 1.4f);
        }
    }

    public static class Lucky extends Active {
        private static final Map<UUID, Long> ANOMALY = new HashMap<>();

        public Lucky(Settings s) {
            super(s);
        }

        @Override
        protected void act(ServerPlayerEntity p, ItemStack stack) {
            PlayerData d = Economy.data(p);
            ServerWorld w = p.getServerWorld();
            long now = w.getTime();
            double roll = p.getRandom().nextDouble();
            BlockPos ahead = p.getBlockPos().offset(p.getHorizontalFacing(), 8);
            if (ANOMALY.getOrDefault(p.getUuid(), 0L) > now) {
                if (roll < Config.get().anomalyResetChance) reset(p);
                else {
                    d.multiplier = Math.min(Config.get().maxMultiplier, Math.max(2, d.multiplier * 2));
                    ANOMALY.put(p.getUuid(), now + 60);
                    p.sendMessage(Text.translatable("message.trillion.anomaly", Num.fmt(d.multiplier)), true);
                    Shop.sound(p, Content.S_ANOMALY, (float) Math.min(2, 0.8 + Math.log(d.multiplier) / 14));
                }
            } else if (roll < 0.05) {
                reset(p);
            } else if (roll < 0.25) {
                ANOMALY.put(p.getUuid(), now + 60);
                d.multiplier = Math.min(Config.get().maxMultiplier, Math.max(2, d.multiplier * 2));
                p.sendMessage(Text.translatable("message.trillion.anomaly_start"), true);
                Shop.sound(p, Content.S_ANOMALY, 1f);
            } else if (roll < 0.35) {
                EntityType.CREEPER.spawn(w, ahead, SpawnReason.EVENT);
            } else if (roll < 0.50) {
                Shop.worker(p, 7, ahead);
            } else if (roll < 0.70) {
                Jobs.box(p, w, ahead.add(-6, -6, -6), ahead.add(6, 6, 6));
                Shop.sound(p, Content.S_BOOM, 0.8f);
                Net.shake(p, 10, 1f);
            } else {
                Jobs.sphere(p, w, ahead, 3);
                Shop.sound(p, Content.S_PISTON, 1.5f);
            }
            w.spawnParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 20, 1, 1, 1, 0.1);
            Economy.dirty(p);
            p.getItemCooldownManager().set(this, 6);
        }

        private static void reset(ServerPlayerEntity p) {
            Economy.data(p).multiplier = 1;
            ANOMALY.remove(p.getUuid());
            p.sendMessage(Text.translatable("message.trillion.anomaly_fail"), true);
            Shop.sound(p, Content.S_DENY, 0.5f);
        }
    }

    public static class Ball extends Active {
        public Ball(Settings s) {
            super(s);
        }

        @Override
        protected void act(ServerPlayerEntity p, ItemStack stack) {
            PlayerData d = Economy.data(p);
            d.ball = !d.ball;
            Shop.sound(p, Content.S_PISTON, 0.5f);
            Economy.dirty(p);
            p.getItemCooldownManager().set(this, 20);
        }
    }

    public static class Destroyer extends Active {
        public Destroyer(Settings s) {
            super(s);
        }

        @Override
        protected void act(ServerPlayerEntity p, ItemStack stack) {
            PlayerData d = Economy.data(p);
            if (d.worldDestroyerActive) return;
            if (!p.isSneaking()) {
                p.sendMessage(Text.translatable("message.trillion.destroyer_confirm"), true);
                return;
            }
            d.worldDestroyerActive = true;
            Economy.dirty(p);
            Jobs.add(p, p.getServerWorld(), new Wave(p.getServerWorld(), p.getBlockPos(),
                    Config.get().islandRadius, Config.get().destroyerRadius, p), pos -> true, true, () -> {
                d.worldDestroyerActive = false;
                Economy.dirty(p);
            });
            Shop.sound(p, Content.S_WAVE, 0.6f);
        }
    }

    /** Lazily walks square rings outward from the island, each column from top to bottom. */
    private static final class Wave implements Iterator<BlockPos> {
        private final ServerWorld world;
        private final BlockPos center;
        private final ServerPlayerEntity player;
        private final int max;
        private final int bottom;
        private final int top;
        private final BlockPos.Mutable pos = new BlockPos.Mutable();
        private int r;
        private int i;
        private int y;

        Wave(ServerWorld world, BlockPos center, int island, int max, ServerPlayerEntity player) {
            this.world = world;
            this.center = center.toImmutable();
            this.player = player;
            this.max = max;
            this.r = island + 1;
            this.bottom = world.getBottomY();
            this.top = Math.min(world.getTopY() - 1, center.getY() + 64);
            this.y = top;
        }

        @Override
        public boolean hasNext() {
            return r <= max;
        }

        @Override
        public BlockPos next() {
            if (!hasNext()) throw new NoSuchElementException();
            int side = r * 2;
            int edge = i / side;
            int step = i % side - r;
            int dx = edge == 0 ? step : edge == 1 ? r : edge == 2 ? -step : -r;
            int dz = edge == 0 ? -r : edge == 1 ? step : edge == 2 ? r : -step;
            pos.set(center.getX() + dx, y, center.getZ() + dz);
            if (--y < bottom) {
                y = top;
                if (++i >= side * 4) {
                    i = 0;
                    r++;
                    Net.shake(player, 8, 1.5f);
                    world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.getX() + r, center.getY() + 4,
                            center.getZ(), 1, 0, 0, 0, 0);
                    if (r % 4 == 0) Shop.sound(player, Content.S_WAVE, 0.8f);
                }
            }
            return pos;
        }
    }
}
