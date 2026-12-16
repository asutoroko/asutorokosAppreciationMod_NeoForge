package dev.iku.appreciation;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Set;

@Mod(value = "appreciation", dist = Dist.CLIENT)
public final class Appreciation {
    static final Logger LOGGER = LogUtils.getLogger();
    private static Appreciation instance;

    private final FontLibrary library = new FontLibrary(FMLPaths.GAMEDIR.get().resolve("fonts"));
    private final Path config = FMLPaths.CONFIGDIR.get().resolve("appreciation-client.json");
    private final KeyMapping open = new KeyMapping("key.appreciation.open", GLFW.GLFW_KEY_F8, "key.categories.misc");
    private FontSettings saved = FontSettings.read(config);
    private FontSettings current = saved;
    private LocalGlyphs glyphs;
    private FontSet target;
    private Set<FontOption> fontOptions = Set.of();
    private int ticks;
    private int guiScale = 2;
    private boolean scanFailed;

    public Appreciation(IEventBus bus, ModContainer container) {
        instance = this;
        refresh(true);
        bus.addListener(this::registerKeys);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new FontScreen(parent, this));
        NeoForge.EVENT_BUS.addListener(this::onTick);
    }

    private void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(open);
    }

    private void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (open.consumeClick()) {
            if (minecraft.screen == null && minecraft.getOverlay() == null) {
                minecraft.setScreen(new FontScreen(null, this));
            }
        }

        // Match the glyph texture resolution to the screen. Minecraft samples it with nearest filtering.
        int scale = Math.clamp(Math.round(minecraft.getWindow().getGuiScale()), 1, 5);
        if (guiScale != scale && minecraft.getOverlay() == null) {
            guiScale = scale;
            if (current.antialias() && glyphs.enabled()) {
                install(current);
            }
        }

        // A cheap directory snapshot also picks up external edits and atomic replacements.
        if (++ticks >= 40 && minecraft.getOverlay() == null) {
            ticks = 0;
            refresh(false);
        }
    }

    void refresh(boolean force) {
        try {
            boolean changed = library.scan(force);
            scanFailed = false;
            if (changed) {
                install(current);
            }
        } catch (IOException | UncheckedIOException | SecurityException e) {
            if (!scanFailed) {
                LOGGER.warn("Cannot read {}", library.folder(), e);
            }
            scanFailed = true;
            if (glyphs == null) {
                install(current);
            }
        }
    }

    private void install(FontSettings settings) {
        LocalGlyphs next = new LocalGlyphs(library, settings, guiScale);
        current = settings;
        glyphs = next;
        if (target != null) {
            // Rebuild only the default FontSet, including its glyph metrics and texture cache.
            target.reload(fontOptions);
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.gui != null) {
                minecraft.gui.getChat().rescaleChat();
            }
        }
    }

    public static GlyphProvider attach(FontSet fontSet, Set<FontOption> options) {
        if (instance == null) {
            return null;
        }
        instance.target = fontSet;
        instance.fontOptions = Set.copyOf(options);
        return instance.glyphs != null && instance.glyphs.enabled() ? instance.glyphs : null;
    }

    public static void detach(FontSet fontSet) {
        if (instance != null && instance.target == fontSet) {
            instance.target = null;
        }
    }

    public static boolean showShadow() {
        return instance == null || instance.glyphs == null || !instance.glyphs.enabled() || instance.current.shadow();
    }

    void preview(FontSettings settings) {
        if (!settings.equals(current)) {
            install(settings);
        }
    }

    void save() throws IOException {
        current.save(config);
        saved = current;
    }

    void discard() {
        preview(saved);
    }

    FontSettings settings() { return current; }
    FontLibrary library() { return library; }
    LocalGlyphs glyphs() { return glyphs; }
    boolean scanFailed() { return scanFailed; }
}
