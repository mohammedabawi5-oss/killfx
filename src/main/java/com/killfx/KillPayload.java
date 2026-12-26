package com.killfx;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Empty message from server to client: "you got a kill". */
public record KillPayload() implements CustomPacketPayload {
    public static final KillPayload INSTANCE = new KillPayload();
    public static final Type<KillPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("killfx", "kill"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KillPayload> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
