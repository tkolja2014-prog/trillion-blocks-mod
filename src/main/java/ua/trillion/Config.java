package ua.trillion;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Values live in config/trillion.json; missing entries keep these defaults. */
public final class Config {
    public double goal = 1e12;
    public double moneyPerBlock = 1.0;
    public int blocksPerTick = 2000;
    public int scanPerTick = 40000;
    public double airTriggerBlocks = 60000;
    public double airPrice = 20000;
    public double wormTriggerBlocks = 150000;
    public int wormCount = 8;
    public double ufoTriggerBlocks = 500_000_000;
    public double ufoRescuePrice = 100_000_000;
    public double ufoStartCapital = 400_000;
    public double maxMultiplier = 1_048_576;
    public double anomalyResetChance = 0.06;
    public int destroyerRadius = 96;
    public int islandRadius = 6;
    public int ballMaxRadius = 12;
    public double discountBulldozerPrice = 25000;
    public Map<String, Double> prices = new LinkedHashMap<>();

    private static Config instance = new Config();

    public static Config get() {
        return instance;
    }

    public static void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("trillion.json");
        try {
            if (Files.exists(file)) {
                Config read = gson.fromJson(Files.readString(file), Config.class);
                if (read != null) instance = read;
            }
            if (instance.prices == null) instance.prices = new LinkedHashMap<>();
            for (Shop.Good good : Shop.Good.values()) {
                instance.prices.putIfAbsent(good.id(), good.defaultPrice);
            }
            Files.writeString(file, gson.toJson(instance));
        } catch (IOException | RuntimeException e) {
            TrillionMod.LOG.error("Could not load trillion.json, using defaults", e);
            for (Shop.Good good : Shop.Good.values()) {
                instance.prices.putIfAbsent(good.id(), good.defaultPrice);
            }
        }
    }
}
