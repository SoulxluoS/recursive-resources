package nl.enjarai.recursiveresources.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;
import nl.enjarai.recursiveresources.gui.FolderedPackSelectionScreen;
import nl.enjarai.shared_resources.api.DefaultGameResources;
import nl.enjarai.shared_resources.api.GameResourceHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.function.Consumer;

@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    @Shadow
    protected abstract void applyPacks(PackRepository packRepository);

    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    /**
     * @author recursiveresources
     * @reason Replace the resource packs screen with a custom one.
     */
    @Redirect(
        method = "lambda$init$7",
        at = @At(
            value = "NEW",
            target = "(Lnet/minecraft/server/packs/repository/PackRepository;Ljava/util/function/Consumer;Ljava/nio/file/Path;Lnet/minecraft/network/chat/Component;)Lnet/minecraft/client/gui/screens/packs/PackSelectionScreen;")
    )
    private PackSelectionScreen initRackSelectionScreen(PackRepository repository, Consumer output, Path packDir, Component title) {
        var client = Minecraft.getInstance();
        var packRoots = new ArrayList<Path>();
        packRoots.add(client.getResourcePackDirectory());

        if (FabricLoader.getInstance().isModLoaded("shared-resources")) {
            var directory = GameResourceHelper.getPathFor(DefaultGameResources.RESOURCEPACKS);

            if (directory != null) {
                packRoots.add(directory);
            }
        }

        return new FolderedPackSelectionScreen(
            this, client.getResourcePackRepository(),
            this::applyPacks, client.getResourcePackDirectory().toFile(),
            Component.translatable("resourcePack.title"),
            packRoots
        );
    }
}
