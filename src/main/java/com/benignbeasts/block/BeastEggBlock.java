package com.benignbeasts.block;

import com.benignbeasts.registry.ModBlockEntities;
import com.benignbeasts.item.BeastEggItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The beast egg. Place it and wait: it rocks, shakes near the end, then hatches.
 * RARITY (texture/what hatches) and STAGE (0 = rocking, 1 = about to hatch/shaking) live in the block state so
 * the client can render them without extra syncing. The species lives in the block entity (server side).
 */
public class BeastEggBlock extends BaseEntityBlock {
    public static final EnumProperty<EggRarity> RARITY = EnumProperty.create("rarity", EggRarity.class);
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 1);

    // matches the model's single cube (9.8 x 14.9 x 9.8 pixels, centered)
    private static final VoxelShape SHAPE = Block.box(3.1D, 0.0D, 3.1D, 12.9D, 14.9D, 12.9D);

    public BeastEggBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(RARITY, EggRarity.COMMON).setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RARITY, STAGE);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED; // drawn by the GeckoLib block renderer
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BeastEggBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.BEAST_EGG.get(), BeastEggBlockEntity::tick);
    }

    /** Breaking it gives back the right egg item (species + rarity), except in creative. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative()) {
            ItemStack drop = eggItem(level, pos, state);
            if (!drop.isEmpty()) {
                Block.popResource(level, pos, drop);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return eggItem(level, pos, state);
    }

    private ItemStack eggItem(BlockGetter level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof BeastEggBlockEntity egg) {
            return BeastEggItem.makeStack(egg.getSpeciesId(), state.getValue(RARITY), egg.getGenes(), egg.getOwner());
        }
        return BeastEggItem.makeStack("trex", state.getValue(RARITY), com.benignbeasts.entity.Genes.DEFAULT, null);
    }
}
