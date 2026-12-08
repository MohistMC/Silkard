package org.bukkit.craftbukkit.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.bukkit.command.CommandSender;

public final class GenericSuggestionContext implements SuggestionContext {

    private final CommandSourceStack sender;
    private final HolderLookup.Provider filteredProvider;

    public GenericSuggestionContext(CommandSourceStack sender) {
        this.sender = sender;
        this.filteredProvider = this.server().reloadableRegistries().lookup().filterFeatures(this.server().getWorldData().enabledFeatures());
    }

    public CommandSender getBukkitSender() {
        return this.sender.getBukkitSender();
    }

    @Override
    public PermissionSet permissions() {
        return this.sender.permissions();
    }

    @Override
    public Vec3 position() {
        return this.sender.getPosition();
    }

    @Override
    public ServerLevel level() {
        return this.sender.getLevel();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.sender.enabledFeatures();
    }

    @Override
    public Entity entity() {
        return this.sender.getEntity();
    }

    @Override
    public MinecraftServer server() {
        return this.sender.getServer();
    }

    @Override
    public Collection<String> onlinePlayerNames() {
        return List.of(this.server().getPlayerNames());
    }

    @Override
    public Collection<String> allTeams() {
        return this.server().getScoreboard().getTeamNames();
    }

    @Override
    public Stream<Identifier> availableSounds() {
        return BuiltInRegistries.SOUND_EVENT.stream().map(SoundEvent::location);
    }

    @Override
    public Stream<Identifier> availablePostEffects() {
        return Stream.empty();
    }

    @Override
    public CompletableFuture<Suggestions> suggestObjectiveNames(CommandContext<?> context, SuggestionsBuilder builder) {
        return SuggestionContext.suggest(this.server().getScoreboard().getObjectiveNames(), builder);
    }

    @Override
    public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
        return Suggestions.empty();
    }

    @Override
    public <E> CompletableFuture<Suggestions> suggestRegistryElements(CommandContext<?> context, ResourceKey<? extends Registry<? extends E>> key, SuggestionContext.ElementSuggestionType elements, SuggestionsBuilder builder, Predicate<E> filter) {
        return (CompletableFuture) this.holderLookups().lookup(key).map((holderlookup_registrylookup) -> {
            this.suggestRegistryElements(holderlookup_registrylookup, elements, builder, filter);
            return builder.buildFuture();
        }).orElseGet(Suggestions::empty);
    }

    @Override
    public Set<ResourceKey<Level>> levels() {
        return this.server().levelKeys();
    }

    @Override
    public HolderLookup.Provider holderLookups() {
        return this.filteredProvider;
    }
}
