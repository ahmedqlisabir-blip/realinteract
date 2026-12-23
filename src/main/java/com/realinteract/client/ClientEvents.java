package com.realinteract.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realinteract.AnimConfig;
import com.realinteract.RealInteractMod;
import com.realinteract.client.ClientAnimState.ActiveInteract;
import com.realinteract.network.RealInteractNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.commands.Commands;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    private static final KeyMapping MENU_KEY = new KeyMapping(
            "key.realinteract.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.realinteract");

    @Mod.EventBusSubscriber(modid = RealInteractMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer(RealInteractMod.STORAGE_BE.get(), FurnitureRenderer.StorageRenderer::new);
            e.registerBlockEntityRenderer(RealInteractMod.DISPLAY_BE.get(), FurnitureRenderer.DisplayRenderer::new);
            e.registerEntityRenderer(RealInteractMod.SEAT.get(), NoopRenderer::new);
        }
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent e) { e.register(MENU_KEY); }
    }

    @Mod.EventBusSubscriber(modid = RealInteractMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            ClientAnimState.tick(mc);
            while (MENU_KEY.consumeClick()) {
                if (mc.player != null) mc.setScreen(new AnimConfigScreen());
            }
        }

        // Кинематографичный микро-отклик камеры от 1-го лица (ходьба, приземление, наклон к ящикам/сундукам)
        @SubscribeEvent
        public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;
            float pt = (float) e.getPartialTick();
            AnimConfig cfg = AnimConfig.INSTANCE;

            float spd = mc.player.walkAnimation.speed(pt);
            float pos = mc.player.walkAnimation.position(pt);
            if (spd > 0.05F && mc.player.onGround() && !mc.player.isPassenger()) {
                if (mc.player.isSprinting() && cfg.run) {
                    e.setRoll(e.getRoll() + Mth.sin(pos * 0.6662F) * spd * 1.6F);
                    e.setPitch(e.getPitch() + Math.abs(Mth.cos(pos * 0.6662F)) * spd * 0.8F);
                } else if (cfg.walk) {
                    e.setRoll(e.getRoll() + Mth.sin(pos * 0.6662F) * spd * 0.85F);
                }
            }

            if (cfg.jump) {
                int land = ClientAnimState.getLanding(mc.player.getUUID());
                if (land > 0) {
                    float sq = Mth.sin((land / 7.0F) * (float) Math.PI);
                    e.setPitch(e.getPitch() + sq * 4.5F);
                }
            }

            if (cfg.interact) {
                ActiveInteract ai = ClientAnimState.get(mc.player.getUUID());
                if (ai != null && ai.targetY < 1.05F) {
                    float env = Mth.sin(ai.progress(pt) * (float) Math.PI);
                    e.setPitch(e.getPitch() + env * (1.05F - Math.max(0.2F, ai.targetY)) * 9.0F);
                }
            }
        }

        // Выразительная анимация руки от 1-го лица (дыхание + тяга к ручке/ящику/дверце/крышке)
        @SubscribeEvent
        public static void onRenderHand(RenderHandEvent e) {
            if (e.getHand() != InteractionHand.MAIN_HAND) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            float pt = e.getPartialTick();
            PoseStack ps = e.getPoseStack();
            AnimConfig cfg = AnimConfig.INSTANCE;

            if (cfg.idle && mc.player.walkAnimation.speed(pt) < 0.08F) {
                float br = Mth.sin((mc.player.tickCount + pt) * 0.08F);
                ps.translate(0F, br * 0.010F, 0F);
            }

            if (!cfg.interact) return;
            ActiveInteract ai = ClientAnimState.get(mc.player.getUUID());
            if (ai == null) return;
            float pr = ai.progress(pt);
            float env = Mth.sin(pr * (float) Math.PI);
            float yShift = (ai.targetY < 0.85F) ? -0.26F * env : (ai.targetY > 1.45F ? 0.24F * env : -0.02F * env);

            switch (ai.kind) {
                case RealInteractNetwork.ANIM_WARDROBE -> {
                    ps.translate(-0.22F * env, yShift, -0.44F * env);
                    ps.mulPose(Axis.XP.rotationDegrees(-32F * env));
                    ps.mulPose(Axis.YP.rotationDegrees(-38F * pr * env));
                    ps.mulPose(Axis.ZP.rotationDegrees(-14F * env));
                }
                case RealInteractNetwork.ANIM_DRAWER -> {
                    float pull = pr < 0.5F ? pr * 2F : (1F - pr) * 2F;
                    ps.translate(-0.18F * env, yShift, -0.48F * env + 0.26F * pull);
                    ps.mulPose(Axis.XP.rotationDegrees(-38F * env));
                    ps.mulPose(Axis.ZP.rotationDegrees(-10F * env));
                }
                case RealInteractNetwork.ANIM_CHEST -> {
                    ps.translate(-0.16F * env, yShift + 0.14F * pr * env, -0.46F * env);
                    ps.mulPose(Axis.XP.rotationDegrees((-28F - 24F * pr) * env));
                }
                case RealInteractNetwork.ANIM_CLOSE -> {
                    ps.translate(-0.20F * env, yShift, -0.42F * env);
                    ps.mulPose(Axis.XP.rotationDegrees(-24F * env));
                    ps.mulPose(Axis.YP.rotationDegrees(32F * (1F - pr) * env));
                }
                default -> {
                    ps.translate(-0.20F * env, yShift, -0.42F * env);
                    ps.mulPose(Axis.XP.rotationDegrees(-30F * env));
                    ps.mulPose(Axis.YP.rotationDegrees(-22F * env));
                }
            }
        }

        @SubscribeEvent
        public static void onCommands(RegisterClientCommandsEvent e) {
            e.getDispatcher().register(Commands.literal("ri").executes(ctx -> {
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new AnimConfigScreen()));
                return 1;
            }));
        }
    }
}
