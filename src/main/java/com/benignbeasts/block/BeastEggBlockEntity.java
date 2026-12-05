package com.benignbeasts.block;

import com.benignbeasts.entity.BeastEntity;
import com.benignbeasts.entity.BeastSpecies;
import com.benignbeasts.entity.Genes;
import com.benignbeasts.registry.ModBlockEntities;
import com.benignbeasts.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.UUID;

public class BeastEggBlockEntity extends BlockEntity implements GeoBlockEntity {
    /** PLACEHOLDERS: 3 minutes to hatch, shaking for the last 30 seconds. 20 ticks = 1 second. */
    public static final int HATCH_TICKS = 3600;
    public static final int SHAKE_TICKS = 600;

    private static final RawAnimation ROCK = RawAnimation.begin().thenLoop("animation.beast_egg.rock");
    private static final RawAnimation SHAKE = RawAnimation.begin().thenLoop("animation.beast_egg.shake");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private String speciesId = "trex";
    private Genes genes = Genes.DEFAULT;
    @Nullable
    private UUID owner;   // set when laid by a tamed mother; the hatchling is then tamed to this owner
    private int age;

    public BeastEggBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BEAST_EGG.get(), pos, state);
    }

    public String getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(String speciesId) {
        this.speciesId = speciesId;
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public Genes getGenes() {
        return genes;
    }

    public void setGenes(Genes genes) {
        this.genes = genes;
        setChanged();
    }

    // ------------------------------------------------------------ save / load

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Species", speciesId);
        tag.putInt("Age", age);
        tag.put("Genes", genes.save());
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        speciesId = tag.getString("Species");
        if (speciesId.isEmpty()) speciesId = "trex";
        age = tag.getInt("Age");
        genes = Genes.load(tag.getCompound("Genes"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    // ----------------------------------------------------------------- server tick

    public static void tick(Level level, BlockPos pos, BlockState state, BeastEggBlockEntity egg) {
        if (!(level instanceof ServerLevel server)) return;

        egg.age++;
        int remaining = HATCH_TICKS - egg.age;
        if (remaining <= 0) {
            egg.hatch(server, pos, state);
            return;
        }
        if (remaining <= SHAKE_TICKS) {
            if (state.getValue(BeastEggBlock.STAGE) == 0) {
                server.setBlock(pos, state.setValue(BeastEggBlock.STAGE, 1), 3); // client switches to the shake animation
            }
            if (egg.age % 60 == 0) {
                server.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 0.7F,
                        0.9F + server.random.nextFloat() * 0.2F);
            }
        }
        if (egg.age % 100 == 0) {
            egg.setChanged();
        }
    }

    private void hatch(ServerLevel level, BlockPos pos, BlockState state) {
        BeastSpecies species = BeastSpecies.byId(speciesId);
        EggRarity rarity = state.getValue(BeastEggBlock.RARITY);

        level.removeBlock(pos, false);
        level.levelEvent(2001, pos, Block.getId(state)); // break particles
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 1.0F);

        BeastEntity beast = ModEntities.typeFor(species.id()).create(level);
        if (beast == null) return;
        beast.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        beast.setCoat(pickCoat(species, rarity, level.random));
        beast.setGenes(genes);
        beast.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.BREEDING, null, null);
        beast.setAge(0);
        beast.hatchAsBaby(owner); // starts small and grows up; tamed with max trust if the egg has an owner
        level.addFreshEntity(beast);
    }

    /**
     * A coat of the egg's rarity. If the species has none of that rarity yet (e.g. the raptor has no Epic coats
     * so far), fall back to the next rarity down.
     */
    private static String pickCoat(BeastSpecies species, EggRarity rarity, RandomSource random) {
        for (int i = rarity.ordinal(); i >= 0; i--) {
            List<String> coats = species.coatsByRarity().get(EggRarity.values()[i].getSerializedName());
            if (coats != null && !coats.isEmpty()) {
                return coats.get(random.nextInt(coats.size()));
            }
        }
        return species.commonCoats().get(0);
    }

    // --------------------------------------------------------------- animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "egg", 0, state -> {
            boolean shaking = getBlockState().hasProperty(BeastEggBlock.STAGE)
                    && getBlockState().getValue(BeastEggBlock.STAGE) == 1;
            return state.setAndContinue(shaking ? SHAKE : ROCK);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
