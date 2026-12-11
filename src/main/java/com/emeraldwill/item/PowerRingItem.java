package com.emeraldwill.item;

import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import com.emeraldwill.logic.ConstructType;
import com.emeraldwill.logic.RingLogic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A bound Power Ring. Right-click to shape the selected construct; sneak + right-click to change it. */
public class PowerRingItem extends Item {
    public PowerRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!RingLogic.isBoundTo(stack, sp)) {
                sp.displayClientMessage(Component.translatable("message.emeraldwill.wrong_bearer"), true);
            } else {
                LanternData d = LanternCaps.get(sp);
                if (sp.isShiftKeyDown()) {
                    RingLogic.cycle(sp, d, 1);
                } else {
                    RingLogic.create(sp, d);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("OwnerName")) {
            tooltip.add(Component.translatable("item.emeraldwill.power_ring.bearer", stack.getTag().getString("OwnerName"))
                    .withStyle(ChatFormatting.GREEN));
        }
        tooltip.add(Component.translatable("item.emeraldwill.power_ring.tip1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.emeraldwill.power_ring.tip2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.emeraldwill.power_ring.tip3").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        // list the constructs so a new Lantern can discover them
        for (ConstructType t : ConstructType.values()) {
            tooltip.add(Component.literal(" - ").append(t.displayName()).append(Component.literal(": ")).append(t.description())
                    .withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}
