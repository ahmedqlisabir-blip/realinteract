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

        // 1. Повороты корпуса вслед за головой
        if (cfg.turn && !p.isPassenger()) {
            float twist = Mth.clamp(netHeadYaw * ((float) Math.PI / 180F) * 0.22F, -0.35F, 0.35F);
            m.body.yRot += twist;
            m.rightArm.yRot += twist * 0.6F;
            m.leftArm.yRot += twist * 0.6F;
        }

        // 2. Дыхание в покое
        if (cfg.idle && limbSwingAmt < 0.08F && p.onGround()) {
            float br = Mth.sin(ageInTicks * 0.065F);
            m.body.xRot += br * 0.025F;
            m.rightArm.zRot += br * 0.03F + 0.035F;
            m.leftArm.zRot -= br * 0.03F + 0.035F;
            m.head.xRot += br * 0.02F;
        }

        // 3. Ходьба и бег
        if (limbSwingAmt >= 0.08F && p.onGround() && !p.isInWater()) {
            if (p.isSprinting() && cfg.run) {
                float bob = Mth.abs(Mth.sin(limbSwing * 0.6662F)) * 0.12F;
                m.body.xRot += 0.24F + bob;
                m.head.xRot -= 0.12F;
                m.rightArm.xRot *= 1.25F;
                m.leftArm.xRot *= 1.25F;
                m.rightLeg.xRot *= 1.15F;
                m.leftLeg.xRot *= 1.15F;
            } else if (cfg.walk) {
                float sway = Mth.sin(limbSwing * 0.6662F) * limbSwingAmt;
                m.body.zRot += sway * 0.06F;
                m.body.yRot += sway * 0.10F;
                m.rightArm.zRot += 0.04F;
                m.leftArm.zRot -= 0.04F;
            }
        }

        // 4. Более глубокое приседание
        if (cfg.crouch && p.isCrouching()) {
            m.body.xRot += 0.16F;
            m.rightLeg.xRot -= 0.22F;
            m.leftLeg.xRot -= 0.22F;
        }

        // 5. Прыжок и приземление
        if (cfg.jump && !p.isInWater() && !p.onClimbable()) {
            if (!p.onGround() && p.getDeltaMovement().y > 0.12) {
                m.rightLeg.xRot = -0.45F; m.leftLeg.xRot = 0.25F;
                m.rightArm.xRot = -0.55F; m.leftArm.xRot = -0.35F;
            }
            int land = ClientAnimState.getLanding(p.getUUID());
            if (land > 0) {
                float sq = Mth.sin((land / 7.0F) * (float) Math.PI);
                m.body.xRot += sq * 0.28F;
                m.rightLeg.xRot -= sq * 0.35F;
                m.leftLeg.xRot -= sq * 0.35F;
                m.rightArm.zRot += sq * 0.22F;
                m.leftArm.zRot -= sq * 0.22F;
            }
        }

        // 6. Падение с высоты
        if (cfg.fall && !p.onGround() && p.getDeltaMovement().y < -0.32 && !p.isInWater() && !p.isFallFlying()) {
            float fl = Mth.sin(ageInTicks * 0.55F);
            m.rightArm.zRot = 1.15F + fl * 0.25F;
            m.leftArm.zRot = -1.15F - fl * 0.25F;
            m.rightArm.xRot = -0.6F; m.leftArm.xRot = -0.6F;
            m.rightLeg.xRot = fl * 0.35F; m.leftLeg.xRot = -fl * 0.35F;
        }

        // 7. Плавание
        if (cfg.swim && p.isInWater() && !p.onGround()) {
            float sw = ageInTicks * 0.32F;
            m.rightArm.xRot = -1.8F + Mth.sin(sw) * 0.85F;
            m.leftArm.xRot = -1.8F - Mth.sin(sw) * 0.85F;
            m.rightLeg.xRot = Mth.sin(sw * 1.6F) * 0.55F;
            m.leftLeg.xRot = -Mth.sin(sw * 1.6F) * 0.55F;
        }

        // 8. Подъём по лестнице
        if (cfg.climb && p.onClimbable() && !p.onGround()) {
            float cl = ageInTicks * 0.42F;
            m.rightArm.xRot = -1.9F + Mth.sin(cl) * 0.55F;
            m.leftArm.xRot = -1.9F - Mth.sin(cl) * 0.55F;
            m.rightLeg.xRot = -0.5F - Mth.sin(cl) * 0.45F;
            m.leftLeg.xRot = -0.5F + Mth.sin(cl) * 0.45F;
        }

        // 9. Синхронизированное взаимодействие (видно всем игрокам!) с учётом высоты цели
        if (cfg.interact) {
            ActiveInteract ai = ClientAnimState.get(p.getUUID());
            if (ai != null) {
                float pr = ai.progress(pt);
                float env = Mth.sin(pr * (float) Math.PI); // плавный вход -> пик -> возврат
                float yOff = ai.targetY;
                float bend = yOff < 0.85F ? (0.85F - yOff) * 0.65F : (yOff < 1.15F ? 0.12F : -0.05F);
                float armPitch = yOff < 0.85F ? -0.95F : (yOff > 1.45F ? -2.25F : -1.48F);

                switch (ai.kind) {
                    case RealInteractNetwork.ANIM_WARDROBE -> {
                        m.body.xRot += bend * env * 0.6F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, -0.45F * pr);
                        m.leftArm.xRot = Mth.lerp(env * 0.8F, m.leftArm.xRot, armPitch + 0.12F);
                        m.leftArm.yRot = Mth.lerp(env * 0.8F, m.leftArm.yRot, 0.35F * pr);
                    }
                    case RealInteractNetwork.ANIM_DRAWER -> {
                        float pull = pr < 0.5F ? pr * 2F : (1F - pr) * 2F;
                        m.body.xRot += Math.max(0.28F, bend) * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch + 0.35F * pull);
                        m.rightArm.zRot += env * 0.10F;
                    }
                    case RealInteractNetwork.ANIM_CHEST -> {
                        m.body.xRot += Math.max(0.32F, bend) * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, -1.1F - 0.55F * pr);
                        m.leftArm.xRot = Mth.lerp(env, m.leftArm.xRot, -1.1F - 0.55F * pr);
                    }
                    case RealInteractNetwork.ANIM_DOOR, RealInteractNetwork.ANIM_TRAPDOOR -> {
                        m.body.xRot += bend * env * 0.7F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, -0.25F * env);
                    }
                    case RealInteractNetwork.ANIM_SHELF -> {
                        m.body.xRot += bend * env * 0.45F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                    }
                    case RealInteractNetwork.ANIM_BED -> {
                        m.body.xRot += 0.25F * env;
                        m.rightLeg.xRot = Mth.lerp(env, m.rightLeg.xRot, -1.35F);
                        m.leftLeg.xRot = Mth.lerp(env, m.leftLeg.xRot, -1.35F);
                    }
                    case RealInteractNetwork.ANIM_CLOSE -> {
                        m.body.xRot += 0.16F * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, -1.52F);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, 0.25F * (1F - pr));
                    }
                }
            }
        }

        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }
}
