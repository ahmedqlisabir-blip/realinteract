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

    // Плавные коэффициенты 0..1 для переходов без рывков
    public static class Blend {
        public float prevRun, run;
        public float prevWalk, walk;
        public float prevCrouch, crouch;
        public float prevFall, fall;
        public float prevSwim, swim;
        public float prevClimb, climb;
        public float prevAirUp, airUp;
        public float prevTwist, twist;
        public int landTicks;
        public boolean wasFalling;

        void step(AbstractClientPlayer p) {
            prevRun = run; prevWalk = walk; prevCrouch = crouch;
            prevFall = fall; prevSwim = swim; prevClimb = climb;
            prevAirUp = airUp; prevTwist = twist;

            boolean ground = p.onGround();
            boolean moving = p.walkAnimation.speed() > 0.08F;
            boolean isRun = moving && p.isSprinting() && ground && !p.isInWater() && !p.isPassenger();
            boolean isWalk = moving && !isRun && ground && !p.isInWater() && !p.isPassenger();
            boolean isCrouch = p.isCrouching() && !p.isPassenger();
            boolean isFalling = !ground && p.getDeltaMovement().y < -0.26 && !p.isInWater() && !p.onClimbable() && !p.isPassenger();
            boolean isAirUp = !ground && p.getDeltaMovement().y > 0.08 && !p.isInWater() && !p.onClimbable() && !p.isPassenger();
            boolean isSwim = p.isInWater() && !ground && !p.isPassenger();
            boolean isClimb = p.onClimbable() && !ground && !p.isPassenger();

            run    = Mth.lerp(0.24F, run,    isRun ? 1F : 0F);
            walk   = Mth.lerp(0.24F, walk,   isWalk ? 1F : 0F);
            crouch = Mth.lerp(0.28F, crouch, isCrouch ? 1F : 0F);
            fall   = Mth.lerp(0.22F, fall,   isFalling ? 1F : 0F);
            airUp  = Mth.lerp(0.32F, airUp,  isAirUp ? 1F : 0F);
            swim   = Mth.lerp(0.22F, swim,   isSwim ? 1F : 0F);
            climb  = Mth.lerp(0.28F, climb,  isClimb ? 1F : 0F);

            if (wasFalling && ground) landTicks = 9;
            else if (landTicks > 0) landTicks--;
            wasFalling = !ground && p.getDeltaMovement().y < -0.20 && !p.isInWater() && !p.onClimbable();
        }
    }

    private static final Map<UUID, ActiveInteract> INTERACTS = new HashMap<>();
    private static final Map<UUID, Blend> BLENDS = new HashMap<>();

    public static void startInteraction(UUID playerId, byte kind, float targetY, int duration) {
        INTERACTS.put(playerId, new ActiveInteract(kind, targetY, duration));
    }

    public static ActiveInteract get(UUID playerId) { return INTERACTS.get(playerId); }
    public static Blend getBlend(UUID playerId) { return BLENDS.computeIfAbsent(playerId, k -> new Blend()); }
    public static int getLanding(UUID playerId) {
        Blend b = BLENDS.get(playerId);
        return b == null ? 0 : b.landTicks;
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) { INTERACTS.clear(); BLENDS.clear(); return; }
        Iterator<Map.Entry<UUID, ActiveInteract>> it = INTERACTS.entrySet().iterator();
        while (it.hasNext()) {
            ActiveInteract ai = it.next().getValue();
            ai.elapsed++;
            if (ai.elapsed >= ai.duration) it.remove();
        }
        Set<UUID> alive = new HashSet<>();
        for (AbstractClientPlayer p : mc.level.players()) {
            UUID id = p.getUUID();
            alive.add(id);
            getBlend(id).step(p);
        }
        BLENDS.keySet().retainAll(alive);
    }
}
