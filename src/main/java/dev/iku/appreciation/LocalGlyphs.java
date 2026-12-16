package dev.iku.appreciation;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.SheetGlyphInfo;
import com.mojang.blaze3d.platform.NativeImage;
import dev.iku.appreciation.FontSettings.Slot;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;

import java.awt.Color;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/** Rasterize only code points actually requested by the game's default FontSet. */
final class LocalGlyphs implements GlyphProvider {
    private final FontSettings settings;
    private final Map<Slot, Font> faces = new EnumMap<>(Slot.class);
    private final FontRenderContext context;
    private final int scale;
    private String primaryName = "";
    private String unavailable = "";

    LocalGlyphs(FontLibrary library, FontSettings settings, int guiScale) {
        this.settings = settings;
        scale = settings.antialias() ? guiScale : 1;
        context = new FontRenderContext(null, settings.antialias(), true);
        for (Slot slot : Slot.values()) {
            String name = settings.face(slot);
            if (name.isEmpty() && slot == Slot.PRIMARY) {
                for (String candidate : library.names()) {
                    if (library.load(candidate).isPresent()) {
                        name = candidate;
                        break;
                    }
                }
                if (name.isEmpty() && !library.names().isEmpty()) {
                    unavailable = library.names().getFirst();
                }
            }
            if (name.isEmpty() || name.equals(FontSettings.VANILLA)) {
                continue;
            }
            var loaded = library.load(name);
            if (loaded.isEmpty()) {
                unavailable = name;
                continue;
            }
            if (slot == Slot.PRIMARY) {
                primaryName = name;
            }
            Font face = loaded.get();
            int style = settings.bold() ? face.getStyle() | Font.BOLD : face.getStyle();
            faces.put(slot, face.deriveFont(style, (float) (settings.size() * scale)));
        }
    }

    boolean enabled() {
        return !faces.isEmpty();
    }

    String primaryName() {
        return primaryName;
    }

    String unavailable() {
        return unavailable;
    }

    @Override
    public IntSet getSupportedGlyphs() {
        // Installed after vanilla's eager enumeration. Keep its obfuscated-text width buckets.
        return IntSets.EMPTY_SET;
    }

    @Override
    public GlyphInfo getGlyph(int codePoint) {
        int type = Character.getType(codePoint);
        if (type == Character.PRIVATE_USE || type == Character.CONTROL || type == Character.FORMAT
                || type == Character.SURROGATE || codePoint == 0xFFFD) {
            return null;
        }
        Slot slot = Slot.forCodePoint(codePoint);
        if (settings.face(slot).equals(FontSettings.VANILLA)) {
            return null;
        }
        Font face = faces.get(slot);
        if (face == null || !face.canDisplay(codePoint)) {
            face = faces.get(Slot.PRIMARY);
            if (face == null || !face.canDisplay(codePoint)) {
                return null;
            }
        }

        GlyphVector vector = face.createGlyphVector(context, Character.toChars(codePoint));
        if (vector.getGlyphCode(0) == face.getMissingGlyphCode()) {
            return null;
        }
        float advance = (float) vector.getGlyphPosition(vector.getNumGlyphs()).getX() / scale;
        if (!Float.isFinite(advance) || advance < 0 || advance > 31) {
            return null;
        }
        Rectangle bounds = vector.getPixelBounds(context, 0, 0);
        if (bounds.isEmpty()) {
            return Character.isSpaceChar(codePoint) ? (GlyphInfo.SpaceGlyphInfo) () -> advance : null;
        }
        if (bounds.width > 255 || bounds.height > 255) {
            return null;
        }
        return new Glyph(vector, bounds, advance, scale, settings.offset());
    }

    private record Glyph(GlyphVector vector, Rectangle bounds, float advance, int scale, int offset)
            implements GlyphInfo, SheetGlyphInfo {
        @Override public float getAdvance() { return advance; }
        @Override public int getPixelWidth() { return bounds.width; }
        @Override public int getPixelHeight() { return bounds.height; }
        @Override public float getOversample() { return scale; }
        @Override public float getBearingLeft() { return (float) bounds.x / scale; }
        @Override public float getBearingTop() { return (float) -bounds.y / scale - offset; }
        @Override public boolean isColored() { return false; }

        @Override
        public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> stitch) {
            return stitch.apply(this);
        }

        @Override
        public void upload(int x, int y) {
            var bitmap = new BufferedImage(bounds.width, bounds.height, BufferedImage.TYPE_BYTE_GRAY);
            var graphics = bitmap.createGraphics();
            try {
                graphics.setColor(Color.WHITE);
                graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        vector.getFontRenderContext().getAntiAliasingHint());
                graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                        RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                graphics.drawGlyphVector(vector, -bounds.x, -bounds.y);
            } finally {
                graphics.dispose();
            }
            byte[] pixels = ((DataBufferByte) bitmap.getRaster().getDataBuffer()).getData();
            try (var image = new NativeImage(NativeImage.Format.LUMINANCE, bounds.width, bounds.height, false)) {
                for (int row = 0; row < bounds.height; row++) {
                    for (int column = 0; column < bounds.width; column++) {
                        image.setPixelLuminance(column, row, pixels[row * bounds.width + column]);
                    }
                }
                image.upload(0, x, y, false);
            }
        }
    }
}
