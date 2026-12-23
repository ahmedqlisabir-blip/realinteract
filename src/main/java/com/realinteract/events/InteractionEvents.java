package com.realinteract.events;

import com.realinteract.RealInteractMod;
import com.realinteract.block.FurnitureBlockEntities.StorageBE;
import com.realinteract.network.RealInteractNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber(modid = RealInteractMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class InteractionEvents {
    private static class PendingOpen {
        ServerPlayer sp; BlockPos pos; int drawer; boolean full27; String title; int ticks;
        PendingOpen(ServerPlayer sp, BlockPos pos, int drawer, boolean full27, String title, int ticks) {
            this.sp = sp; this.pos = pos; this.drawer = drawer; this.full27 = full27; this.title = title; this.ticks = ticks;
        }
    }
    private record ActiveDrawer(BlockPos pos, int drawer) {}

    private static final List<PendingOpen> PENDING = new ArrayList<>();
    private static final Map<UUID, ActiveDrawer> ACTIVE = new HashMap<>();

    public static void queueStorageOpen(ServerPlayer sp, BlockPos pos, int drawer, boolean full27,
                                        String title, byte animKind, float targetY) {
        PENDING.removeIf(p -> p.sp.getUUID().equals(sp.getUUID()));
        RealInteractNetwork.broadcastAnim(sp, animKind, targetY, 16);
        if (sp.level().getBlockEntity(pos) instanceof StorageBE be) {
            be.openDrawer(drawer);
            PENDING.add(new PendingOpen(sp, pos, drawer, full27, title, 6)); // открывает меню через 0.3с после начала движения руки
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        Iterator<PendingOpen> it = PENDING.iterator();
        while (it.hasNext()) {
            PendingOpen po = it.next();
            po.ticks--;
            if (po.ticks <= 0) {
                it.remove();
                if (!po.sp.hasDisconnected() && po.sp.level().getBlockEntity(po.pos) instanceof StorageBE be) {
                    ACTIVE.put(po.sp.getUUID(), new ActiveDrawer(po.pos, po.drawer));
                    be.openMenuFor(po.sp, po.drawer, po.full27, po.title);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onCloseContainer(PlayerContainerEvent.Close e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        ActiveDrawer ad = ACTIVE.remove(sp.getUUID());
        if (ad != null) {
            if (sp.level().getBlockEntity(ad.pos) instanceof StorageBE be) be.closeDrawer(ad.drawer);
            RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_CLOSE, 0.85F, 12);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        PENDING.removeIf(p -> p.sp.getUUID().equals(id));
        ActiveDrawer ad = ACTIVE.remove(id);
        if (ad != null && e.getEntity().level().getBlockEntity(ad.pos) instanceof StorageBE be) be.closeDrawer(ad.drawer);
    }

    // Анимации для ванильных блоков (сундуки, бочки, двери, люки, кровати, рычаги/кнопки)
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        Block b = e.getLevel().getBlockState(e.getPos()).getBlock();
        float relY = (float) (e.getHitVec().getLocation().y - sp.getY());

        if (b instanceof ChestBlock || b instanceof BarrelBlock || b instanceof EnderChestBlock) {
            RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_CHEST, relY, 16);
        } else if (b instanceof DoorBlock) {
            RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_DOOR, relY, 14);
        } else if (b instanceof TrapDoorBlock) {
            RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_TRAPDOOR, relY, 14);
        } else if (b instanceof BedBlock) {
            RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_BED, relY, 18);
        } else if (b instanceof LeverBlock || b instanceof ButtonBlock || b instanceof CraftingTableBlock || b instanceof AbstractFurnaceBlock) {
            RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_DOOR, relY, 12);
        }
    }
}
