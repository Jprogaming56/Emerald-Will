package com.emeraldwill.client;

import com.emeraldwill.EmeraldWill;
import com.emeraldwill.logic.ConstructType;
import com.emeraldwill.logic.RingLogic;
import com.emeraldwill.net.ActionPacket;
import com.emeraldwill.net.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Client-only: key bindings and the ring's HUD. */
public final class ClientEvents {
    private ClientEvents() {}

    public static final String CATEGORY = "key.categories.emeraldwill";
    public static final KeyMapping KEY_CREATE = new KeyMapping("key.emeraldwill.create",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping KEY_NEXT = new KeyMapping("key.emeraldwill.next",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping KEY_PREV = new KeyMapping("key.emeraldwill.prev",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping KEY_FLIGHT = new KeyMapping("key.emeraldwill.flight",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);

    public static final KeyMapping KEY_SUIT = new KeyMapping("key.emeraldwill.suit",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    @Mod.EventBusSubscriber(modid = EmeraldWill.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        private ModBus() {}

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY_CREATE);
            event.register(KEY_NEXT);
            event.register(KEY_PREV);
            event.register(KEY_FLIGHT);
            event.register(KEY_SUIT);
        }

        @SubscribeEvent
        public static void registerOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("ring_hud", (gui, graphics, partialTick, width, height) -> renderHud(graphics, width, height));
        }
    }

    @Mod.EventBusSubscriber(modid = EmeraldWill.MODID, value = Dist.CLIENT)
    public static final class ForgeBus {
        private ForgeBus() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            while (KEY_CREATE.consumeClick()) send(RingLogic.ACTION_CREATE);
            while (KEY_NEXT.consumeClick()) send(RingLogic.ACTION_NEXT);
            while (KEY_PREV.consumeClick()) send(RingLogic.ACTION_PREV);
            while (KEY_FLIGHT.consumeClick()) send(RingLogic.ACTION_FLIGHT);
            while (KEY_SUIT.consumeClick()) send(RingLogic.ACTION_SUIT);
        }

        private static void send(int action) {
            if (ClientState.active && Net.CHANNEL != null) {
                Net.CHANNEL.sendToServer(new ActionPacket(action));
            }
        }
    }

    private static void renderHud(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientState.active || mc.options.hideGui || mc.player == null) {
            return;
        }
        int panelW = 112;
        int x = width - panelW - 6;
        int y = height - 52;
        g.fill(x - 4, y - 4, x + panelW, y + 44, 0x99000000);
        g.fill(x - 4, y - 4, x + panelW, y - 3, 0xFF2BD66B);

        Component name = ConstructType.byIndex(ClientState.selected).displayName();
        g.drawString(mc.font, name, x, y, 0x66FF99, true);
        if (ClientState.flying) {
            g.drawString(mc.font, Component.translatable("hud.emeraldwill.flying"), x + panelW - 38, y, 0xBFFFD0, true);
        }

        bar(g, mc, x, y + 14, "hud.emeraldwill.charge", ClientState.charge / 100f,
                ClientState.charge < 15f ? 0xFFE04040 : 0xFF2BD66B);
        bar(g, mc, x, y + 28, "hud.emeraldwill.will", ClientState.will / 100f, 0xFF9DFFB8);
    }

    private static void bar(GuiGraphics g, Minecraft mc, int x, int y, String labelKey, float frac, int color) {
        frac = Math.max(0f, Math.min(1f, frac));
        g.drawString(mc.font, Component.translatable(labelKey), x, y, 0xCCCCCC, false);
        int bx = x + 38;
        int bw = 68;
        g.fill(bx - 1, y - 1, bx + bw + 1, y + 8, 0xFF0B2A18);
        g.fill(bx, y, bx + bw, y + 7, 0xFF123A22);
        g.fill(bx, y, bx + Math.round(bw * frac), y + 7, color);
    }
}
