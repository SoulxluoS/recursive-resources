package nl.enjarai.recursiveresources.mixin.skip_spam_log;

import net.minecraft.server.packs.repository.Pack;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Pack.class)
public class PackMixin {

    @Redirect(
        method = "readPackMetadata",
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Throwable;)V")
    )
    private static void readPackMetadata(Logger instance, String s, Throwable throwable) {
        // Don't log anything
    }

    @Redirect(
        method = "readPackMetadata",
        at = @At(
            value = "INVOKE",
            target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V")
    )
    private static void readPackMetadata1(Logger instance, String s, Object o, Object o1) {
        // Don't log anything
    }

}
