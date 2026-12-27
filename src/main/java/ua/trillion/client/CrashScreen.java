package ua.trillion.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import ua.trillion.Net;
import ua.trillion.Num;

public class CrashScreen extends Screen {
    private final NbtCompound data;

    CrashScreen(NbtCompound data) {
        super(Text.translatable("crash.trillion.title"));
        this.data = data;
    }

    @Override
    protected void init() {
        double price = data.getDouble("ufoPrice");
        ButtonWidget save = ButtonWidget.builder(Text.translatable("crash.trillion.save", Num.fmt(price)), b -> {
            ClientPlayNetworking.send(new Net.Action("ufo_save"));
            close();
        }).dimensions(width / 2 - 100, height / 2, 200, 20).build();
        save.active = data.getDouble("money") >= price;
        addDrawableChild(save);
        addDrawableChild(ButtonWidget.builder(Text.translatable("crash.trillion.lose"), b -> {
            ClientPlayNetworking.send(new Net.Action("ufo_lose"));
            close();
        }).dimensions(width / 2 - 100, height / 2 + 26, 200, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 40, 0xFFFF5555);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("crash.trillion.text"),
                width / 2, height / 2 - 24, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
