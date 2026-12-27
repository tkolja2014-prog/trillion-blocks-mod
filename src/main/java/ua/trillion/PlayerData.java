package ua.trillion;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtCompound;

public final class PlayerData {
    public double blocksMined;
    public double money;
    public double multiplier = 1.0;
    public boolean shopUnlocked;
    public boolean shopLocked;
    public boolean discountBulldozer;
    public boolean worldDestroyerActive;
    public boolean shopLost;
    public boolean starterGiven;
    public boolean goalReached;
    public boolean ball;
    public double ballBlocks;
    /** 0 not started, 1 running, 2 finished. */
    public int airStage, wormStage, ufoStage;
    public int wormsKilled;
    public int noobLevel;
    public int molesBought;

    public static final Codec<PlayerData> CODEC = NbtCompound.CODEC.xmap(PlayerData::fromNbt, PlayerData::toNbt);

    public NbtCompound toNbt() {
        NbtCompound n = new NbtCompound();
        n.putDouble("blocksMined", blocksMined);
        n.putDouble("money", money);
        n.putDouble("multiplier", multiplier);
        n.putBoolean("shopUnlocked", shopUnlocked);
        n.putBoolean("shopLocked", shopLocked);
        n.putBoolean("discountBulldozer", discountBulldozer);
        n.putBoolean("worldDestroyerActive", worldDestroyerActive);
        n.putBoolean("shopLost", shopLost);
        n.putBoolean("starterGiven", starterGiven);
        n.putBoolean("goalReached", goalReached);
        n.putBoolean("ball", ball);
        n.putDouble("ballBlocks", ballBlocks);
        n.putInt("airStage", airStage);
        n.putInt("wormStage", wormStage);
        n.putInt("ufoStage", ufoStage);
        n.putInt("wormsKilled", wormsKilled);
        n.putInt("noobLevel", noobLevel);
        n.putInt("molesBought", molesBought);
        return n;
    }

    public static PlayerData fromNbt(NbtCompound n) {
        PlayerData d = new PlayerData();
        d.blocksMined = n.getDouble("blocksMined");
        d.money = n.getDouble("money");
        d.multiplier = n.contains("multiplier") ? n.getDouble("multiplier") : 1.0;
        d.shopUnlocked = n.getBoolean("shopUnlocked");
        d.shopLocked = n.getBoolean("shopLocked");
        d.discountBulldozer = n.getBoolean("discountBulldozer");
        d.worldDestroyerActive = n.getBoolean("worldDestroyerActive");
        d.shopLost = n.getBoolean("shopLost");
        d.starterGiven = n.getBoolean("starterGiven");
        d.goalReached = n.getBoolean("goalReached");
        d.ball = n.getBoolean("ball");
        d.ballBlocks = n.getDouble("ballBlocks");
        d.airStage = n.getInt("airStage");
        d.wormStage = n.getInt("wormStage");
        d.ufoStage = n.getInt("ufoStage");
        d.wormsKilled = n.getInt("wormsKilled");
        d.noobLevel = n.getInt("noobLevel");
        d.molesBought = n.getInt("molesBought");
        return d;
    }
}
