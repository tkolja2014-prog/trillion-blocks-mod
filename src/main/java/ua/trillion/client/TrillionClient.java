package ua.trillion.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.nbt.NbtCompound;
import ua.trillion.Content;
import ua.trillion.Net;

public class TrillionClient implements ClientModInitializer {
    static NbtCompound data = new NbtCompound();
    private static int shakeTicks;
    private static float shakePower;
    private static float lastYaw;
    private static float lastPitch;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Content.WORKER, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.KEEPER, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.CENTIPEDE, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.BULLDOZER, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.CART, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.CRANE, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.UFO, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.BOMB, BlockyRenderer::new);
        EntityRendererRegistry.register(Content.FX, BlockyRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(Net.S2C.ID, (payload, context) ->
                context.client().execute(() -> receive(context.client(), payload.type(), payload.data())));
        HudRenderCallback.EVENT.register(Hud::render);
        ClientTickEvents.END_CLIENT_TICK.register(TrillionClient::tick);
    }

    private static void receive(MinecraftClient client, String type, NbtCompound n) {
        switch (type) {
            case "sync" -> {
                data = n;
                if (client.currentScreen instanceof ShopScreen shop) shop.update(n);
            }
            case "shop" -> {
                if (client.currentScreen instanceof ShopScreen shop) {
                    shop.reload(n);
                } else {
                    client.setScreen(new ShopScreen(n));
                }
            }
            case "crash" -> client.setScreen(new CrashScreen(n));
            case "income" -> Hud.income(n.getDouble("amount"));
            case "banner" -> Hud.banner(n.getString("key"));
            case "shake" -> {
                shakeTicks = Math.max(shakeTicks, n.getInt("ticks"));
                shakePower = n.getFloat("power");
            }
            default -> {
            }
        }
    }

    /** Camera shake: each tick undo the previous offset, then apply a new one, so aim does not drift. */
    private static void tick(MinecraftClient client) {
        Hud.tick();
        if (client.player == null) {
            shakeTicks = 0;
            lastYaw = lastPitch = 0;
            return;
        }
        if (client.isPaused()) return;
        client.player.setYaw(client.player.getYaw() - lastYaw);
        client.player.setPitch(client.player.getPitch() - lastPitch);
        lastYaw = lastPitch = 0;
        if (shakeTicks > 0) {
            shakeTicks--;
            lastYaw = (client.player.getRandom().nextFloat() - 0.5f) * shakePower * 2;
            lastPitch = (client.player.getRandom().nextFloat() - 0.5f) * shakePower * 2;
            if (Math.abs(client.player.getPitch() + lastPitch) > 90) lastPitch = 0;
            client.player.setYaw(client.player.getYaw() + lastYaw);
            client.player.setPitch(client.player.getPitch() + lastPitch);
        }
    }
}
