package ua.trillion;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Economy {
    private static final Map<UUID, Double> INCOME = new HashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();

    private Economy() {}

    public static PlayerData data(ServerPlayerEntity p) {
        return p.getAttachedOrCreate(Content.DATA);
    }

    public static void reward(ServerPlayerEntity p, double rawBlocks) {
        if (rawBlocks <= 0) return;
        PlayerData d = data(p);
        double gained = rawBlocks * d.multiplier;
        d.blocksMined += gained;
        d.money += gained * Config.get().moneyPerBlock;
        INCOME.merge(p.getUuid(), gained * Config.get().moneyPerBlock, Double::sum);
        dirty(p);
        if (!d.goalReached && d.blocksMined >= Config.get().goal) {
            d.goalReached = true;
            p.sendMessage(Text.translatable("message.trillion.goal"), false);
            p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundCategory.PLAYERS, 1f, 1f);
        }
    }

    public static void dirty(ServerPlayerEntity p) {
        DIRTY.add(p.getUuid());
    }

    public static void sync(ServerPlayerEntity p) {
        Net.send(p, "sync", data(p).toNbt());
    }

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % 5 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Double income = INCOME.remove(p.getUuid());
            if (income != null) {
                NbtCompound n = new NbtCompound();
                n.putDouble("amount", income);
                Net.send(p, "income", n);
            }
            if (DIRTY.remove(p.getUuid())) sync(p);
        }
    }
}
