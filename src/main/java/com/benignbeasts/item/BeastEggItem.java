package com.benignbeasts.item;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.block.BeastEggBlock;
import com.benignbeasts.block.BeastEggBlockEntity;
import com.benignbeasts.block.EggRarity;
import com.benignbeasts.entity.Genes;
import com.benignbeasts.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.UUID;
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

    /** An egg item of this species/rarity carrying these genes in its NBT (empty stack if the item isn't registered). */
    public static ItemStack makeStack(String speciesId, EggRarity rarity, Genes genes, @Nullable UUID owner) {
        var item = ModItems.EGGS.get(speciesId + "_egg_" + rarity.getSerializedName());
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item.get());
        stack.getOrCreateTag().put("Genes", genes.save());
        if (owner != null) stack.getOrCreateTag().putUUID("Owner", owner);
        return stack;
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        CompoundTag stackTag = context.getItemInHand().getTag(); // read before the stack is used up
        Genes genes = stackTag != null && stackTag.contains("Genes") ? Genes.load(stackTag.getCompound("Genes")) : Genes.DEFAULT;
        UUID owner = stackTag != null && stackTag.hasUUID("Owner") ? stackTag.getUUID("Owner") : null;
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
                    egg.setGenes(genes);
                    egg.setOwner(owner);
                }
            }
        }
        return result;
    }
}
