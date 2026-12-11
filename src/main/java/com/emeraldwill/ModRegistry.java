package com.emeraldwill;

import com.emeraldwill.block.HardLightBlock;
import com.emeraldwill.block.PowerBatteryBlock;
import com.emeraldwill.item.DormantRingItem;
import com.emeraldwill.item.PowerRingItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import com.emeraldwill.item.LanternSuitItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModRegistry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, EmeraldWill.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, EmeraldWill.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EmeraldWill.MODID);

    public static final RegistryObject<Block> HARD_LIGHT = BLOCKS.register("hard_light", HardLightBlock::new);
    public static final RegistryObject<Block> POWER_BATTERY = BLOCKS.register("power_battery", PowerBatteryBlock::new);

    public static final RegistryObject<Item> POWER_BATTERY_ITEM = ITEMS.register("power_battery",
            () -> new BlockItem(POWER_BATTERY.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> DORMANT_RING = ITEMS.register("dormant_ring",
            () -> new DormantRingItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> POWER_RING = ITEMS.register("power_ring",
            () -> new PowerRingItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> LANTERN_HELMET = ITEMS.register("lantern_helmet", () -> new LanternSuitItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> LANTERN_CHESTPLATE = ITEMS.register("lantern_chestplate", () -> new LanternSuitItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> LANTERN_LEGGINGS = ITEMS.register("lantern_leggings", () -> new LanternSuitItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> LANTERN_BOOTS = ITEMS.register("lantern_boots", () -> new LanternSuitItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("emeraldwill", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.emeraldwill"))
            .icon(() -> new ItemStack(POWER_RING.get()))
            .displayItems((params, output) -> {
                output.accept(DORMANT_RING.get());
                output.accept(POWER_BATTERY_ITEM.get());
            })
            .build());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
