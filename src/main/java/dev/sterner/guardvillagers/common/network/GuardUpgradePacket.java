package dev.sterner.guardvillagers.common.network;

import dev.sterner.guardvillagers.GuardVillagers;
import dev.sterner.guardvillagers.common.entity.GuardEntity;
import dev.sterner.guardvillagers.common.upgrade.GuardUpgrades;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;

/** Sent by the upgrade screen: upgrade the guard's armour (kind 0) or weapon (kind 1). */
public record GuardUpgradePacket(int guardId, int kind) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GuardUpgradePacket> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(GuardVillagers.MODID, "guard_upgrade"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GuardUpgradePacket> PACKET_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            GuardUpgradePacket::guardId,
            ByteBufCodecs.INT,
            GuardUpgradePacket::kind,
            GuardUpgradePacket::new
    );

    public void handle(ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        Entity entity = player.level().getEntity(guardId);
        if (!(entity instanceof GuardEntity guard) || !guard.isAlive()) return;
        if (kind != GuardUpgrades.ARMOR && kind != GuardUpgrades.WEAPON) return;
        if (player.distanceToSqr(guard) > 64.0D || guard.getTarget() == player) return;
        int before = GuardUpgrades.tier(guard, kind);
        player.displayClientMessage(GuardUpgrades.tryUpgrade(guard, player, kind), true);
        if (GuardUpgrades.tier(guard, kind) > before) {
            guard.playSound(SoundEvents.VILLAGER_YES, 1, 1);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
