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
    private static final ResourceLocation OAK     = new ResourceLocation(RealInteractMod.MODID, "textures/block/oak_wood.png");
    private static final ResourceLocation DARK    = new ResourceLocation(RealInteractMod.MODID, "textures/block/dark_wood.png");
    private static final ResourceLocation PANEL   = new ResourceLocation(RealInteractMod.MODID, "textures/block/panel_wood.png");
    private static final ResourceLocation METAL   = new ResourceLocation(RealInteractMod.MODID, "textures/block/handle_metal.png");
    private static final ResourceLocation CUSHION = new ResourceLocation(RealInteractMod.MODID, "textures/block/cushion.png");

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
        box(ps, buf, METAL, cx - 0.11F, cy - 0.015F, zFront - 0.03F, cx - 0.08F, cy + 0.015F, zFront, light, ov);
        box(ps, buf, METAL, cx + 0.08F, cy - 0.015F, zFront - 0.03F, cx + 0.11F, cy + 0.015F, zFront, light, ov);
        box(ps, buf, METAL, cx - 0.13F, cy - 0.020F, zFront - 0.055F, cx + 0.13F, cy + 0.020F, zFront - 0.028F, light, ov);
    }

    private static void cornerFeet(PoseStack ps, MultiBufferSource buf, float x1, float x2, float z1, float z2, float h, int light, int ov) {
        float fw = 0.08F;
        box(ps, buf, DARK, x1, 0F, z1, x1 + fw, h, z1 + fw, light, ov);
        box(ps, buf, DARK, x2 - fw, 0F, z1, x2, h, z1 + fw, light, ov);
        box(ps, buf, DARK, x1, 0F, z2 - fw, x1 + fw, h, z2, light, ov);
        box(ps, buf, DARK, x2 - fw, 0F, z2 - fw, x2, h, z2, light, ov);
    }

    private static void drawWardrobeDoor(PoseStack ps, MultiBufferSource buf, boolean right, int light, int ov) {
        float x1 = right ? -0.42F : 0F;
        float x2 = right ? 0F : 0.42F;
        // Рама дверцы (верх, низ, 2 стойки, средняя поперечина)
        box(ps, buf, DARK, x1, 0.15F, -0.045F, x2, 0.21F, 0.005F, light, ov);
        box(ps, buf, DARK, x1, 1.85F, -0.045F, x2, 1.91F, 0.005F, light, ov);
        box(ps, buf, DARK, x1, 0.90F, -0.045F, x2, 0.97F, 0.005F, light, ov);
        box(ps, buf, DARK, x1, 0.21F, -0.045F, x1 + 0.055F, 1.85F, 0.005F, light, ov);
        box(ps, buf, DARK, x2 - 0.055F, 0.21F, -0.045F, x2, 1.85F, 0.005F, light, ov);
        // Две раздельные филёнки (нижняя и верхняя — не растягиваются!)
        box(ps, buf, PANEL, x1 + 0.05F, 0.21F, -0.036F, x2 - 0.05F, 0.90F, -0.003F, light, ov);
        box(ps, buf, PANEL, x1 + 0.05F, 0.97F, -0.036F, x2 - 0.05F, 1.85F, -0.003F, light, ov);
        // Латунные петли на наружном крае
        float hx = right ? -0.015F : -0.01F;
        box(ps, buf, METAL, hx, 0.36F, -0.052F, hx + 0.025F, 0.46F, 0.005F, light, ov);
        box(ps, buf, METAL, hx, 1.56F, -0.052F, hx + 0.025F, 1.66F, 0.005F, light, ov);
        // Вертикальная латунная ручка на 2 стойках
        float rx = right ? -0.36F : 0.33F;
        box(ps, buf, METAL, rx, 0.94F, -0.068F, rx + 0.03F, 0.965F, -0.045F, light, ov);
        box(ps, buf, METAL, rx, 1.135F, -0.068F, rx + 0.03F, 1.16F, -0.045F, light, ov);
        box(ps, buf, METAL, rx - 0.006F, 0.92F, -0.095F, rx + 0.036F, 1.18F, -0.066F, light, ov);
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
                // Высокий антикварный шкаф (2.08 блока — выше игрока!)
                cornerFeet(ps, buf, 0.04F, 0.96F, 0.14F, 0.94F, 0.10F, light, ov);
                box(ps, buf, DARK, 0.02F, 0.09F, 0.12F, 0.98F, 0.14F, 0.95F, light, ov); // нижний цоколь
                box(ps, buf, DARK, 0.03F, 0.14F, 0.14F, 0.09F, 1.94F, 0.94F, light, ov); // левая стенка
                box(ps, buf, DARK, 0.91F, 0.14F, 0.14F, 0.97F, 1.94F, 0.94F, light, ov); // правая стенка
                box(ps, buf, DARK, 0.03F, 0.14F, 0.87F, 0.97F, 1.94F, 0.94F, light, ov); // задняя стенка
                box(ps, buf, DARK, 0.03F, 0.14F, 0.14F, 0.97F, 0.20F, 0.94F, light, ov); // пол
                box(ps, buf, DARK, 0.03F, 1.88F, 0.14F, 0.97F, 1.94F, 0.94F, light, ov); // потолок
                // Центральная планка-притвор позади шва (чтобы сквозь закрытые дверцы не просвечивало!)
                box(ps, buf, DARK, 0.485F, 0.16F, 0.145F, 0.515F, 1.90F, 0.18F, light, ov);
                // Многоступенчатый резной карниз сверху
                box(ps, buf, OAK,  0.01F, 1.94F, 0.09F, 0.99F, 1.99F, 0.96F, light, ov);
                box(ps, buf, DARK, -0.02F, 1.99F, 0.06F, 1.02F, 2.04F, 0.98F, light, ov);
                box(ps, buf, OAK,  0.03F, 2.04F, 0.10F, 0.97F, 2.08F, 0.95F, light, ov);
                // Внутренность: 2 полки, стопка ткани, перекладина и 2 вешалки!
                box(ps, buf, OAK,     0.09F, 0.56F, 0.24F, 0.91F, 0.61F, 0.87F, light, ov);
                box(ps, buf, CUSHION, 0.18F, 0.61F, 0.36F, 0.46F, 0.71F, 0.72F, light, ov);
                box(ps, buf, OAK,     0.20F, 0.71F, 0.38F, 0.44F, 0.78F, 0.70F, light, ov);
                box(ps, buf, OAK,     0.09F, 1.66F, 0.24F, 0.91F, 1.71F, 0.87F, light, ov);
                box(ps, buf, METAL,   0.09F, 1.50F, 0.48F, 0.91F, 1.54F, 0.52F, light, ov);
                box(ps, buf, METAL,   0.26F, 1.40F, 0.49F, 0.29F, 1.52F, 0.51F, light, ov);
                box(ps, buf, DARK,    0.20F, 1.36F, 0.38F, 0.35F, 1.40F, 0.62F, light, ov);
                box(ps, buf, METAL,   0.64F, 1.40F, 0.49F, 0.67F, 1.52F, 0.51F, light, ov);
                box(ps, buf, DARK,    0.58F, 1.36F, 0.38F, 0.73F, 1.40F, 0.62F, light, ov);

                float ang = be.anim[0] * 100F;
                ps.pushPose();
                ps.translate(0.08F, 0F, 0.14F);
                ps.mulPose(Axis.YP.rotationDegrees(ang));
                drawWardrobeDoor(ps, buf, false, light, ov);
                ps.popPose();

                ps.pushPose();
                ps.translate(0.92F, 0F, 0.14F);
                ps.mulPose(Axis.YP.rotationDegrees(-ang));
                drawWardrobeDoor(ps, buf, true, light, ov);
                ps.popPose();

            } else if (b == RealInteractMod.NIGHTSTAND.get()) {
                // Тумбочка ровно до половины тела игрока (0.94 блока!)
                box(ps, buf, DARK, 0.11F, 0F, 0.13F, 0.19F, 0.85F, 0.21F, light, ov);
                box(ps, buf, DARK, 0.81F, 0F, 0.13F, 0.89F, 0.85F, 0.21F, light, ov);
                box(ps, buf, DARK, 0.11F, 0F, 0.81F, 0.19F, 0.85F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.81F, 0F, 0.81F, 0.89F, 0.85F, 0.89F, light, ov);
                box(ps, buf, METAL, 0.105F, 0F, 0.125F, 0.195F, 0.05F, 0.215F, light, ov);
                box(ps, buf, METAL, 0.805F, 0F, 0.125F, 0.895F, 0.05F, 0.215F, light, ov);
                box(ps, buf, METAL, 0.105F, 0F, 0.805F, 0.195F, 0.05F, 0.895F, light, ov);
                box(ps, buf, METAL, 0.805F, 0F, 0.805F, 0.895F, 0.05F, 0.895F, light, ov);
                // Корпус ящика и открытая нижняя полка
                box(ps, buf, DARK, 0.11F, 0.46F, 0.18F, 0.17F, 0.85F, 0.83F, light, ov);
                box(ps, buf, DARK, 0.83F, 0.46F, 0.18F, 0.89F, 0.85F, 0.83F, light, ov);
                box(ps, buf, DARK, 0.11F, 0.46F, 0.81F, 0.89F, 0.85F, 0.89F, light, ov);
                box(ps, buf, DARK, 0.11F, 0.45F, 0.13F, 0.89F, 0.50F, 0.89F, light, ov);
                box(ps, buf, OAK,  0.15F, 0.20F, 0.17F, 0.85F, 0.25F, 0.85F, light, ov);
                // Двойная выступающая столешница
                box(ps, buf, OAK,  0.08F, 0.85F, 0.09F, 0.92F, 0.89F, 0.92F, light, ov);
                box(ps, buf, DARK, 0.05F, 0.89F, 0.06F, 0.95F, 0.94F, 0.95F, light, ov);

                float pull = be.anim[0] * 0.42F;
                ps.pushPose();
                ps.translate(0F, 0F, -pull);
                box(ps, buf, OAK,   0.18F, 0.52F, 0.16F, 0.82F, 0.79F, 0.72F, light, ov);
                box(ps, buf, PANEL, 0.16F, 0.51F, 0.11F, 0.84F, 0.84F, 0.16F, light, ov);
                drawerHandle(ps, buf, 0.50F, 0.675F, 0.11F, light, ov);
                ps.popPose();

            } else if (b == RealInteractMod.DRESSER.get()) {
                // Солидный комод (1.04 блока) с 3 независимыми ящиками
                cornerFeet(ps, buf, 0.04F, 0.96F, 0.14F, 0.91F, 0.09F, light, ov);
                box(ps, buf, DARK, 0.04F, 0.09F, 0.14F, 0.11F, 0.94F, 0.91F, light, ov);
                box(ps, buf, DARK, 0.89F, 0.09F, 0.14F, 0.96F, 0.94F, 0.91F, light, ov);
                box(ps, buf, DARK, 0.04F, 0.09F, 0.84F, 0.96F, 0.94F, 0.91F, light, ov);
                box(ps, buf, DARK, 0.04F, 0.09F, 0.14F, 0.96F, 0.14F, 0.91F, light, ov);
                box(ps, buf, DARK, 0.04F, 0.90F, 0.14F, 0.96F, 0.94F, 0.91F, light, ov);
                // Двойная выступающая столешница
                box(ps, buf, OAK,  0.02F, 0.94F, 0.09F, 0.98F, 0.99F, 0.94F, light, ov);
                box(ps, buf, DARK, 0.00F, 0.99F, 0.06F, 1.00F, 1.04F, 0.96F, light, ov);

                for (int d = 0; d < 3; d++) {
                    float y1 = 0.16F + d * 0.25F, y2 = y1 + 0.22F;
                    float pull = be.anim[d] * 0.44F;
                    ps.pushPose();
                    ps.translate(0F, 0F, -pull);
                    box(ps, buf, OAK,   0.12F, y1 + 0.01F, 0.16F, 0.88F, y2 - 0.02F, 0.72F, light, ov);
                    box(ps, buf, PANEL, 0.10F, y1, 0.11F, 0.90F, y2, 0.16F, light, ov);
                    drawerHandle(ps, buf, 0.50F, (y1 + y2) / 2F, 0.11F, light, ov);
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
                box(ps, buf, DARK, 0.04F, 0F, 0.88F, 0.96F, 0.96F, 0.96F, light, ov);
                box(ps, buf, DARK, 0.04F, 0F, 0.54F, 0.11F, 0.96F, 0.88F, light, ov);
                box(ps, buf, DARK, 0.89F, 0F, 0.54F, 0.96F, 0.96F, 0.88F, light, ov);
                box(ps, buf, OAK,  0.02F, 0.96F, 0.51F, 0.98F, 1.00F, 0.98F, light, ov);
                box(ps, buf, DARK, 0.00F, 1.00F, 0.49F, 1.00F, 1.04F, 1.00F, light, ov);
                box(ps, buf, OAK,  0.11F, 0.14F, 0.54F, 0.89F, 0.21F, 0.88F, light, ov);
                box(ps, buf, OAK,  0.11F, 0.58F, 0.54F, 0.89F, 0.65F, 0.88F, light, ov);
                // Декоративные книжки по бокам
                box(ps, buf, CUSHION, 0.13F, 0.21F, 0.62F, 0.19F, 0.43F, 0.84F, light, ov);
                box(ps, buf, DARK,    0.20F, 0.21F, 0.64F, 0.25F, 0.40F, 0.84F, light, ov);
                box(ps, buf, METAL,   0.78F, 0.65F, 0.63F, 0.84F, 0.85F, 0.84F, light, ov);
                box(ps, buf, CUSHION, 0.85F, 0.65F, 0.65F, 0.89F, 0.82F, 0.84F, light, ov);
                renderItem(be.items.get(0), ps, buf, light, ov, 0.52F, 0.37F, 0.68F, 0.42F);
                renderItem(be.items.get(1), ps, buf, light, ov, 0.48F, 0.81F, 0.68F, 0.42F);
            } else {
                // Солидный стол с царгой, перемычками между ножками и латунными колпачками
                box(ps, buf, OAK,   0F, 0.90F, 0F, 1F, 0.99F, 1F, light, ov);
                box(ps, buf, DARK,  0.07F, 0.78F, 0.07F, 0.93F, 0.90F, 0.93F, light, ov);
                box(ps, buf, DARK,  0.07F, 0.05F, 0.07F, 0.18F, 0.78F, 0.18F, light, ov);
                box(ps, buf, DARK,  0.82F, 0.05F, 0.07F, 0.93F, 0.78F, 0.18F, light, ov);
                box(ps, buf, DARK,  0.07F, 0.05F, 0.82F, 0.18F, 0.78F, 0.93F, light, ov);
                box(ps, buf, DARK,  0.82F, 0.05F, 0.82F, 0.93F, 0.78F, 0.93F, light, ov);
                // Перемычки между ножками снизу
                box(ps, buf, DARK,  0.18F, 0.22F, 0.10F, 0.82F, 0.28F, 0.15F, light, ov);
                box(ps, buf, DARK,  0.18F, 0.22F, 0.85F, 0.82F, 0.28F, 0.90F, light, ov);
                box(ps, buf, DARK,  0.10F, 0.22F, 0.18F, 0.15F, 0.28F, 0.82F, light, ov);
                box(ps, buf, DARK,  0.85F, 0.22F, 0.18F, 0.90F, 0.28F, 0.82F, light, ov);
                // Латунные колпачки
                box(ps, buf, METAL, 0.065F, 0F, 0.065F, 0.185F, 0.05F, 0.185F, light, ov);
                box(ps, buf, METAL, 0.815F, 0F, 0.065F, 0.935F, 0.05F, 0.185F, light, ov);
                box(ps, buf, METAL, 0.065F, 0F, 0.815F, 0.185F, 0.05F, 0.935F, light, ov);
                box(ps, buf, METAL, 0.815F, 0F, 0.815F, 0.935F, 0.05F, 0.935F, light, ov);
                renderItem(be.items.get(0), ps, buf, light, ov, 0.5F, 1.16F, 0.5F, 0.48F);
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
