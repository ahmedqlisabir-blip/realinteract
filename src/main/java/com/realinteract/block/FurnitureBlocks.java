package com.realinteract.block;

import com.realinteract.RealInteractMod;
import com.realinteract.block.FurnitureBlockEntities.DisplayBE;
import com.realinteract.block.FurnitureBlockEntities.StorageBE;
import com.realinteract.entity.SeatEntity;
import com.realinteract.events.InteractionEvents;
import com.realinteract.network.RealInteractNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class FurnitureBlocks {
    private static BlockBehaviour.Properties woodProps() {
        return BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD).noOcclusion();
    }

    public abstract static class BaseFurniture extends HorizontalDirectionalBlock {
        protected BaseFurniture() {
            super(woodProps());
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    }

    public static class WardrobeBlock extends BaseFurniture implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 1, 16, 24, 15);
        private static final VoxelShape SEL   = Block.box(0, 0, 1, 16, 32, 15);
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SEL; }
        @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new StorageBE(p, s); }
        @Override public InteractionResult use(BlockState s, Level lvl, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!lvl.isClientSide && pl instanceof ServerPlayer sp) {
                InteractionEvents.queueStorageOpen(sp, p, 0, true, "Шкаф",
                        RealInteractNetwork.ANIM_WARDROBE, (float) (hit.getLocation().y - sp.getY()));
            }
            return InteractionResult.sidedSuccess(lvl.isClientSide);
        }
        @Override public void onRemove(BlockState s, Level lvl, BlockPos p, BlockState ns, boolean mv) {
            if (!s.is(ns.getBlock()) && lvl.getBlockEntity(p) instanceof StorageBE be) be.dropAll();
            super.onRemove(s, lvl, p, ns, mv);
        }
    }

    public static class NightstandBlock extends BaseFurniture implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new StorageBE(p, s); }
        @Override public InteractionResult use(BlockState s, Level lvl, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!lvl.isClientSide && pl instanceof ServerPlayer sp) {
                InteractionEvents.queueStorageOpen(sp, p, 0, false, "Тумбочка",
                        RealInteractNetwork.ANIM_DRAWER, (float) (hit.getLocation().y - sp.getY()));
            }
            return InteractionResult.sidedSuccess(lvl.isClientSide);
        }
        @Override public void onRemove(BlockState s, Level lvl, BlockPos p, BlockState ns, boolean mv) {
            if (!s.is(ns.getBlock()) && lvl.getBlockEntity(p) instanceof StorageBE be) be.dropAll();
            super.onRemove(s, lvl, p, ns, mv);
        }
    }

    public static class DresserBlock extends BaseFurniture implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 1, 16, 17, 15);
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new StorageBE(p, s); }
        @Override public InteractionResult use(BlockState s, Level lvl, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!lvl.isClientSide && pl instanceof ServerPlayer sp) {
                double relY = hit.getLocation().y - p.getY();
                int drawer = relY < 0.36 ? 0 : (relY < 0.68 ? 1 : 2);
                String name = drawer == 0 ? "Нижний ящик" : (drawer == 1 ? "Средний ящик" : "Верхний ящик");
                InteractionEvents.queueStorageOpen(sp, p, drawer, false, name,
                        RealInteractNetwork.ANIM_DRAWER, (float) (hit.getLocation().y - sp.getY()));
            }
            return InteractionResult.sidedSuccess(lvl.isClientSide);
        }
        @Override public void onRemove(BlockState s, Level lvl, BlockPos p, BlockState ns, boolean mv) {
            if (!s.is(ns.getBlock()) && lvl.getBlockEntity(p) instanceof StorageBE be) be.dropAll();
            super.onRemove(s, lvl, p, ns, mv);
        }
    }

    public static class SeatBlock extends BaseFurniture {
        public final boolean isSofa;
        private static final VoxelShape CHAIR_S = Block.box(3, 0, 3, 13, 9, 13);
        private static final VoxelShape SOFA_S  = Block.box(0, 0, 2, 16, 8, 15);
        public SeatBlock(boolean isSofa) { this.isSofa = isSofa; }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return isSofa ? SOFA_S : CHAIR_S; }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
        @Override public InteractionResult use(BlockState s, Level lvl, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND || pl.isPassenger()) return InteractionResult.PASS;
            if (!lvl.isClientSide) {
                SeatEntity seat = new SeatEntity(RealInteractMod.SEAT.get(), lvl);
                seat.setPos(p.getX() + 0.5, p.getY() + (isSofa ? 0.35 : 0.45), p.getZ() + 0.5);
                seat.setYRot(s.getValue(FACING).toYRot());
                lvl.addFreshEntity(seat);
                pl.startRiding(seat);
            }
            return InteractionResult.sidedSuccess(lvl.isClientSide);
        }
    }

    public static class ShelfBlock extends BaseFurniture implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 1, 16, 17, 16);
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new DisplayBE(p, s); }
        @Override public InteractionResult use(BlockState s, Level lvl, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!lvl.isClientSide && pl instanceof ServerPlayer sp && lvl.getBlockEntity(p) instanceof DisplayBE be) {
                int slot = (hit.getLocation().y - p.getY() >= 0.5) ? 1 : 0;
                ItemStack got = be.interactSlot(slot, sp.getMainHandItem());
                if (!got.isEmpty() && !sp.getInventory().add(got)) sp.drop(got, false);
                RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_SHELF, (float) (hit.getLocation().y - sp.getY()), 16);
            }
            return InteractionResult.sidedSuccess(lvl.isClientSide);
        }
        @Override public void onRemove(BlockState s, Level lvl, BlockPos p, BlockState ns, boolean mv) {
            if (!s.is(ns.getBlock()) && lvl.getBlockEntity(p) instanceof DisplayBE be) be.dropAll();
            super.onRemove(s, lvl, p, ns, mv);
        }
    }

    public static class TableBlock extends BaseFurniture implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new DisplayBE(p, s); }
        @Override public InteractionResult use(BlockState s, Level lvl, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!lvl.isClientSide && pl instanceof ServerPlayer sp && lvl.getBlockEntity(p) instanceof DisplayBE be) {
                ItemStack got = be.interactSlot(0, sp.getMainHandItem());
                if (!got.isEmpty() && !sp.getInventory().add(got)) sp.drop(got, false);
                RealInteractNetwork.broadcastAnim(sp, RealInteractNetwork.ANIM_SHELF, (float) (hit.getLocation().y - sp.getY()), 16);
            }
            return InteractionResult.sidedSuccess(lvl.isClientSide);
        }
        @Override public void onRemove(BlockState s, Level lvl, BlockPos p, BlockState ns, boolean mv) {
            if (!s.is(ns.getBlock()) && lvl.getBlockEntity(p) instanceof DisplayBE be) be.dropAll();
            super.onRemove(s, lvl, p, ns, mv);
        }
    }
}
