package ua.trillion;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Predicate;

/** All mass block removal goes through this queue, so no tool can freeze a tick. */
public final class Jobs {
    private record Job(ServerWorld world, UUID owner, Iterator<BlockPos> positions,
                       Predicate<BlockPos> filter, boolean fluids, Runnable done) {}

    private static final Deque<Job> QUEUE = new ArrayDeque<>();

    private Jobs() {}

    public static void add(ServerPlayerEntity p, ServerWorld world, Iterator<BlockPos> positions,
                           Predicate<BlockPos> filter, boolean fluids, Runnable done) {
        QUEUE.add(new Job(world, p.getUuid(), positions, filter, fluids, done));
    }

    public static void box(ServerPlayerEntity p, ServerWorld world, BlockPos a, BlockPos b) {
        add(p, world, BlockPos.iterate(a, b).iterator(), pos -> true, false, null);
    }

    public static void sphere(ServerPlayerEntity p, ServerWorld world, BlockPos c, int r) {
        BlockPos center = c.toImmutable();
        add(p, world, BlockPos.iterate(center.add(-r, -r, -r), center.add(r, r, r)).iterator(),
                pos -> pos.getSquaredDistance(center) <= r * r + 0.5, false, null);
    }

    public static void clear() {
        QUEUE.clear();
    }

    public static void tick(MinecraftServer server) {
        int budget = Config.get().blocksPerTick;
        int scan = Config.get().scanPerTick;
        int rounds = QUEUE.size();
        while (rounds-- > 0 && budget > 0 && scan > 0) {
            Job job = QUEUE.poll();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(job.owner());
            if (p == null) continue;
            int broken = 0;
            while (job.positions().hasNext() && budget > 0 && scan > 0) {
                BlockPos pos = job.positions().next();
                scan--;
                if (!job.filter().test(pos) || !breakable(job.world(), pos, job.fluids())) continue;
                BlockState old = job.world().getBlockState(pos);
                job.world().setBlockState(pos, Blocks.AIR.getDefaultState(),
                        Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                if (broken % 64 == 0 && !old.isAir()) {
                    job.world().spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, old),
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.1);
                }
                broken++;
                budget--;
            }
            Economy.reward(p, broken);
            if (job.positions().hasNext()) QUEUE.add(job);
            else if (job.done() != null) job.done().run();
        }
    }

    private static boolean breakable(ServerWorld world, BlockPos pos, boolean fluids) {
        if (world.isOutOfHeightLimit(pos) || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return false;
        BlockState s = world.getBlockState(pos);
        if (s.isAir() || s.hasBlockEntity() || s.isOf(Content.SHOP_BLOCK)) return false;
        if (!s.getFluidState().isEmpty()) return fluids;
        return s.getHardness(world, pos) >= 0;
    }
}
