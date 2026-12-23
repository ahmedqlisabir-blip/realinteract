package com.realinteract.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realinteract.RealInteractMod;
import com.realinteract.block.FurnitureBlockEntities.DisplayBE;
import com.realinteract.block.FurnitureBlockEntities.StorageBE;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class FurnitureRenderer {
    private static final ResourceLocation OAK   = new ResourceLocation(RealInteractMod.MODID, "textures/block/oak_wood.png");
    private static final ResourceLocation DARK  = new ResourceLocation(RealInteractMod.MODID, "textures/block/dark_wood.png");
    private static final ResourceLocation METAL = new ResourceLocation(RealInteractMod.MODID, "textures/block/handle_metal.png");

    private static void faceRot(PoseStack ps, Direction dir) {
        ps.translate(0.5F, 0F, 0.5F);
        ps.mulPose(Axis.YP.rotationDegrees(180F - dir.toYRot()));
        ps.translate(-0.5F, 0F, -0.5F);
    }

    private static void box(PoseStack ps, MultiBufferSource buf, ResourceLocation tex,
                            float x1, float y1, float z1, float x2, float y2, float z2, int light, int ov) {
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(tex));
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        // North (-Z)
        quad(vc, m, nm, x2,y1,z1, x1,y1,z1, x1,y2,z1, x2,y2,z1, 0,0,-1, light, ov);
        // South (+Z)
        quad(vc, m, nm, x1,y1,z2, x2,y1,z2, x2,y2,z2, x1,y2,z2, 0,0,1, light, ov);
        // West (-X)
        quad(vc, m, nm, x1,y1,z1, x1,y1,z2, x1,y2,z2, x1,y2,z1, -1,0,0, light, ov);
        // East (+X)
        quad(vc, m, nm, x2,y1,z2, x2,y1,z1, x2,y2,z1, x2,y2,z2, 1,0,0, light, ov);
        // Top (+Y)
        quad(vc, m, nm, x1,y2,z2, x2,y2,z2, x2,y2,z1, x1,y2,z1, 0,1,0, light, ov);
        // Bottom (-Y)
        quad(vc, m, nm, x1,y1,z1, x2,y1,z1, x2,y1,z2, x1,y1,z2, 0,-1,0, light, ov);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nm,
                             float x1,float y1,float z1, float x2,float y2,float z2,
                             float x3,float y3,float z3, float x4,float y4,float z4,
                             float nx,float ny,float nz, int light, int ov) {
        vc.vertex(m, x1,y1,z1).color(255,255,255,255).uv(0,1).overlayCoords(ov).uv2(light).normal(nm,nx,ny,nz).endVertex();
        vc.vertex(m, x2,y2,z2).color(255,255,255,255).uv(1,1).overlayCoords(ov).uv2(light).normal(nm,nx,ny,nz).endVertex();
        vc.vertex(m, x3,y3,z3).color(255,255,255,255).uv(1,0).overlayCoords(ov).uv2(light).normal(nm,nx,ny,nz).endVertex();
        vc.vertex(m, x4,y4,z4).color(255,255,255,255).uv(0,0).overlayCoords(ov).uv2(light).normal(nm,nx,ny,nz).endVertex();
    }

    public static class StorageRenderer implements BlockEntityRenderer<StorageBE> {
        public StorageRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(StorageBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            for (int d = 0; d < 3; d++) {
                float tgt = be.isDrawerOpen(d) ? 1F : 0F;
                be.anim[d] = Mth.lerp(0.18F, be.anim[d], tgt);
            }
            Block b = be.getBlockState().getBlock();
            Direction dir = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);

            ps.pushPose();
            faceRot(ps, dir);
            if (b == RealInteractMod.WARDROBE.get()) {
                // Корпус высокого шкафа (1.5 блока) + внутренняя полка
                box(ps, buf, DARK, 0.06F,0F,0.12F, 0.12F,1.5F,0.92F, light, ov);
                box(ps, buf, DARK, 0.88F,0F,0.12F, 0.94F,1.5F,0.92F, light, ov);
                box(ps, buf, DARK, 0.06F,1.44F,0.12F, 0.94F,1.5F,0.92F, light, ov);
                box(ps, buf, DARK, 0.06F,0F,0.12F, 0.94F,0.06F,0.92F, light, ov);
                box(ps, buf, DARK, 0.06F,0F,0.86F, 0.94F,1.5F,0.92F, light, ov);
                box(ps, buf, OAK,  0.12F,0.72F,0.20F, 0.88F,0.78F,0.86F, light, ov);

                float ang = be.anim[0] * 95F;
                // Левая дверца (петля x=0.10, z=0.13)
                ps.pushPose();
                ps.translate(0.10F, 0F, 0.13F);
                ps.mulPose(Axis.YP.rotationDegrees(ang));
                box(ps, buf, OAK,   0F,0.06F,-0.04F, 0.39F,1.44F,0.02F, light, ov);
                box(ps, buf, METAL, 0.32F,0.62F,-0.08F, 0.36F,0.86F,-0.04F, light, ov);
                ps.popPose();
                // Правая дверца (петля x=0.90, z=0.13)
                ps.pushPose();
                ps.translate(0.90F, 0F, 0.13F);
                ps.mulPose(Axis.YP.rotationDegrees(-ang));
                box(ps, buf, OAK,   -0.39F,0.06F,-0.04F, 0F,1.44F,0.02F, light, ov);
                box(ps, buf, METAL, -0.36F,0.62F,-0.08F, -0.32F,0.86F,-0.04F, light, ov);
                ps.popPose();

            } else if (b == RealInteractMod.NIGHTSTAND.get()) {
                box(ps, buf, DARK, 0.12F,0F,0.14F, 0.88F,0.75F,0.88F, light, ov);
                float pull = be.anim[0] * 0.40F;
                ps.pushPose();
                ps.translate(0F, 0F, -pull);
                box(ps, buf, OAK,   0.16F,0.34F,0.10F, 0.84F,0.62F,0.58F, light, ov);
                box(ps, buf, METAL, 0.38F,0.46F,0.06F, 0.62F,0.52F,0.10F, light, ov);
                ps.popPose();

            } else if (b == RealInteractMod.DRESSER.get()) {
                box(ps, buf, DARK, 0.06F,0F,0.14F, 0.94F,0.88F,0.88F, light, ov);
                for (int d = 0; d < 3; d++) {
                    float y1 = 0.06F + d * 0.27F, y2 = y1 + 0.22F;
                    float pull = be.anim[d] * 0.42F;
                    ps.pushPose();
                    ps.translate(0F, 0F, -pull);
                    box(ps, buf, OAK,   0.10F,y1,0.10F, 0.90F,y2,0.56F, light, ov);
                    box(ps, buf, METAL, 0.38F,(y1+y2)/2F-0.02F,0.06F, 0.62F,(y1+y2)/2F+0.03F,0.10F, light, ov);
                    ps.popPose();
                }
            }
            ps.popPose();
        }
    }

    public static class DisplayRenderer implements BlockEntityRenderer<DisplayBE> {
        public DisplayRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(DisplayBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            Block b = be.getBlockState().getBlock();
            Direction dir = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            ps.pushPose();
            faceRot(ps, dir);
            if (b == RealInteractMod.SHELF.get()) {
                box(ps, buf, DARK, 0.06F,0F,0.84F, 0.94F,1F,0.96F, light, ov);
                box(ps, buf, OAK,  0.06F,0.12F,0.56F, 0.94F,0.20F,0.84F, light, ov);
                box(ps, buf, OAK,  0.06F,0.62F,0.56F, 0.94F,0.70F,0.84F, light, ov);
                renderItem(be.items.get(0), ps, buf, light, ov, 0.5F, 0.36F, 0.68F, 0.42F);
                renderItem(be.items.get(1), ps, buf, light, ov, 0.5F, 0.86F, 0.68F, 0.42F);
            } else {
                box(ps, buf, OAK,  0F,0.82F,0F, 1F,1F,1F, light, ov);
                box(ps, buf, DARK, 0.06F,0F,0.06F, 0.18F,0.82F,0.18F, light, ov);
                box(ps, buf, DARK, 0.82F,0F,0.06F, 0.94F,0.82F,0.18F, light, ov);
                box(ps, buf, DARK, 0.06F,0F,0.82F, 0.18F,0.82F,0.94F, light, ov);
                box(ps, buf, DARK, 0.82F,0F,0.82F, 0.94F,0.82F,0.94F, light, ov);
                renderItem(be.items.get(0), ps, buf, light, ov, 0.5F, 1.15F, 0.5F, 0.48F);
            }
            ps.popPose();
        }

        private void renderItem(ItemStack s, PoseStack ps, MultiBufferSource buf, int light, int ov,
                                float x, float y, float z, float scale) {
            if (s.isEmpty()) return;
            ps.pushPose();
            ps.translate(x, y, z);
            ps.scale(scale, scale, scale);
            Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, ov, ps, buf, null, 0);
            ps.popPose();
        }
    }
}
