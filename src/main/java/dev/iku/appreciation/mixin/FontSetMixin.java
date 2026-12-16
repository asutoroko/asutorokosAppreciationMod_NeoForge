package dev.iku.appreciation.mixin;

import com.mojang.blaze3d.font.GlyphProvider;
import dev.iku.appreciation.Appreciation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Mixin(FontSet.class)
abstract class FontSetMixin {
    @Shadow private List<GlyphProvider> activeProviders;

    @Inject(method = "reload(Ljava/util/Set;)V", at = @At("RETURN"))
    private void appreciation$attach(Set<FontOption> options, CallbackInfo ci) {
        FontSet self = (FontSet) (Object) this;
        if (Minecraft.DEFAULT_FONT.equals(self.name())) {
            GlyphProvider provider = Appreciation.attach(self, options);
            if (provider != null) {
                var providers = new ArrayList<GlyphProvider>(activeProviders.size() + 1);
                providers.add(provider);
                providers.addAll(activeProviders);
                activeProviders = List.copyOf(providers);
            }
        }
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void appreciation$detach(CallbackInfo ci) {
        Appreciation.detach((FontSet) (Object) this);
    }
}
