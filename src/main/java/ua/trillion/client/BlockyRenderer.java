package ua.trillion.client;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import ua.trillion.entity.*;

/** Draws every mod entity out of vanilla blocks; local +Z is forward. */
public class BlockyRenderer<T extends OwnedEntity> extends EntityRenderer<T> {
    public BlockyRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public Identifier getTexture(T entity) {
        return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        return entity instanceof FxEntity || super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void render(T e, float yaw, float td, MatrixStack m, VertexConsumerProvider v, int light) {
        float time = e.age + td;
        m.push();
        if (e instanceof FxEntity fx && fx.getVariant() == FxEntity.BALL && fx.target() != null) {
            Vec3d offset = fx.target().getLerpedPos(td).subtract(e.getLerpedPos(td));
            m.translate(offset.x, offset.y, offset.z);
            ball(m, v, light, fx.getSize(), time);
        } else {
            float facing = e instanceof FxEntity ? e.getYaw() : MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing));
            if (e instanceof WorkerEntity) worker(m, v, light, e.getVariant(), time, e);
            else if (e instanceof ShopkeeperEntity) keeper(m, v, light, time, e);
            else if (e instanceof CentipedeEntity) centipede(m, v, light, time);
            else if (e instanceof BulldozerEntity) bulldozer(m, v, light);
            else if (e instanceof CartEntity) cart(m, v, light, e.getSize());
            else if (e instanceof CraneEntity) crane(m, v, light, e.getSize(), time);
            else if (e instanceof UfoEntity) ufo(m, v, light, time);
            else if (e instanceof BombEntity) bomb(m, v, light, e.getVariant(), e.getSize(), time);
            else if (e instanceof FxEntity) piston(m, v, light, e.getSize(), time);
        }
        m.pop();
        super.render(e, yaw, td, m, v, light);
    }

    /** Box centred on x/z, standing on y. */
    private void box(MatrixStack m, VertexConsumerProvider v, int light, Block block,
                     float x, float y, float z, float sx, float sy, float sz) {
        m.push();
        m.translate(x - sx / 2, y, z - sz / 2);
        m.scale(sx, sy, sz);
        MinecraftClient.getInstance().getBlockRenderManager()
                .renderBlockAsEntity(block.getDefaultState(), m, v, light, OverlayTexture.DEFAULT_UV);
        m.pop();
    }

    private void item(MatrixStack m, VertexConsumerProvider v, int light, ItemStack stack, T e,
                      float x, float y, float z, float scale, float spin) {
        m.push();
        m.translate(x, y, z);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
        m.scale(scale, scale, scale);
        MinecraftClient.getInstance().getItemRenderer().renderItem(stack, ModelTransformationMode.FIXED,
                light, OverlayTexture.DEFAULT_UV, m, v, e.getWorld(), e.getId());
        m.pop();
    }

    private void worker(MatrixStack m, VertexConsumerProvider v, int light, int variant, float time, T e) {
        if (variant <= 3) {
            float s = variant == 2 ? 0.6f : variant == 3 ? 1.25f : 1f;
            m.scale(s, s, s);
            box(m, v, light, Blocks.BROWN_WOOL, 0, 0.1f, 0, 0.6f, 0.55f, 0.8f);
            box(m, v, light, Blocks.PINK_TERRACOTTA, 0, 0.25f, 0.45f, 0.2f, 0.18f, 0.2f);
            box(m, v, light, Blocks.BLACK_CONCRETE, -0.16f, 0.45f, 0.4f, 0.08f, 0.08f, 0.05f);
            box(m, v, light, Blocks.BLACK_CONCRETE, 0.16f, 0.45f, 0.4f, 0.08f, 0.08f, 0.05f);
            Block helmet = variant == 1 ? Blocks.PINK_CONCRETE : variant == 3 ? Blocks.WHITE_WOOL : Blocks.YELLOW_CONCRETE;
            box(m, v, light, helmet, 0, 0.65f, 0.1f, 0.5f, 0.2f, 0.5f);
            return;
        }
        Block shirt = variant == 5 ? Blocks.IRON_BLOCK : variant == 6 ? Blocks.PURPLE_CONCRETE : Blocks.CYAN_WOOL;
        float swing = MathHelper.sin(time * 0.6f) * 0.1f;
        box(m, v, light, Blocks.BLUE_CONCRETE, -0.13f, 0, swing, 0.22f, 0.4f, 0.22f);
        box(m, v, light, Blocks.BLUE_CONCRETE, 0.13f, 0, -swing, 0.22f, 0.4f, 0.22f);
        box(m, v, light, shirt, 0, 0.4f, 0, 0.55f, 0.5f, 0.3f);
        box(m, v, light, Blocks.BIRCH_PLANKS, 0, 0.9f, 0, 0.45f, 0.45f, 0.45f);
        ItemStack pick = new ItemStack(variant == 6 ? Items.NETHERITE_PICKAXE
                : variant == 5 ? Items.DIAMOND_PICKAXE : Items.WOODEN_PICKAXE);
        item(m, v, light, pick, e, 0.4f, 0.65f + swing, 0.2f, 0.6f, 90);
    }

    private void keeper(MatrixStack m, VertexConsumerProvider v, int light, float time, T e) {
        box(m, v, light, Blocks.BLACK_CONCRETE, 0, 0, 0, 0.5f, 0.6f, 0.3f);
        box(m, v, light, Blocks.EMERALD_BLOCK, 0, 0.6f, 0, 0.7f, 0.7f, 0.4f);
        box(m, v, light, Blocks.BIRCH_PLANKS, 0, 1.3f, 0, 0.55f, 0.55f, 0.55f);
        box(m, v, light, Blocks.LIGHT_GRAY_CONCRETE, 0, 1.9f, 0, 1.1f, 0.1f, 1.1f);
        box(m, v, light, Blocks.LIGHT_BLUE_STAINED_GLASS, 0, 2.0f, 0, 0.5f, 0.3f, 0.5f);
        item(m, v, light, new ItemStack(Items.DIAMOND_PICKAXE), e, 0, 2.65f, 0, 0.9f, time * 4);
    }

    private void centipede(MatrixStack m, VertexConsumerProvider v, int light, float time) {
        for (int i = 0; i < 7; i++) {
            float x = MathHelper.sin(time * 0.3f + i * 0.9f) * 0.18f;
            float z = 0.9f - i * 0.33f;
            box(m, v, light, i == 0 ? Blocks.RED_CONCRETE : Blocks.ORANGE_TERRACOTTA, x, 0.1f, z, 0.45f, 0.35f, 0.35f);
            box(m, v, light, Blocks.BLACK_CONCRETE, x, 0.05f, z, 0.8f, 0.08f, 0.08f);
        }
    }

    private void bulldozer(MatrixStack m, VertexConsumerProvider v, int light) {
        box(m, v, light, Blocks.BLACK_CONCRETE, -1.2f, 0, 0, 0.6f, 0.6f, 3.2f);
        box(m, v, light, Blocks.BLACK_CONCRETE, 1.2f, 0, 0, 0.6f, 0.6f, 3.2f);
        box(m, v, light, Blocks.DIAMOND_BLOCK, 0, 0.4f, 0, 2.0f, 0.8f, 2.6f);
        box(m, v, light, Blocks.GLASS, 0, 1.2f, -0.6f, 1.3f, 1.0f, 1.1f);
        box(m, v, light, Blocks.DIAMOND_BLOCK, 0, 0, 1.9f, 3.6f, 1.4f, 0.3f);
    }

    private void cart(MatrixStack m, VertexConsumerProvider v, int light, int ammo) {
        box(m, v, light, Blocks.OAK_PLANKS, 0, 0.35f, 0, 1.4f, 0.4f, 1.8f);
        for (float x : new float[]{-0.85f, 0.85f}) {
            box(m, v, light, Blocks.DARK_OAK_LOG, x, 0, -0.6f, 0.2f, 0.6f, 0.6f);
            box(m, v, light, Blocks.DARK_OAK_LOG, x, 0, 0.6f, 0.2f, 0.6f, 0.6f);
        }
        box(m, v, light, Blocks.BLACK_CONCRETE, 0, 0.75f, 0.4f, 0.55f, 0.55f, 1.5f);
        for (int i = 0; i < Math.min(ammo, 4); i++) {
            box(m, v, light, Blocks.CYAN_WOOL, -0.45f + i * 0.3f, 0.75f, -0.65f, 0.25f, 0.25f, 0.25f);
        }
    }

    private void crane(MatrixStack m, VertexConsumerProvider v, int light, int ticks, float time) {
        box(m, v, light, Blocks.BLACK_CONCRETE, 0, 0, 0, 3f, 0.8f, 3f);
        box(m, v, light, Blocks.YELLOW_CONCRETE, 0, 0.8f, 0, 0.9f, 7f, 0.9f);
        box(m, v, light, Blocks.YELLOW_CONCRETE, 0, 7.8f, 2.5f, 0.6f, 0.6f, 7f);
        box(m, v, light, Blocks.IRON_BLOCK, 0, 7.6f, -1.3f, 1.4f, 1.2f, 1.2f);
        float drop = ticks > 0 ? Math.abs(MathHelper.sin(time * 0.39f)) * 5f : 1f;
        box(m, v, light, Blocks.BLACK_CONCRETE, 0, 7.8f - drop, 5.6f, 0.1f, drop, 0.1f);
        box(m, v, light, Blocks.ANVIL, 0, 6.6f - drop, 5.6f, 1.4f, 1.2f, 1.4f);
    }

    private void ufo(MatrixStack m, VertexConsumerProvider v, int light, float time) {
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 6));
        box(m, v, light, Blocks.IRON_BLOCK, 0, 0.5f, 0, 5f, 0.6f, 5f);
        box(m, v, light, Blocks.LIGHT_BLUE_STAINED_GLASS, 0, 1.1f, 0, 2.2f, 1.2f, 2.2f);
        box(m, v, light, Blocks.SEA_LANTERN, 0, 0.2f, 0, 2f, 0.3f, 2f);
        for (int i = 0; i < 4; i++) {
            box(m, v, light, Blocks.GLOWSTONE, i < 2 ? (i * 2 - 1) * 2.3f : 0, 0.3f,
                    i < 2 ? 0 : (i * 2 - 5) * 2.3f, 0.4f, 0.4f, 0.4f);
        }
    }

    private void bomb(MatrixStack m, VertexConsumerProvider v, int light, int variant, int size, float time) {
        float s = variant == BombEntity.SPONGE ? 0.6f + size * 0.5f : 0.7f;
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 12));
        box(m, v, light, variant == BombEntity.SPONGE ? Blocks.WET_SPONGE : Blocks.TNT, 0, 0, 0, s, s, s);
    }

    private void piston(MatrixStack m, VertexConsumerProvider v, int light, int length, float time) {
        float reach = length * MathHelper.sin(Math.min(1f, time / 12f) * MathHelper.PI);
        box(m, v, light, Blocks.IRON_BLOCK, 0, 0.4f, 0.5f + reach / 2, 0.2f, 0.2f, Math.max(0.05f, reach));
        box(m, v, light, Blocks.OAK_PLANKS, 0, 0, 0.7f + reach, 1.6f, 1.1f, 0.25f);
    }

    private void ball(MatrixStack m, VertexConsumerProvider v, int light, int radius, float time) {
        float r = Math.max(1.2f, radius * 0.6f);
        m.translate(0, r, 0);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(time * 10));
        float cube = r / 3f;
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    int d = x * x + y * y + z * z;
                    if (d > 10 || d < 6) continue;
                    Block block = ((x + y + z) & 1) == 0 ? Blocks.COBBLESTONE : Blocks.DIRT;
                    box(m, v, light, block, x * cube, y * cube - cube / 2, z * cube, cube, cube, cube);
                }
            }
        }
    }
}
