package com.emeraldwill.client;

/** What the client last heard about the local player's ring. Plain data, safe to load on any side. */
public final class ClientState {
    public static boolean active;
    public static float will;
    public static float charge;
    public static int selected;
    public static boolean flying;

    private ClientState() {}

    public static void set(boolean active, float will, float charge, int selected, boolean flying) {
        ClientState.active = active;
        ClientState.will = will;
        ClientState.charge = charge;
        ClientState.selected = selected;
        ClientState.flying = flying;
    }
}
