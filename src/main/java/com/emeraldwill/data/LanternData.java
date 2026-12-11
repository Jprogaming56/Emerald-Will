package com.emeraldwill.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Everything the mod remembers about one player. Stored as a Forge capability. */
public class LanternData {
    // ---- persisted ----
    /** True once the player has put on a ring and become a Lantern. */
    public boolean lantern;
    /** True once a ring has crossed the sky to this player (whether or not it has been put on yet). */
    public boolean chosen;
    /** Strength of will, 0-100. Grows with courage, shrinks with fear. */
    public float will;
    /** Ring charge, 0-100. */
    public float charge = 100f;
    /** Courage banked towards being chosen (only meaningful before the ring comes). */
    public float resolve;
    /** Selected construct index. */
    public int selected;
    /** Highest resolve milestone already announced (0-4). */
    public int milestone;

    /** True while the hard-light suit is worn (or being put on). */
    public boolean suited;
    /** The armor the suit replaced, in slot order: feet, legs, chest, head. */
    public ItemStack[] stored = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};

    // ---- transient ----
    public boolean flying;
    public boolean ringOffered;
    public boolean warnedLowCharge;
    public int engageTick;
    public int lastCombatTick = -10000;
    public int lastUseTick = -10000;
    public int lastBatteryTick = -100000;
    public double lastNearest = -1;
    public float lastFear;

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("Lantern", lantern);
        t.putBoolean("Chosen", chosen);
        t.putFloat("Will", will);
        t.putFloat("Charge", charge);
        t.putFloat("Resolve", resolve);
        t.putInt("Selected", selected);
        t.putInt("Milestone", milestone);
        t.putBoolean("Suited", suited);
        ListTag list = new ListTag();
        for (int i = 0; i < stored.length; i++) {
            if (!stored[i].isEmpty()) {
                CompoundTag c = new CompoundTag();
                c.putInt("Slot", i);
                c.put("Item", stored[i].save(new CompoundTag()));
                list.add(c);
            }
        }
        t.put("Stored", list);
        return t;
    }

    public void load(CompoundTag t) {
        lantern = t.getBoolean("Lantern");
        chosen = t.getBoolean("Chosen");
        will = t.getFloat("Will");
        charge = t.contains("Charge") ? t.getFloat("Charge") : 100f;
        resolve = t.getFloat("Resolve");
        selected = t.getInt("Selected");
        milestone = t.getInt("Milestone");
        suited = t.getBoolean("Suited");
        stored = new ItemStack[] {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        ListTag list = t.getList("Stored", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            int slot = c.getInt("Slot");
            if (slot >= 0 && slot < stored.length) {
                stored[slot] = ItemStack.of(c.getCompound("Item"));
            }
        }
    }

    public void copyFrom(LanternData o) {
        load(o.save());
    }

    public void reset() {
        load(new LanternData().save());
        flying = false;
        ringOffered = false;
    }

    public void addWill(float amount) {
        will = Math.max(0f, Math.min(100f, will + amount));
    }

    public void addCharge(float amount) {
        charge = Math.max(0f, Math.min(100f, charge + amount));
    }

    /** 0.5 (no will) to 1.5 (full will): scales duration, size and power of constructs. */
    public float strength() {
        return 0.5f + will / 100f;
    }
}
