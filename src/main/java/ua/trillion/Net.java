package ua.trillion;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

public final class Net {
    private Net() {}

    public record S2C(String type, NbtCompound data) implements CustomPayload {
        public static final Id<S2C> ID = new Id<>(TrillionMod.id("s2c"));
        public static final PacketCodec<RegistryByteBuf, S2C> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, S2C::type, PacketCodecs.NBT_COMPOUND, S2C::data, S2C::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record Action(String action) implements CustomPayload {
        public static final Id<Action> ID = new Id<>(TrillionMod.id("action"));
        public static final PacketCodec<RegistryByteBuf, Action> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, Action::action, Action::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(S2C.ID, S2C.CODEC);
        PayloadTypeRegistry.playC2S().register(Action.ID, Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.ID,
                (payload, context) -> Shop.handle(context.player(), payload.action()));
    }

    public static void send(ServerPlayerEntity player, String type, NbtCompound data) {
        ServerPlayNetworking.send(player, new S2C(type, data));
    }

    public static void shake(ServerPlayerEntity player, int ticks, float power) {
        NbtCompound n = new NbtCompound();
        n.putInt("ticks", ticks);
        n.putFloat("power", power);
        send(player, "shake", n);
    }
}
