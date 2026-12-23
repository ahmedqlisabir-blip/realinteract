package com.realinteract.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

import java.util.*;

public class ClientAnimState {
    public static class ActiveInteract {
        public final byte kind;
        public final float targetY;
        public int elapsed = 0;
        public final int duration;
        public ActiveInteract(byte kind, float targetY, int duration) {
            this.kind = kind; this.targetY = targetY; this.duration = Math.max(1, duration);
        }
        public float progress(float pt) {
            return Mth.clamp((elapsed + pt) / (float) duration, 0F, 1F);
        }
    }

    private static final Map<UUID, ActiveInteract> INTERACTS = new HashMap<>();
    private static final Map<UUID, Integer> LANDING = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_FALLING = new HashMap<>();

    public static void startInteraction(UUID playerId, byte kind, float targetY, int duration) {
        INTERACTS.put(playerId, new ActiveInteract(kind, targetY, duration));
    }

    public static ActiveInteract get(UUID playerId) { return INTERACTS.get(playerId); }
    public static int getLanding(UUID playerId) { return LANDING.getOrDefault(playerId, 0); }

    public static void tick(Minecraft mc) {
        if (mc.level == null) { INTERACTS.clear(); LANDING.clear(); WAS_FALLING.clear(); return; }
        Iterator<Map.Entry<UUID, ActiveInteract>> it = INTERACTS.entrySet().iterator();
        while (it.hasNext()) {
            ActiveInteract ai = it.next().getValue();
            ai.elapsed++;
            if (ai.elapsed >= ai.duration) it.remove();
        }
        LANDING.replaceAll((k, v) -> Math.max(0, v - 1));
        for (AbstractClientPlayer p : mc.level.players()) {
            UUID id = p.getUUID();
            boolean falling = !p.onGround() && p.getDeltaMovement().y < -0.18 && !p.isInWater() && !p.onClimbable();
            boolean was = WAS_FALLING.getOrDefault(id, false);
            if (was && p.onGround()) LANDING.put(id, 7);
            WAS_FALLING.put(id, falling);
        }
    }
}
