package com.emeraldwill.logic;

import net.minecraft.network.chat.Component;

/** The hard-light constructs a Lantern can shape. Order here is the order they cycle in. */
public enum ConstructType {
    BRIDGE("bridge", 12f),
    BUBBLE("bubble", 25f),
    FIST("fist", 15f),
    CAGE("cage", 20f),
    BOLT("bolt", 10f),
    PLATFORM("platform", 8f);

    public final String id;
    public final float cost;

    ConstructType(String id, float cost) {
        this.id = id;
        this.cost = cost;
    }

    public Component displayName() {
        return Component.translatable("construct.emeraldwill." + id);
    }

    public Component description() {
        return Component.translatable("construct.emeraldwill." + id + ".desc");
    }

    public static ConstructType byIndex(int index) {
        ConstructType[] all = values();
        return all[Math.floorMod(index, all.length)];
    }
}
