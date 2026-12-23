package com.realinteract.block;

import com.realinteract.RealInteractMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class FurnitureBlockEntities {

    public static class StorageBE extends BlockEntity {
        public final NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        public final int[] openCounts = new int[3];
        public int openMask = 0;
        public final float[] anim = new float[3];

        public StorageBE(BlockPos pos, BlockState state) {
            super(RealInteractMod.STORAGE_BE.get(), pos, state);
        }

        public boolean isDrawerOpen(int d) { return (openMask & (1 << d)) != 0; }

        public void openDrawer(int d) {
            if (level == null || level.isClientSide || d < 0 || d > 2) return;
            openCounts[d]++;
            int next = openMask | (1 << d);
            if (next != openMask) {
                openMask = next;
                level.playSound(null, worldPosition, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.7F, 1.0F + d * 0.1F);
                sync();
            }
        }

        public void closeDrawer(int d) {
            if (level == null || level.isClientSide || d < 0 || d > 2) return;
            openCounts[d] = Math.max(0, openCounts[d] - 1);
            if (openCounts[d] == 0) {
                openMask &= ~(1 << d);
                level.playSound(null, worldPosition, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.7F, 0.95F + d * 0.1F);
                sync();
            }
        }

        public void openMenuFor(ServerPlayer sp, int drawer, boolean full27, String title) {
            int offset = full27 ? 0 : drawer * 9;
            int size = full27 ? 27 : 9;
            Container slice = new SliceContainer(this, offset, size);
            sp.openMenu(new SimpleMenuProvider((winId, inv, p) ->
                    full27 ? new ChestMenu(MenuType.GENERIC_9x3, winId, inv, slice, 3)
                           : new ChestMenu(MenuType.GENERIC_9x1, winId, inv, slice, 1),
                    Component.literal(title)));
        }

        public void dropAll() {
            if (level == null) return;
            for (ItemStack s : items) {
                if (!s.isEmpty()) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, s);
            }
            items.clear();
        }

        private void sync() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).expandTowards(0, 1.3, 0).inflate(0.5);
        }

        @Override protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            ContainerHelper.saveAllItems(t, items);
            t.putInt("OpenMask", openMask);
        }
        @Override public void load(CompoundTag t) {
            super.load(t);
            items.clear();
            ContainerHelper.loadAllItems(t, items);
            openMask = t.getInt("OpenMask");
        }
        @Override public CompoundTag getUpdateTag() {
            CompoundTag t = new CompoundTag(); t.putInt("OpenMask", openMask); return t;
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
            if (pkt.getTag() != null) openMask = pkt.getTag().getInt("OpenMask");
        }
    }

    private record SliceContainer(StorageBE be, int offset, int size) implements Container {
        @Override public int getContainerSize() { return size; }
        @Override public boolean isEmpty() {
            for (int i = 0; i < size; i++) if (!be.items.get(offset + i).isEmpty()) return false;
            return true;
        }
        @Override public ItemStack getItem(int i) { return be.items.get(offset + i); }
        @Override public ItemStack removeItem(int i, int cnt) {
            ItemStack s = ContainerHelper.removeItem(be.items, offset + i, cnt);
            if (!s.isEmpty()) be.setChanged();
            return s;
        }
        @Override public ItemStack removeItemNoUpdate(int i) { return ContainerHelper.takeItem(be.items, offset + i); }
        @Override public void setItem(int i, ItemStack s) { be.items.set(offset + i, s); be.setChanged(); }
        @Override public void setChanged() { be.setChanged(); }
        @Override public boolean stillValid(Player p) {
            BlockPos pos = be.getBlockPos();
            return p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64.0D;
        }
        @Override public void clearContent() { for (int i = 0; i < size; i++) be.items.set(offset + i, ItemStack.EMPTY); be.setChanged(); }
    }

    public static class DisplayBE extends BlockEntity {
        public final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);

        public DisplayBE(BlockPos pos, BlockState state) {
            super(RealInteractMod.DISPLAY_BE.get(), pos, state);
        }

        public ItemStack interactSlot(int slot, ItemStack held) {
            ItemStack cur = items.get(slot);
            if (cur.isEmpty() && !held.isEmpty()) {
                ItemStack put = held.copy(); put.setCount(1);
                items.set(slot, put); held.shrink(1); sync();
                return ItemStack.EMPTY;
            } else if (!cur.isEmpty()) {
                items.set(slot, ItemStack.EMPTY); sync();
                return cur;
            }
            return ItemStack.EMPTY;
        }

        public void dropAll() {
            if (level == null) return;
            for (ItemStack s : items) {
                if (!s.isEmpty()) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, s);
            }
            items.clear();
        }

        private void sync() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); ContainerHelper.saveAllItems(t, items); }
        @Override public void load(CompoundTag t) { super.load(t); items.clear(); ContainerHelper.loadAllItems(t, items); }
        @Override public CompoundTag getUpdateTag() { CompoundTag t = new CompoundTag(); ContainerHelper.saveAllItems(t, items); return t; }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
            if (pkt.getTag() != null) { items.clear(); ContainerHelper.loadAllItems(pkt.getTag(), items); }
        }
    }
}
