package com.example.frames24;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent from client to server when the player presses G. */
public record ToggleFramesPayload() implements CustomPacketPayload {
    public static final Type<ToggleFramesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Frames24.MODID, "toggle_frames"));
    public static final StreamCodec<ByteBuf, ToggleFramesPayload> STREAM_CODEC =
            StreamCodec.unit(new ToggleFramesPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
