package com.realinteract;

import com.realinteract.block.FurnitureBlocks.*;
import com.realinteract.block.FurnitureBlockEntities.*;
import com.realinteract.entity.SeatEntity;
import com.realinteract.network.RealInteractNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(RealInteractMod.MODID)
public class RealInteractMod {
    public static final String MODID = "realinteract";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Block> WARDROBE = BLOCKS.register("wardrobe", WardrobeBlock::new);
    public static final RegistryObject<Block> NIGHTSTAND = BLOCKS.register("nightstand", NightstandBlock::new);
    public static final RegistryObject<Block> DRESSER = BLOCKS.register("dresser", DresserBlock::new);
    public static final RegistryObject<Block> CHAIR = BLOCKS.register("chair", () -> new SeatBlock(false));
    public static final RegistryObject<Block> SOFA = BLOCKS.register("sofa", () -> new SeatBlock(true));
    public static final RegistryObject<Block> SHELF = BLOCKS.register("shelf", ShelfBlock::new);
    public static final RegistryObject<Block> TABLE = BLOCKS.register("table", TableBlock::new);

    public static final RegistryObject<Item> WARDROBE_I = ITEMS.register("wardrobe", () -> new BlockItem(WARDROBE.get(), new Item.Properties()));
    public static final RegistryObject<Item> NIGHTSTAND_I = ITEMS.register("nightstand", () -> new BlockItem(NIGHTSTAND.get(), new Item.Properties()));
    public static final RegistryObject<Item> DRESSER_I = ITEMS.register("dresser", () -> new BlockItem(DRESSER.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHAIR_I = ITEMS.register("chair", () -> new BlockItem(CHAIR.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOFA_I = ITEMS.register("sofa", () -> new BlockItem(SOFA.get(), new Item.Properties()));
    public static final RegistryObject<Item> SHELF_I = ITEMS.register("shelf", () -> new BlockItem(SHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> TABLE_I = ITEMS.register("table", () -> new BlockItem(TABLE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<StorageBE>> STORAGE_BE = BES.register("storage",
            () -> BlockEntityType.Builder.of(StorageBE::new, WARDROBE.get(), NIGHTSTAND.get(), DRESSER.get()).build(null));
    public static final RegistryObject<BlockEntityType<DisplayBE>> DISPLAY_BE = BES.register("display",
            () -> BlockEntityType.Builder.of(DisplayBE::new, SHELF.get(), TABLE.get()).build(null));
    public static final RegistryObject<EntityType<SeatEntity>> SEAT = ENTITIES.register("seat",
            () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).noSave().build("seat"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("furniture", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.realinteract"))
            .icon(() -> new ItemStack(WARDROBE_I.get()))
            .displayItems((p, out) -> {
                out.accept(WARDROBE_I.get()); out.accept(NIGHTSTAND_I.get()); out.accept(DRESSER_I.get());
                out.accept(CHAIR_I.get()); out.accept(SOFA_I.get()); out.accept(SHELF_I.get()); out.accept(TABLE_I.get());
            }).build());

    public RealInteractMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus); ITEMS.register(bus); BES.register(bus); ENTITIES.register(bus); TABS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> { AnimConfig.load(); e.enqueueWork(RealInteractNetwork::register); });
    }
}
