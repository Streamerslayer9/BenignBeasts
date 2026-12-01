package com.benignbeasts.item;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.block.BeastEggBlock;
import com.benignbeasts.block.BeastEggBlockEntity;
import com.benignbeasts.block.EggRarity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** One item per species and rarity (e.g. trex_egg_rare). Placing it puts down a beast egg block of that kind. */
public class BeastEggItem extends BlockItem {
    private final String speciesId;
    private final EggRarity rarity;

    public BeastEggItem(Block block, Properties properties, String speciesId, EggRarity rarity) {
        super(block, properties);
        this.speciesId = speciesId;
        this.rarity = rarity;
    }

    public String getSpeciesId() {
        return speciesId;
    }

    public EggRarity getRarity() {
        return rarity;
    }

    @Override
    public String getDescriptionId() {
        return "item." + BenignBeasts.MODID + "." + speciesId + "_egg_" + rarity.getSerializedName();
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        InteractionResult result = super.place(context);
        Level level = context.getLevel();
        if (result.consumesAction() && !level.isClientSide()) {
            BlockPos pos = context.getClickedPos();
            BlockState state = level.getBlockState(pos);
            if (state.is(getBlock())) {
                level.setBlock(pos, state.setValue(BeastEggBlock.RARITY, rarity), 3);
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof BeastEggBlockEntity egg) {
                    egg.setSpeciesId(speciesId);
                }
            }
        }
        return result;
    }
}
