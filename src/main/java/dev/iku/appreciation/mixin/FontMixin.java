package dev.iku.appreciation.mixin;

import dev.iku.appreciation.Appreciation;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
abstract class FontMixin {
    // Both drawInternal overloads take the drop-shadow flag as their first boolean.
    @ModifyVariable(method = {
            "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I",
            "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 2)
    private boolean appreciation$shadow(boolean requested) {
        return requested && Appreciation.showShadow();
    }
}
