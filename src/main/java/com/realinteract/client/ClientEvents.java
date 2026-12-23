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
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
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

        // Анимация руки от ПЕРВОГО лица при открытии шкафа/ящиков/сундуков/дверей
        @SubscribeEvent
        public static void onRenderHand(RenderHandEvent e) {
            if (!AnimConfig.INSTANCE.interact || e.getHand() != InteractionHand.MAIN_HAND) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            ActiveInteract ai = ClientAnimState.get(mc.player.getUUID());
            if (ai == null) return;
            float pr = ai.progress(e.getPartialTick());
            float env = Mth.sin(pr * (float) Math.PI);
            PoseStack ps = e.getPoseStack();
            float reach = (ai.kind == RealInteractNetwork.ANIM_DRAWER) ? (0.35F * (1F - Math.abs(pr * 2F - 1F))) : (0.38F * env);
            float yShift = (ai.targetY < 0.85F) ? -0.22F * env : (ai.targetY > 1.45F ? 0.22F * env : 0F);
            ps.translate(-0.18F * env, yShift, -reach);
            ps.mulPose(Axis.XP.rotationDegrees(-26F * env));
            if (ai.kind == RealInteractNetwork.ANIM_WARDROBE) ps.mulPose(Axis.YP.rotationDegrees(-28F * env));
            else if (ai.kind == RealInteractNetwork.ANIM_CLOSE) ps.mulPose(Axis.YP.rotationDegrees(22F * env));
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
