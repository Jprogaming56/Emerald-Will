package com.emeraldwill.item;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** One piece of the hard-light suit. Pieces only exist while worn; the ring makes and unmakes them. */
public class LanternSuitItem extends ArmorItem {
    public LanternSuitItem(ArmorItem.Type type) {
        super(LanternArmorMaterial.LANTERN, type, new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
