package nl.enjarai.recursiveresources.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import net.minecraft.server.packs.CompositePackResources;
import net.minecraft.server.packs.PackResources;

@Mixin(CompositePackResources.class)
public interface CompositePackResourcesAccessor {
    
    @Accessor("packResourcesStack")
    List<PackResources> getPackResourcesStack();
}
