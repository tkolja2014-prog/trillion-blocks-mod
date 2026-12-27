package ua.trillion;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TrillionMod implements ModInitializer {
    public static final String ID = "trillion";
    public static final Logger LOG = LoggerFactory.getLogger(ID);

    public static Identifier id(String path) {
        return Identifier.of(ID, path);
    }

    @Override
    public void onInitialize() {
        Content.register();
        Config.load();
        Net.register();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Jobs.tick(server);
            Shop.tick(server);
            Economy.tick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Jobs.clear();
            Shop.clear();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            PlayerData d = Economy.data(p);
            d.worldDestroyerActive = false;
            if (!d.starterGiven) {
                d.starterGiven = true;
                p.giveItemStack(new ItemStack(Content.KIRSHEN));
                p.giveItemStack(new ItemStack(Content.SHOP_BLOCK));
            }
            Economy.sync(p);
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity p && !p.isCreative()) Economy.reward(p, 1);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
                CommandManager.literal("trillion")
                        .then(CommandManager.literal("shop").executes(c -> {
                            Shop.open(c.getSource().getPlayerOrThrow());
                            return 1;
                        }))
                        .then(CommandManager.literal("npc").executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                            Shop.spawnKeeper(p.getServerWorld(), p.getBlockPos());
                            return 1;
                        }))
                        .then(CommandManager.literal("money").requires(s -> s.hasPermissionLevel(2))
                                .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0)).executes(c -> {
                                    ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                                    Economy.data(p).money = DoubleArgumentType.getDouble(c, "amount");
                                    Economy.sync(p);
                                    return 1;
                                })))
                        .then(CommandManager.literal("blocks").requires(s -> s.hasPermissionLevel(2))
                                .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg(0)).executes(c -> {
                                    ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                                    Economy.data(p).blocksMined = DoubleArgumentType.getDouble(c, "amount");
                                    Economy.sync(p);
                                    return 1;
                                })))
                        .then(CommandManager.literal("reset").requires(s -> s.hasPermissionLevel(2)).executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                            Shop.reset(p);
                            return 1;
                        }))));
    }
}
