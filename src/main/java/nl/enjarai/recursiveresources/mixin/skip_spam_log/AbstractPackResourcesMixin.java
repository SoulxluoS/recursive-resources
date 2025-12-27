package nl.enjarai.recursiveresources.mixin.skip_spam_log;

import com.mojang.serialization.DataResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Consumer;
import net.minecraft.server.packs.AbstractPackResources;

@Mixin(AbstractPackResources.class)
public abstract class AbstractPackResourcesMixin {
    @Redirect(
            method = "getMetadataFromStream",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/serialization/DataResult;ifError(Ljava/util/function/Consumer;)Lcom/mojang/serialization/DataResult;"
            )
    )
    private static <R> DataResult<R> recursiveresources$skipUnnessecaryLogging(DataResult<R> instance, Consumer<? super DataResult.Error<R>> consumer) {
        // Don't log anything
        return instance;
    }
}
