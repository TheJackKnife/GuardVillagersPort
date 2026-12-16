package io.github.thejackknife.jacksrealguards.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Sent to the client when a gear screen opens, so it knows which guard to show. */
public record GuardMenuData(int entityId) {
    public static final StreamCodec<RegistryFriendlyByteBuf, GuardMenuData> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, GuardMenuData::entityId, GuardMenuData::new);
}
