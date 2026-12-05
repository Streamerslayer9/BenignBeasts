package com.benignbeasts.registry;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.block.BeastEggBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, BenignBeasts.MODID);

    public static final RegistryObject<Block> BEAST_EGG = BLOCKS.register("beast_egg",
            () -> new BeastEggBlock(BlockBehaviour.Properties.of()
                    .strength(0.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
}
