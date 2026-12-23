package com.realinteract.mixin;

import com.realinteract.AnimConfig;
import com.realinteract.client.ClientAnimState;
import com.realinteract.client.ClientAnimState.ActiveInteract;
import com.realinteract.client.ClientAnimState.Blend;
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

    private static float smooth(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ri$setupAnim(LivingEntity entity, float limbSwing, float limbSwingAmt,
                              float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayer p)) return;
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        AnimConfig cfg = AnimConfig.INSTANCE;
        float pt = Mth.clamp(ageInTicks - p.tickCount, 0F, 1F);
        Blend b = ClientAnimState.getBlend(p.getUUID());

        // Жёсткий сброс углов, которые ванилла не обнуляет (никаких разрывов и накопления!)
        m.body.zRot = 0.0F;
        m.head.zRot = 0.0F;
        m.rightLeg.zRot = 0.0F;
        m.leftLeg.zRot  = 0.0F;
        m.rightLeg.yRot = 0.0F;
        m.leftLeg.yRot  = 0.0F;

        if (p.isSleeping() || p.isFallFlying() || p.isVisuallySwimming()) {
            copyOverlays(m);
            return;
        }

        // Реалистичная посадка на стул / диван
        if (p.isPassenger()) {
            float br = Mth.sin(ageInTicks * 0.06F);
            m.body.xRot = 0.0F;
            m.body.yRot = 0.0F;
            m.rightLeg.xRot = -1.52F; m.rightLeg.yRot = 0.08F;
            m.leftLeg.xRot  = -1.52F; m.leftLeg.yRot  = -0.08F;
            m.rightArm.xRot = -0.44F + br * 0.025F; m.rightArm.zRot = 0.06F; m.rightArm.yRot = 0.0F;
            m.leftArm.xRot  = -0.44F + br * 0.025F; m.leftArm.zRot  = -0.06F; m.leftArm.yRot = 0.0F;
            copyOverlays(m);
            return;
        }

        float baseBodyX = m.body.xRot; // 0.5 при приседе, 0 стоя
        float runW    = cfg.run    ? Mth.lerp(pt, b.prevRun, b.run)       : 0F;
        float walkW   = cfg.walk   ? Mth.lerp(pt, b.prevWalk, b.walk)     : 0F;
        float crouchW = cfg.crouch ? Mth.lerp(pt, b.prevCrouch, b.crouch) : 0F;
        float fallW   = cfg.fall   ? Mth.lerp(pt, b.prevFall, b.fall)     : 0F;
        float jumpW   = cfg.jump   ? Mth.lerp(pt, b.prevAirUp, b.airUp)   : 0F;
        float swimW   = cfg.swim   ? Mth.lerp(pt, b.prevSwim, b.swim)     : 0F;
        float climbW  = cfg.climb  ? Mth.lerp(pt, b.prevClimb, b.climb)   : 0F;
        float idleW   = cfg.idle   ? Mth.clamp(1F - runW - walkW - fallW - swimW - climbW, 0F, 1F) : 0F;

        float extraBodyX = 0F;
        float bodyYRot = m.body.yRot;

        // 1. Плавные повороты корпуса вслед за головой
        if (cfg.turn) {
            float targetTwist = Mth.clamp(netHeadYaw * ((float) Math.PI / 180F) * 0.16F, -0.22F, 0.22F);
            b.twist = Mth.lerp(0.14F, b.twist, targetTwist);
            bodyYRot += b.twist;
        }

        // 2. Дыхание в покое
        if (idleW > 0.01F) {
            float br = Mth.sin(ageInTicks * 0.075F);
            extraBodyX += br * 0.028F * idleW;
            m.head.xRot += br * 0.025F * idleW;
            m.rightArm.zRot += (0.055F + br * 0.038F) * idleW;
            m.leftArm.zRot  -= (0.055F + br * 0.038F) * idleW;
            m.rightArm.xRot += br * 0.025F * idleW;
            m.leftArm.xRot  += br * 0.025F * idleW;
        }

        // 3. Плавная ходьба
        if (walkW > 0.01F) {
            float s = Mth.sin(limbSwing * 0.6662F);
            extraBodyX += (0.05F + Math.abs(s) * 0.025F) * walkW;
            bodyYRot += s * 0.10F * walkW;
            m.rightArm.zRot += 0.045F * walkW;
            m.leftArm.zRot  -= 0.045F * walkW;
            m.rightArm.xRot = Mth.lerp(walkW * 0.5F, m.rightArm.xRot, Mth.clamp(m.rightArm.xRot * 1.18F, -1.2F, 1.2F));
            m.leftArm.xRot  = Mth.lerp(walkW * 0.5F, m.leftArm.xRot,  Mth.clamp(m.leftArm.xRot * 1.18F, -1.2F, 1.2F));
        }

        // 4. Плавный бег с наклоном вперёд
        if (runW > 0.01F) {
            float s = Mth.sin(limbSwing * 0.6662F);
            float bounce = Math.abs(s) * 0.05F;
            extraBodyX += (0.28F + bounce) * runW;
            m.head.xRot -= 0.18F * runW;
            bodyYRot += s * 0.12F * runW;
            m.rightArm.xRot = Mth.lerp(runW * 0.7F, m.rightArm.xRot, Mth.clamp(m.rightArm.xRot * 1.38F, -1.65F, 1.65F));
            m.leftArm.xRot  = Mth.lerp(runW * 0.7F, m.leftArm.xRot,  Mth.clamp(m.leftArm.xRot * 1.38F, -1.65F, 1.65F));
            m.rightArm.zRot += 0.06F * runW;
            m.leftArm.zRot  -= 0.06F * runW;
        }

        // 5. Плавное глубокое приседание
        if (crouchW > 0.01F) {
            extraBodyX += 0.16F * crouchW;
            m.head.xRot -= 0.10F * crouchW;
            m.rightLeg.xRot -= 0.18F * crouchW;
            m.leftLeg.xRot  -= 0.18F * crouchW;
        }

        // 6. Прыжок (взлёт) и мягкое приземление
        if (jumpW > 0.01F) {
            extraBodyX += 0.14F * jumpW;
            m.rightLeg.xRot = Mth.lerp(jumpW, m.rightLeg.xRot, -0.58F);
            m.leftLeg.xRot  = Mth.lerp(jumpW, m.leftLeg.xRot,  0.34F);
            m.rightArm.xRot = Mth.lerp(jumpW, m.rightArm.xRot, -0.78F);
            m.leftArm.xRot  = Mth.lerp(jumpW, m.leftArm.xRot,  -0.42F);
        }
        if (cfg.jump && b.landTicks > 0) {
            float lp = 1F - (b.landTicks - pt) / 9.0F;
            float sq = Mth.sin(Mth.clamp(lp, 0F, 1F) * (float) Math.PI);
            extraBodyX += 0.30F * sq;
            m.rightLeg.xRot -= 0.38F * sq;
            m.leftLeg.xRot  -= 0.38F * sq;
            m.rightArm.zRot += 0.28F * sq;
            m.leftArm.zRot  -= 0.28F * sq;
        }

        // 7. Падение с высоты
        if (fallW > 0.01F) {
            float fl = Mth.sin(ageInTicks * 0.50F);
            m.rightArm.zRot = Mth.lerp(fallW, m.rightArm.zRot, 1.25F + fl * 0.22F);
            m.leftArm.zRot  = Mth.lerp(fallW, m.leftArm.zRot, -1.25F - fl * 0.22F);
            m.rightArm.xRot = Mth.lerp(fallW, m.rightArm.xRot, -0.65F);
            m.leftArm.xRot  = Mth.lerp(fallW, m.leftArm.xRot,  -0.65F);
            m.rightLeg.xRot = Mth.lerp(fallW, m.rightLeg.xRot, fl * 0.38F);
            m.leftLeg.xRot  = Mth.lerp(fallW, m.leftLeg.xRot,  -fl * 0.38F);
        }

        // 8. Плавание
        if (swimW > 0.01F) {
            float sw = ageInTicks * 0.30F;
            extraBodyX += 0.22F * swimW;
            m.rightArm.xRot = Mth.lerp(swimW, m.rightArm.xRot, -1.85F + Mth.sin(sw) * 0.85F);
            m.leftArm.xRot  = Mth.lerp(swimW, m.leftArm.xRot,  -1.85F - Mth.sin(sw) * 0.85F);
            m.rightLeg.xRot = Mth.lerp(swimW, m.rightLeg.xRot, Mth.sin(sw * 1.5F) * 0.55F);
            m.leftLeg.xRot  = Mth.lerp(swimW, m.leftLeg.xRot,  -Mth.sin(sw * 1.5F) * 0.55F);
        }

        // 9. Подъём по лестнице
        if (climbW > 0.01F) {
            float cl = ageInTicks * 0.42F;
            m.rightArm.xRot = Mth.lerp(climbW, m.rightArm.xRot, -1.95F + Mth.sin(cl) * 0.58F);
            m.leftArm.xRot  = Mth.lerp(climbW, m.leftArm.xRot,  -1.95F - Mth.sin(cl) * 0.58F);
            m.rightLeg.xRot = Mth.lerp(climbW, m.rightLeg.xRot, -0.50F - Mth.sin(cl) * 0.48F);
            m.leftLeg.xRot  = Mth.lerp(climbW, m.leftLeg.xRot,  -0.50F + Mth.sin(cl) * 0.48F);
        }

        // 10. Взаимодействие с мебелью и блоками руками (видно всем игрокам!)
        if (cfg.interact) {
            ActiveInteract ai = ClientAnimState.get(p.getUUID());
            if (ai != null) {
                float pr = ai.progress(pt);
                // Плавный вход -> удержание -> плавный выход (smoothstep)
                float env = pr < 0.28F ? smooth(pr / 0.28F) : (pr > 0.72F ? smooth((1F - pr) / 0.28F) : 1F);
                float yOff = ai.targetY;
                float bend = yOff < 0.85F ? Mth.clamp((0.95F - yOff) * 0.65F, 0.15F, 0.48F)
                           : (yOff < 1.20F ? 0.12F : 0.0F);
                float armPitch = yOff < 0.85F ? -0.92F : (yOff > 1.45F ? -2.25F : -1.52F);

                switch (ai.kind) {
                    case RealInteractNetwork.ANIM_WARDROBE -> {
                        extraBodyX += bend * env * 0.55F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, -0.52F * smooth(pr));
                        m.leftArm.xRot  = Mth.lerp(env * 0.9F, m.leftArm.xRot, armPitch + 0.10F);
                        m.leftArm.yRot  = Mth.lerp(env * 0.9F, m.leftArm.yRot, 0.45F * smooth(pr));
                    }
                    case RealInteractNetwork.ANIM_DRAWER -> {
                        float pull = smooth(pr < 0.5F ? pr * 2F : (1F - pr) * 2F);
                        extraBodyX += Math.max(0.32F, bend) * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch + 0.38F * pull);
                    }
                    case RealInteractNetwork.ANIM_CHEST -> {
                        extraBodyX += Math.max(0.36F, bend) * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, -1.05F - 0.62F * smooth(pr));
                        m.leftArm.xRot  = Mth.lerp(env, m.leftArm.xRot,  -1.05F - 0.62F * smooth(pr));
                    }
                    case RealInteractNetwork.ANIM_DOOR, RealInteractNetwork.ANIM_TRAPDOOR -> {
                        extraBodyX += bend * env * 0.65F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, -0.28F * env);
                    }
                    case RealInteractNetwork.ANIM_SHELF -> {
                        extraBodyX += bend * env * 0.45F;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, armPitch);
                    }
                    case RealInteractNetwork.ANIM_BED -> {
                        extraBodyX += 0.25F * env;
                        m.rightLeg.xRot = Mth.lerp(env, m.rightLeg.xRot, -1.30F);
                        m.leftLeg.xRot  = Mth.lerp(env, m.leftLeg.xRot,  -1.30F);
                    }
                    case RealInteractNetwork.ANIM_CLOSE -> {
                        extraBodyX += 0.18F * env;
                        m.rightArm.xRot = Mth.lerp(env, m.rightArm.xRot, -1.50F);
                        m.rightArm.yRot = Mth.lerp(env, m.rightArm.yRot, 0.28F * smooth(1F - pr));
                    }
                }
            }
        }

        // Ограничиваем наклон и ЖЁСТКО СКЛЕИВАЕМ торс, голову, плечи и ноги (НОЛЬ разрывов!)
        extraBodyX = Mth.clamp(extraBodyX, -0.10F, 0.48F);
        bodyYRot   = Mth.clamp(bodyYRot, -0.35F, 0.35F);

        m.body.xRot = baseBodyX + extraBodyX;
        m.body.yRot = bodyYRot;

        float drop = (1.0F - Mth.cos(extraBodyX)) * 11.5F;
        m.body.y     += drop;
        m.head.y     += drop;
        m.rightArm.y += drop;
        m.leftArm.y  += drop;

        // Смещаем ноги ровно к низу наклонённого торса
        m.rightLeg.z += Mth.sin(extraBodyX) * 11.0F;
        m.leftLeg.z  += Mth.sin(extraBodyX) * 11.0F;

        // Смещаем плечи ровно к краям повернутого торса
        float shZ = Mth.sin(bodyYRot) * 5.0F;
        m.rightArm.z += shZ;
        m.leftArm.z  -= shZ;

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
