package com.emeraldwill.data;

import com.emeraldwill.EmeraldWill;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

public class LanternCaps {
    public static final Capability<LanternData> LANTERN = CapabilityManager.get(new CapabilityToken<>() {});
    private static final ResourceLocation ID = new ResourceLocation(EmeraldWill.MODID, "lantern");

    /** Never returns null, so callers don't need to guard against fake players. */
    public static LanternData get(Player player) {
        return player.getCapability(LANTERN).orElseGet(LanternData::new);
    }

    @Mod.EventBusSubscriber(modid = EmeraldWill.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModEvents {
        @SubscribeEvent
        public static void register(RegisterCapabilitiesEvent event) {
            event.register(LanternData.class);
        }
    }

    @Mod.EventBusSubscriber(modid = EmeraldWill.MODID)
    public static class ForgeEvents {
        @SubscribeEvent
        public static void attach(AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof Player) {
                event.addCapability(ID, new Provider());
            }
        }

        @SubscribeEvent
        public static void clone(PlayerEvent.Clone event) {
            event.getOriginal().reviveCaps();
            LanternData from = get(event.getOriginal());
            LanternData to = get(event.getEntity());
            to.copyFrom(from);
            event.getOriginal().invalidateCaps();
        }
    }

    private static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final LanternData data = new LanternData();
        private final LazyOptional<LanternData> optional = LazyOptional.of(() -> data);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, Direction side) {
            return cap == LANTERN ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.load(nbt);
        }
    }
}
