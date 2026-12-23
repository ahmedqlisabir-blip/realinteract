package com.realinteract.mixin;

import com.realinteract.AnimConfig;
import com.realinteract.client.ClientAnimState;
import com.realinteract.client.ClientAnimState.ActiveInteract;
import com.realinteract.network.RealInteractNetwork;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ri$setupAnim(LivingEntity entity, float limbSwing, float limbSwingAmt,
                              float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayer p)) return;
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        AnimConfig cfg = AnimConfig.INSTANCE;
        float pt = ageInTicks - p.tickCount;

        // Всегда сбрасываем поля, которые ванилла не обнуляет сама
        m.body.zRot = 0.0F;
        m.head.zRot = 0.0F;
        m.rightLeg.zRot = 0.0F;
        m.leftLeg.zRot = 0.0F;
        m.rightLeg.yRot = 0.0F;
        m.leftLeg.yRot = 0.0F;
        float baseBodyX = p.isCrouching() ? 0.5F : 0.0F;
        float baseLegZ  = p.isCrouching() ? 4.0F : 0.0F;
        m.rightLeg.z = baseLegZ;
        m.leftLeg.z  = baseLegZ;

        if (p.isSleeping() || p.isFallFlying() || p.isVisuallySwimming()) {
            copyOverlays(m);
            return;
        }

        // Красивая посадка на стул / диван
        if (p.isPassenger()) {
            float br = Mth.sin(ageInTicks * 0.065F);
            m.body.xRot = 0.06F + br * 0.02F;
            m.rightLeg.xRot = -1.42F; m.rightLeg.yRot = 0.14F;
            m.leftLeg.xRot  = -1.42F; m.leftLeg.yRot  = -0.14F;
            m.rightArm.xRot = -0.45F + br * 0.02F; m.rightArm.zRot = 0.06F;
            m.leftArm.xRot  = -0.45F + br * 0.02F; m.leftArm.zRot  = -0.06F;
            copyOverlays(m);
            return;
        }

        if (cfg.turn) {
            float twist = Mth.clamp(netHeadYaw * ((float) Math.PI / 180F) * 0.28F, -0.40F, 0.40F);
            m.body.yRot = Mth.clamp(m.body.yRot + twist, -0.55F, 0.55F);
            m.rightArm.yRot += twist * 0.65F;
            m.leftArm.yRot  += twist * 0.65F;
        }

        if (cfg.idle && limbSwingAmt < 0.08F && p.onGround()) {
            float br = Mth.sin(ageInTicks * 0.08F);
            m.body.xRot += br * 0.045F;
            m.head.xRot += br * 0.04F;
            m.rightArm.zRot += 0.07F + br * 0.06F;
            m.leftArm.zRot  -= 0.07F + br * 0.06F;
            m.rightArm.xRot += br * 0.04F;
            m.leftArm.xRot  += br * 0.04F;
        }

        if (limbSwingAmt >= 0.08F && p.onGround() && !p.isInWater()) {
            float s = Mth.sin(limbSwing * 0.6662F) * Math.min(limbSwingAmt, 1.0F);
            if (p.isSprinting() && cfg.run) {
                float bob = Mth.abs(Mth.sin(limbSwing * 0.6662F)) * 0.10F;
                m.body.xRot += 0.34F + bob;
                m.head.xRot -= 0.24F;
                m.body.yRot += s * 0.16F;
                m.rightArm.xRot = Mth.clamp(m.rightArm.xRot * 1.45F, -1.85F, 1.85F);
                m.leftArm.xRot  = Mth.clamp(m.leftArm.xRot * 1.45F, -1.85F, 1.85F);
                m.rightLeg.xRot = Mth.clamp(m.rightLeg.xRot * 1.25F, -1.5F, 1.5F);
                m.leftLeg.xRot  = Mth.clamp(m.leftLeg.xRot * 1.25F, -1.5F, 1.5F);
            } else if (cfg.walk) {
                m.body.xRot += 0.08F;
                m.body.zRot = s * 0.07F;
                m.body.yRot += s * 0.18F;
                m.rightArm.zRot += 0.06F;
                m.leftArm.zRot  -= 0.06F;
                m.rightArm.xRot = Mth.clamp(m.rightArm.xRot * 1.25F, -1.4F, 1.4F);
                m.leftArm.xRot  = Mth.clamp(m.leftArm.xRot * 1.25F, -1.4F, 1.4F);
            }
        }

        if (cfg.crouch && p.isCrouching()) {
            m.body.xRot += 0.24F;
            m.head.xRot -= 0.14F;
            m.rightLeg.xRot -= 0.26F;
            m.leftLeg.xRot  -= 0.26F;
        }

        if (cfg.jump && !p.isInWater() && !p.onClimbable()) {
            if (!p.onGround() && p.getDeltaMovement().y > 0.10) {
                m.body.xRot += 0.18F;
                m.rightLeg.xRot = -0.60F; m.leftLeg.xRot = 0.35F;
                m.rightArm.xRot = -0.80F; m.leftArm.xRot = -0.45F;
            }
            int land = ClientAnimState.getLanding(p.getUUID());
            if (land > 0) {
                float sq = Mth.sin((land / 7.0F) * (float) Math.PI);
                m.body.xRot += sq * 0.42F;
                m.rightLeg.xRot -= sq * 0.45F;
                m.leftLeg.xRot  -= sq * 0.45F;
                m.rightArm.zRot += sq * 0.35F;
                m.leftArm.zRot  -= sq * 0.35F;
            }
        }

        if (cfg.fall && !p.onGround() && p.getDeltaMovement().y < -0.30 && !p.isInWater()) {
            float fl = Mth.sin(ageInTicks * 0.55F);
            m.rightArm.zRot = 1.40F + fl * 0.28F;
            m.leftArm.zRot  = -1.40F - fl * 0.28F;
            m.rightArm.xRot = -0.75F; m.leftArm.xRot = -0.75F;
            m.rightLeg.xRot = fl * 0.45F; m.leftLeg.xRot = -fl * 0.45F;
        }

        if (cfg.swim && p.isInWater() && !p.onGround()) {
            float sw = ageInTicks * 0.34F;
            m.body.xRot += 0.28F;
            m.rightArm.xRot = -1.9F + Mth.sin(sw) * 0.95F;
            m.leftArm.xRot  = -1.9F - Mth.sin(sw) * 0.95F;
            m.rightLeg.xRot = Mth.sin(sw * 1.6F) * 0.65F;
            m.leftLeg.xRot  = -Mth.sin(sw * 1.6F) * 0.65F;
        }

        if (cfg.climb && p.onClimbable() && !p.onGround()) {
            float cl = ageInTicks * 0.44F;
            m.rightArm.xRot = -2.0F + Mth.sin(cl) * 0.65F;
            m.leftArm.xRot  = -2.0F - Mth.sin(cl) * 0.65F;
            m.rightLeg.xRot = -0.55F - Mth.sin(cl) * 0.55F;
            m.leftLeg.xRot  = -0.55F + Mth.sin(cl) * 0.55F;
        }

        if (cfg.interact) {
            ActiveInteract ai = ClientAnimState.get(p.getUUID());
            if (ai != null) {
                float pr = ai.progress(pt);
                float env = Mth.sin(pr * (float) Math.PI);
                float yOff = ai.targetY;
                float bend = yOff < 0.85F ? Math.min(0.55F, (0.95F - yOff) * 0.70F) : (yOff < 1.15F ? 0.16F : -0.06F);
                float armPitch = yOff < 0.85F ? -0.90F : (yOff > 1.45F ? -2.35F : -1.58F);

                switch (ai.kind) {
                    case RealInteractNetwork.ANIM_WARDROBE -> {
                        m.body.xRot += bend * env * 0.65F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, -0.58F * pr);
                        m.leftArm.xRot  = Mth.lerp(env * 0.85F, m.leftArm.xRot, armPitch + 0.12F);
                        m.leftArm.yRot  = Mth.lerp(env * 0.85F, m.leftArm.yRot, 0.48F * pr);
                    }
                    case RealInteractNetwork.ANIM_DRAWER -> {
                        float pull = pr < 0.5F ? pr * 2F : (1F - pr) * 2F;
                        m.body.xRot += Math.max(0.38F, bend) * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch + 0.44F * pull);
                        m.rightArm.zRot += env * 0.12F;
                    }
                    case RealInteractNetwork.ANIM_CHEST -> {
                        m.body.xRot += Math.max(0.42F, bend) * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, -1.05F - 0.68F * pr);
                        m.leftArm.xRot  = Mth.lerp(env, m.leftArm.xRot, -1.05F - 0.68F * pr);
                    }
                    case RealInteractNetwork.ANIM_DOOR, RealInteractNetwork.ANIM_TRAPDOOR -> {
                        m.body.xRot += bend * env * 0.75F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, -0.34F * env);
                    }
                    case RealInteractNetwork.ANIM_SHELF -> {
                        m.body.xRot += bend * env * 0.5F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                    }
                    case RealInteractNetwork.ANIM_BED -> {
                        m.body.xRot += 0.30F * env;
                        m.rightLeg.xRot = Mth.lerp(env, m.rightLeg.xRot, -1.35F);
                        m.leftLeg.xRot  = Mth.lerp(env, m.leftLeg.xRot, -1.35F);
                    }
                    case RealInteractNetwork.ANIM_CLOSE -> {
                        m.body.xRot += 0.22F * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, -1.55F);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, 0.32F * (1F - pr));
                    }
                }
            }
        }

        // Жёстко соединяем поясницу и ноги при любом наклоне корпуса
        float extraX = m.body.xRot - baseBodyX;
        m.rightLeg.z = baseLegZ + Mth.sin(extraX) * 10.5F;
        m.leftLeg.z  = baseLegZ + Mth.sin(extraX) * 10.5F;

        copyOverlays(m);
    }

    private static void copyOverlays(PlayerModel<?> m) {
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }
}
