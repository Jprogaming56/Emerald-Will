package com.emeraldwill.block;

import com.emeraldwill.logic.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Solid, glowing, translucent emerald light. It is scheduled to dissolve by whoever creates it:
 * first it dims ("fading"), then it is gone.
 */
public class HardLightBlock extends HalfTransparentBlock {
    public static final BooleanProperty FADING = BooleanProperty.create("fading");
    /** How long the dimming warning lasts before the block disappears. */
    public static final int FADE_TICKS = 40;

    public HardLightBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.EMERALD)
                .strength(0.0F, 1200.0F)
                .sound(SoundType.AMETHYST)
                .lightLevel(state -> state.getValue(FADING) ? 4 : 9)
                .noOcclusion()
                .noLootTable()
                .isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false));
        registerDefaultState(stateDefinition.any().setValue(FADING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FADING);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(FADING)) {
            level.setBlock(pos, state.setValue(FADING, true), 3);
            level.scheduleTick(pos, this, FADE_TICKS);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.4f, 1.6f);
            Fx.dust(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.4);
        } else {
            Fx.dust(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.45);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 0.35f, 1.4f);
            level.removeBlock(pos, false);
        }
    }
}
