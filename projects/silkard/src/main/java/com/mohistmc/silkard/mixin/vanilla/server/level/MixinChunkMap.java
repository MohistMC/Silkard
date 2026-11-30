package com.mohistmc.silkard.mixin.vanilla.server.level;

import com.mohistmc.silkard.injected.server.level.ContextChunkMap;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import com.mohistmc.silkard.mixin.vanilla.world.level.chunk.MixinChunkGeneratorStructureState;
import com.mohistmc.silkard.mixin.vanilla.world.level.levelgen.structure.placement.MixinAbstractSpreadingStructurePlacement;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.spigotmc.SpigotWorldConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * @author Mgazul
 * @date 2026/10/30
 */
@Mixin(ChunkMap.class)
public abstract class MixinChunkMap implements ContextChunkMap {

    @Shadow
    protected void tick(BooleanSupplier supplier) {
        throw new AssertionError();
    }

    // CraftBukkit start - recursion-safe executor for Chunk loadCallback() and unloadCallback()
    public final com.mohistmc.silkard.bukkit.BukkitCallbackExecutor silkard$callbackExecutorField = new com.mohistmc.silkard.bukkit.BukkitCallbackExecutor();

    @Override
    public com.mohistmc.silkard.bukkit.BukkitCallbackExecutor silkard$callbackExecutor() {
        return silkard$callbackExecutorField;
    }
    // CraftBukkit end

    // CraftBukkit start - expose the protected chunk tick for ServerChunkCache#purgeUnload
    @Override
    public void silkard$tick(BooleanSupplier supplier) {
        this.tick(supplier);
    }
    // CraftBukkit end

    @Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.server.level.ServerLevel level;

    @Override
    public boolean silkard$anyPlayerCloseEnoughForSpawning(ChunkPos pos) {
        org.spigotmc.SpigotWorldConfig config = ((ContextLevel) this.level).silkard$spigotConfig();
        int chunkRange = Math.min(Math.min(config.mobSpawnRange, config.viewDistance), 8);
        double range = Math.pow(chunkRange << 4, 2);
        for (ServerPlayer player : this.level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            double dx = SectionPos.sectionToBlockCoord(pos.x(), 8) - player.getX();
            double dz = SectionPos.sectionToBlockCoord(pos.z(), 8) - player.getZ();
            if (dx * dx + dz * dz < range) {
                return true;
            }
        }
        return false;
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private ChunkGeneratorStructureState silkard$structureSeeds(ChunkGenerator generator, HolderLookup<StructureSet> structureSets, RandomState randomState, long seed) {
        ChunkGeneratorStructureState state = generator.createState(structureSets, randomState, seed);
        SpigotWorldConfig config = ((ContextLevel) this.level).silkard$spigotConfig();
        List<Holder<StructureSet>> sets = state.possibleStructureSets().stream()
                .map(holder -> this.silkard$structureSet(holder, config))
                .collect(Collectors.toUnmodifiableList());
        ((MixinChunkGeneratorStructureState) (Object) state).silkard$setPossibleStructureSets(sets);
        return state;
    }

    @Unique
    private Holder<StructureSet> silkard$structureSet(Holder<StructureSet> holder, SpigotWorldConfig config) {
        StructureSet structureSet = holder.value();
        if (structureSet.placement() instanceof RandomSpreadStructurePlacement placement) {
            MixinAbstractSpreadingStructurePlacement accessor = (MixinAbstractSpreadingStructurePlacement) (Object) placement;
            String name = holder.unwrapKey().orElseThrow().identifier().getPath();
            int seed = switch (name) {
                case "desert_pyramids" -> config.desertSeed;
                case "end_cities" -> config.endCitySeed;
                case "nether_complexes" -> config.netherSeed;
                case "igloos" -> config.iglooSeed;
                case "jungle_temples" -> config.jungleSeed;
                case "woodland_mansions" -> config.mansionSeed;
                case "ocean_monuments" -> config.monumentSeed;
                case "nether_fossils" -> config.fossilSeed;
                case "ocean_ruins" -> config.oceanSeed;
                case "pillager_outposts" -> config.outpostSeed;
                case "ruined_portals" -> config.portalSeed;
                case "shipwrecks" -> config.shipwreckSeed;
                case "swamp_huts" -> config.swampSeed;
                case "villages" -> config.villageSeed;
                default -> accessor.silkard$salt();
            };
            structureSet = new StructureSet(structureSet.structures(), new RandomSpreadStructurePlacement(
                    placement.locateOffset(), accessor.silkard$frequencyReductionMethod(), accessor.silkard$frequency(), seed,
                    accessor.silkard$exclusionZone(), placement.spacing(), placement.separation(), placement.spreadType()
            ));
        }
        return Holder.direct(structureSet);
    }

    @Shadow
    protected abstract net.minecraft.world.level.chunk.ChunkGenerator generator();

    // CraftBukkit - use the level stem key and pass chunk context to the data fixer
    @org.spongepowered.asm.mixin.Overwrite
    private net.minecraft.nbt.CompoundTag upgradeChunkTag(net.minecraft.nbt.CompoundTag tag) {
        return ((com.mohistmc.silkard.injected.world.level.chunk.storage.ContextSimpleRegionStorage) (Object) this)
                .upgradeChunkTag(tag, -1, silkard$dataFixContextTag(), net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version(), null, this.level);
    }

    @Unique
    private net.minecraft.nbt.CompoundTag silkard$dataFixContextTag() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("dimension", this.level.getTypeKey().identifier().toString());
        this.generator().getTypeNameForDataFixer().ifPresent(id -> tag.putString("generator", id.toString()));
        return tag;
    }
}
