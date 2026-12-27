package ua.trillion.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import ua.trillion.Config;
import ua.trillion.Num;

import java.util.ArrayList;
import java.util.List;

public final class Hud {
    private static final class Popup {
        final double amount;
        int age;

        Popup(double amount) {
            this.amount = amount;
        }
    }

    private static final List<Popup> POPUPS = new ArrayList<>();
    private static String bannerKey;
    private static int bannerTicks;

    private Hud() {}

    static void income(double amount) {
        POPUPS.add(new Popup(amount));
        if (POPUPS.size() > 6) POPUPS.remove(0);
    }

    static void banner(String key) {
        bannerKey = key;
        bannerTicks = 160;
    }

    static void tick() {
        POPUPS.removeIf(p -> ++p.age > 30);
        if (bannerTicks > 0) bannerTicks--;
    }

    static void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || TrillionClient.data.isEmpty()) return;
        TextRenderer font = mc.textRenderer;
        double blocks = TrillionClient.data.getDouble("blocksMined");
        double money = TrillionClient.data.getDouble("money");
        double mult = TrillionClient.data.getDouble("multiplier");
        double goal = Config.get().goal;

        ctx.fill(4, 4, 184, 52, 0x90000000);
        ctx.drawTextWithShadow(font, Text.translatable("hud.trillion.blocks", Num.fmt(blocks), Num.fmt(goal)),
                8, 8, 0xFFFFFFFF);
        ctx.fill(8, 19, 180, 23, 0xFF333333);
        ctx.fill(8, 19, 8 + (int) (172 * Math.min(1, blocks / goal)), 23, 0xFF55FF55);
        ctx.drawTextWithShadow(font, "$" + Num.fmt(money), 8, 27, 0xFFFFD700);
        int color = 0xFFAAAAAA;
        if (mult > 1) {
            color = (System.currentTimeMillis() / 250) % 2 == 0 ? 0xFFFF55FF : 0xFFFFFF55;
            ctx.fill(6, 37, 182, 50, 0x60AA00AA);
        }
        ctx.drawTextWithShadow(font, Text.translatable("hud.trillion.multiplier", Num.fmt(mult)), 8, 40, color);

        for (Popup p : POPUPS) {
            ctx.drawTextWithShadow(font, "+$" + Num.fmt(p.amount), 100, 56 - p.age, 0xFF55FF55);
        }
        String event = bannerTicks > 0 ? bannerKey
                : TrillionClient.data.getBoolean("worldDestroyerActive") ? "event.trillion.destroyer"
                : TrillionClient.data.getInt("airStage") == 1 ? "event.trillion.air"
                : TrillionClient.data.getInt("wormStage") == 1 ? "event.trillion.worms"
                : TrillionClient.data.getInt("ufoStage") == 1 ? "event.trillion.crash" : null;
        if (event != null) {
            int w = ctx.getScaledWindowWidth();
            ctx.fill(0, 62, w, 78, 0xB0AA0000);
            ctx.drawCenteredTextWithShadow(font, Text.translatable(event), w / 2, 66, 0xFFFFFFFF);
        }
    }
}
