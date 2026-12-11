package com.emeraldwill.block;

import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import com.emeraldwill.logic.Fx;
import com.emeraldwill.logic.RingLogic;
import com.emeraldwill.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A Power Battery: the place a Lantern renews the ring's charge and steadies their will. */
public class PowerBatteryBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 15, 13);
    /** Ticks between will boosts from the battery (charge itself is always free). */
    private static final int WILL_COOLDOWN = 20 * 120;

    public PowerBatteryBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(3.0F, 6.0F)
                .sound(SoundType.LANTERN)
                .lightLevel(state -> 15)
                .noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResult.PASS;
        }
        LanternData d = LanternCaps.get(sp);
        if (!d.lantern || !RingLogic.hasRing(sp)) {
            sp.displayClientMessage(Component.translatable("message.emeraldwill.battery.cold"), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 0.7f);
            return InteractionResult.CONSUME;
        }
        ServerLevel sl = (ServerLevel) level;
        boolean fullCharge = d.charge >= 99.9f;
        d.charge = 100f;
        d.warnedLowCharge = false;
        boolean willBoost = sp.tickCount - d.lastBatteryTick > WILL_COOLDOWN;
        if (willBoost) {
            d.lastBatteryTick = sp.tickCount;
            d.addWill(2.0f);
        }
        sp.displayClientMessage(Component.translatable(fullCharge
                ? "message.emeraldwill.battery.full" : "message.emeraldwill.battery.charged"), true);
        sl.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0f, 1.4f);
        sl.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.7f, 1.2f);
        Fx.spiral(sl, sp.getX(), sp.getY(), sp.getZ(), 1.0, 2.2, 28);
        Fx.dust(sl, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 25, 0.5);
        Net.sync(sp);
        return InteractionResult.CONSUME;
    }
}
