package ua.trillion.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import ua.trillion.Net;
import ua.trillion.Num;
import ua.trillion.Shop;

import java.util.ArrayList;
import java.util.List;

public class ShopScreen extends Screen {
    private record Entry(ButtonWidget button, double price) {}

    private NbtCompound data;
    private final List<Entry> entries = new ArrayList<>();
    private int revealed;

    ShopScreen(NbtCompound data) {
        super(Text.translatable("shop.trillion.title"));
        this.data = data;
        this.revealed = data.getBoolean("firstOpen") ? 0 : 100;
    }

    void reload(NbtCompound fresh) {
        data = fresh;
        clearAndInit();
    }

    /** Sync packets carry player state only, so keep the prices from the open packet. */
    void update(NbtCompound state) {
        boolean wasLocked = data.getBoolean("shopLocked");
        for (String key : state.getKeys()) data.put(key, state.get(key).copy());
        if (wasLocked != data.getBoolean("shopLocked")) clearAndInit();
    }

    @Override
    protected void init() {
        entries.clear();
        if (data.getBoolean("shopLocked")) {
            add("air", Text.translatable("shop.trillion.air"), data.getDouble("airPrice"),
                    width / 2 - 100, height / 2 - 10, 200);
            return;
        }
        NbtCompound prices = data.getCompound("prices");
        int i = 0;
        for (Shop.Good good : Shop.Good.values()) {
            double price = prices.getDouble(good.id());
            add("buy:" + good.id(), Text.translatable("shop.trillion." + good.id()), price,
                    width / 2 - 202 + (i % 2) * 204, 36 + (i / 2) * 22, 200);
            i++;
        }
    }

    private void add(String action, Text name, double price, int x, int y, int w) {
        Text label = name.copy().append(" — " + (price <= 0 ? "FREE" : "$" + Num.fmt(price)));
        ButtonWidget button = ButtonWidget.builder(label, b -> {
            ClientPlayNetworking.send(new Net.Action(action));
        }).dimensions(x, y, w, 20).build();
        button.visible = entries.size() < revealed;
        entries.add(new Entry(addDrawableChild(button), price));
    }

    @Override
    public void tick() {
        if (revealed < 100) revealed++;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            e.button().visible = i < revealed;
            e.button().active = data.getDouble("money") >= e.price();
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFD700);
        ctx.drawCenteredTextWithShadow(textRenderer, "$" + Num.fmt(data.getDouble("money")),
                width / 2, 22, 0xFF55FF55);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
