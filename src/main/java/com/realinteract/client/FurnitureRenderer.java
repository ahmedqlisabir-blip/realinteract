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
    private static final ResourceLocation PANEL = new ResourceLocation(RealInteractMod.MODID, "textures/block/panel_wood.png");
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
        quad(vc, m, nm, x2,y1,z1, x1,y1,z1, x1,y2,z1, x2,y2,z1, 0,0,-1, light, ov);
        quad(vc, m, nm, x1,y1,z2, x2,y1,z2, x2,y2,z2, x1,y2,z2, 0,0,1, light, ov);
        quad(vc, m, nm, x1,y1,z1, x1,y1,z2, x1,y2,z2, x1,y2,z1, -1,0,0, light, ov);
        quad(vc, m, nm, x2,y1,z2, x2,y1,z1, x2,y2,z1, x2,y2,z2, 1,0,0, light, ov);
        quad(vc, m, nm, x1,y2,z2, x2,y2,z2, x2,y2,z1, x1,y2,z1, 0,1,0, light, ov);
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

    private static void drawerHandle(PoseStack ps, MultiBufferSource buf, float cx, float cy, float zFront, int light, int ov) {
        box(ps, buf, METAL, cx - 0.10F, cy - 0.015F, zFront - 0.03F, cx - 0.07F, cy + 0.015F, zFront, light, ov);
        box(ps, buf, METAL, cx + 0.07F, cy - 0.015F, zFront - 0.03F, cx + 0.10F, cy + 0.015F, zFront, light, ov);
        box(ps, buf, METAL, cx - 0.12F, cy - 0.020F, zFront - 0.055F, cx + 0.12F, cy + 0.020F, zFront - 0.028F, light, ov);
    }

    private static void cornerFeet(PoseStack ps, MultiBufferSource buf, float x1, float x2, float z1, float z2, float h, int light, int ov) {
        float fw = 0.08F;
        box(ps, buf, DARK, x1, 0F, z1, x1 + fw, h, z1 + fw, light, ov);
        box(ps, buf, DARK, x2 - fw, 0F, z1, x2, h, z1 + fw, light, ov);
        box(ps, buf, DARK, x1, 0F, z2 - fw, x1 + fw, h, z2, light, ov);
        box(ps, buf, DARK, x2 - fw, 0F, z2 - fw, x2, h, z2, light, ov);
    }

    public static class StorageRenderer implements BlockEntityRenderer<StorageBE> {
        public StorageRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(StorageBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            for (int d = 0; d < 3; d++) {
                be.anim[d] = Mth.lerp(0.16F, be.anim[d], be.isDrawerOpen(d) ? 1F : 0F);
            }
            Block b = be.getBlockState().getBlock();
            Direction dir = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);

            ps.pushPose();
            faceRot(ps, dir);
            if (b == RealInteractMod.WARDROBE.get()) {
                // Ножки + корпус + боковые панели + полки + перекладина + резной карниз
                cornerFeet(ps, buf, 0.07F, 0.93F, 0.14F, 0.90F, 0.09F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.09F, 0.14F, 0.13F, 1.44F, 0.90F, light, ov);
                box(ps, buf, DARK, 0.87F, 0.09F, 0.14F, 0.94F, 1.44F, 0.90F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.09F, 0.84F, 0.94F, 1.44F, 0.90F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.09F, 0.14F, 0.94F, 0.15F, 0.90F, light, ov);
                box(ps, buf, DARK, 0.06F, 1.38F, 0.14F, 0.94F, 1.44F, 0.90F, light, ov);
                // Выступающий карниз сверху и декоративный плинтус снизу
                box(ps, buf, OAK,  0.04F, 1.44F, 0.10F, 0.96F, 1.49F, 0.92F, light, ov);
                box(ps, buf, DARK, 0.01F, 1.49F, 0.07F, 0.99F, 1.54F, 0.94F, light, ov);
                box(ps, buf, DARK, 0.05F, 0.07F, 0.12F, 0.95F, 0.10F, 0.91F, light, ov);
                // Внутренние полки и латунная перекладина для вешалок
                box(ps, buf, OAK,   0.13F, 0.48F, 0.22F, 0.87F, 0.53F, 0.84F, light, ov);
                box(ps, buf, OAK,   0.13F, 0.86F, 0.22F, 0.87F, 0.91F, 0.84F, light, ov);
                box(ps, buf, METAL, 0.13F, 1.24F, 0.48F, 0.87F, 1.28F, 0.52F, light, ov);

                float ang = be.anim[0] * 98F;
                // Левая филёнчатая дверца + вертикальная латунная ручка
                ps.pushPose();
                ps.translate(0.11F, 0F, 0.14F);
                ps.mulPose(Axis.YP.rotationDegrees(ang));
                box(ps, buf, PANEL, 0F, 0.14F, -0.045F, 0.38F, 1.39F, 0.005F, light, ov);
                box(ps, buf, METAL, 0.31F, 0.70F, -0.068F, 0.34F, 0.725F, -0.045F, light, ov);
                box(ps, buf, METAL, 0.31F, 0.855F, -0.068F, 0.34F, 0.88F, -0.045F, light, ov);
                box(ps, buf, METAL, 0.305F, 0.69F, -0.092F, 0.345F, 0.89F, -0.066F, light, ov);
                ps.popPose();
                // Правая филёнчатая дверца + ручка
                ps.pushPose();
                ps.translate(0.89F, 0F, 0.14F);
                ps.mulPose(Axis.YP.rotationDegrees(-ang));
                box(ps, buf, PANEL, -0.38F, 0.14F, -0.045F, 0F, 1.39F, 0.005F, light, ov);
                box(ps, buf, METAL, -0.34F, 0.70F, -0.068F, -0.31F, 0.725F, -0.045F, light, ov);
                box(ps, buf, METAL, -0.34F, 0.855F, -0.068F, -0.31F, 0.88F, -0.045F, light, ov);
                box(ps, buf, METAL, -0.345F, 0.69F, -0.092F, -0.305F, 0.89F, -0.066F, light, ov);
                ps.popPose();

            } else if (b == RealInteractMod.NIGHTSTAND.get()) {
                // Изящная тумбочка на 4 ножках с открытой нижней полкой и выступающей столешницей
                box(ps, buf, DARK, 0.14F, 0F, 0.16F, 0.21F, 0.68F, 0.23F, light, ov);
                box(ps, buf, DARK, 0.79F, 0F, 0.16F, 0.86F, 0.68F, 0.23F, light, ov);
                box(ps, buf, DARK, 0.14F, 0F, 0.79F, 0.21F, 0.68F, 0.86F, light, ov);
                box(ps, buf, DARK, 0.79F, 0F, 0.79F, 0.86F, 0.68F, 0.86F, light, ov);
                box(ps, buf, DARK, 0.14F, 0.36F, 0.21F, 0.20F, 0.68F, 0.81F, light, ov);
                box(ps, buf, DARK, 0.80F, 0.36F, 0.21F, 0.86F, 0.68F, 0.81F, light, ov);
                box(ps, buf, DARK, 0.14F, 0.36F, 0.80F, 0.86F, 0.68F, 0.86F, light, ov);
                box(ps, buf, DARK, 0.14F, 0.35F, 0.16F, 0.86F, 0.40F, 0.86F, light, ov);
                box(ps, buf, OAK,  0.18F, 0.16F, 0.20F, 0.82F, 0.21F, 0.82F, light, ov);
                // Выступающая столешница
                box(ps, buf, OAK,  0.11F, 0.68F, 0.12F, 0.89F, 0.71F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.08F, 0.71F, 0.09F, 0.92F, 0.76F, 0.92F, light, ov);

                float pull = be.anim[0] * 0.40F;
                ps.pushPose();
                ps.translate(0F, 0F, -pull);
                box(ps, buf, OAK,   0.20F, 0.41F, 0.18F, 0.80F, 0.62F, 0.66F, light, ov);
                box(ps, buf, PANEL, 0.19F, 0.40F, 0.13F, 0.81F, 0.67F, 0.18F, light, ov);
                drawerHandle(ps, buf, 0.50F, 0.535F, 0.13F, light, ov);
                ps.popPose();

            } else if (b == RealInteractMod.DRESSER.get()) {
                // Комод на ножках с выступающей столешницей и 3 независимыми филёнчатыми ящиками
                cornerFeet(ps, buf, 0.06F, 0.94F, 0.15F, 0.89F, 0.08F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.08F, 0.16F, 0.12F, 0.88F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.88F, 0.08F, 0.16F, 0.94F, 0.88F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.08F, 0.83F, 0.94F, 0.88F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.08F, 0.16F, 0.94F, 0.12F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.06F, 0.84F, 0.16F, 0.94F, 0.88F, 0.89F, light, ov);
                box(ps, buf, OAK,  0.03F, 0.88F, 0.10F, 0.97F, 0.91F, 0.92F, light, ov);
                box(ps, buf, DARK, 0.01F, 0.91F, 0.08F, 0.99F, 0.96F, 0.94F, light, ov);

                for (int d = 0; d < 3; d++) {
                    float y1 = 0.13F + d * 0.24F, y2 = y1 + 0.21F;
                    float pull = be.anim[d] * 0.42F;
                    ps.pushPose();
                    ps.translate(0F, 0F, -pull);
                    box(ps, buf, OAK,   0.13F, y1 + 0.01F, 0.17F, 0.87F, y2 - 0.02F, 0.68F, light, ov);
                    box(ps, buf, PANEL, 0.12F, y1, 0.12F, 0.88F, y2, 0.17F, light, ov);
                    drawerHandle(ps, buf, 0.50F, (y1 + y2) / 2F, 0.12F, light, ov);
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
                // Полка с боковыми стойками, карнизом и кронштейнами
                box(ps, buf, DARK, 0.06F, 0F, 0.88F, 0.94F, 1.0F, 0.96F, light, ov);
                box(ps, buf, DARK, 0.06F, 0F, 0.56F, 0.12F, 0.94F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.88F, 0F, 0.56F, 0.94F, 0.94F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.03F, 0.94F, 0.52F, 0.97F, 1.0F, 0.98F, light, ov);
                box(ps, buf, OAK,  0.12F, 0.14F, 0.56F, 0.88F, 0.21F, 0.88F, light, ov);
                box(ps, buf, OAK,  0.12F, 0.60F, 0.56F, 0.88F, 0.67F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.14F, 0.08F, 0.62F, 0.20F, 0.14F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.80F, 0.08F, 0.62F, 0.86F, 0.14F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.14F, 0.54F, 0.62F, 0.20F, 0.60F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.80F, 0.54F, 0.62F, 0.86F, 0.60F, 0.88F, light, ov);
                renderItem(be.items.get(0), ps, buf, light, ov, 0.5F, 0.37F, 0.70F, 0.42F);
                renderItem(be.items.get(1), ps, buf, light, ov, 0.5F, 0.82F, 0.70F, 0.42F);
            } else {
                // Стол с царгой (подстольем), выступающей столешницей и латунными колпачками на ножках
                box(ps, buf, OAK,   0F, 0.88F, 0F, 1F, 0.98F, 1F, light, ov);
                box(ps, buf, DARK,  0.07F, 0.76F, 0.07F, 0.93F, 0.88F, 0.93F, light, ov);
                box(ps, buf, DARK,  0.07F, 0.05F, 0.07F, 0.18F, 0.76F, 0.18F, light, ov);
                box(ps, buf, DARK,  0.82F, 0.05F, 0.07F, 0.93F, 0.76F, 0.18F, light, ov);
                box(ps, buf, DARK,  0.07F, 0.05F, 0.82F, 0.18F, 0.76F, 0.93F, light, ov);
                box(ps, buf, DARK,  0.82F, 0.05F, 0.82F, 0.93F, 0.76F, 0.93F, light, ov);
                box(ps, buf, METAL, 0.065F, 0F, 0.065F, 0.185F, 0.05F, 0.185F, light, ov);
                box(ps, buf, METAL, 0.815F, 0F, 0.065F, 0.935F, 0.05F, 0.185F, light, ov);
                box(ps, buf, METAL, 0.065F, 0F, 0.815F, 0.185F, 0.05F, 0.935F, light, ov);
                box(ps, buf, METAL, 0.815F, 0F, 0.815F, 0.935F, 0.05F, 0.935F, light, ov);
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
