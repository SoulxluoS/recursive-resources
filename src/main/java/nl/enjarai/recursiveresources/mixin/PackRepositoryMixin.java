package nl.enjarai.recursiveresources.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import nl.enjarai.recursiveresources.compat.shared_resources.ExternalNestedFolderRepositorySource;
import nl.enjarai.recursiveresources.pack.NestedFolderRepositorySource;
import nl.enjarai.shared_resources.api.DefaultGameResources;
import nl.enjarai.shared_resources.api.GameResourceHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {

    @Shadow
    @Final
    @Mutable
    private Set<RepositorySource> sources;

    @Inject(
            method = "<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V",
            at = @At("RETURN")
    )
    private void recursiveresources$onInit(CallbackInfo ci) {
        // Only add our own provider if this is the manager of client
        // resource packs, we wouldn't want to mess with datapacks
        if (sources.stream().anyMatch(ClientPackSource.class::isInstance)) {
            var client = Minecraft.getInstance();

            sources = new HashSet<>(sources);
            sources.add(new NestedFolderRepositorySource(client.getResourcePackDirectory().toFile()));

            // Load shared resources compat if present
            if (FabricLoader.getInstance().isModLoaded("shared-resources")) {
                sources.add(new ExternalNestedFolderRepositorySource(() -> GameResourceHelper.getPathFor(DefaultGameResources.RESOURCEPACKS)));
            }
        }
    }
}
