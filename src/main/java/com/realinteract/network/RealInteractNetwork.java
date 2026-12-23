package com.realinteract.network;

import com.realinteract.RealInteractMod;
import com.realinteract.client.ClientAnimState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public class RealInteractNetwork {
    public static final byte ANIM_WARDROBE  = 0;
    public static final byte ANIM_DRAWER    = 1;
    public static final byte ANIM_CHEST     = 2;
    public static final byte ANIM_DOOR      = 3;
    public static final byte ANIM_TRAPDOOR  = 4;
    public static final byte ANIM_SHELF     = 5;
    public static final byte ANIM_BED       = 6;
    public static final byte ANIM_CLOSE     = 7;

    private static final String PROTO = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RealInteractMod.MODID, "main"), () -> PROTO, PROTO::equals, PROTO::equals);

    public static void register() {
        CH.registerMessage(0, S2CPlayAnim.class, S2CPlayAnim::enc, S2CPlayAnim::dec, S2CPlayAnim::handle);
    }

    // Отправка ВСЕМ игрокам рядом + самому игроку
    public static void broadcastAnim(ServerPlayer sp, byte kind, float targetYOffset, int durationTicks) {
        CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> sp),
                new S2CPlayAnim(sp.getUUID(), kind, targetYOffset, durationTicks));
    }

    public record S2CPlayAnim(UUID playerId, byte kind, float targetY, int duration) {
        static void enc(S2CPlayAnim m, FriendlyByteBuf b) {
            b.writeUUID(m.playerId); b.writeByte(m.kind); b.writeFloat(m.targetY); b.writeInt(m.duration);
        }
        static S2CPlayAnim dec(FriendlyByteBuf b) {
            return new S2CPlayAnim(b.readUUID(), b.readByte(), b.readFloat(), b.readInt());
        }
        static void handle(S2CPlayAnim m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    ClientAnimState.startInteraction(m.playerId, m.kind, m.targetY, m.duration)));
            c.get().setPacketHandled(true);
        }
    }
}
