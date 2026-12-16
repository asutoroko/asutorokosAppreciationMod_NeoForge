package dev.iku.appreciation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public record FontSettings(Map<Slot, String> faces, int size, int offset, boolean bold,
                           boolean shadow, boolean antialias) {
    public static final String VANILLA = "<vanilla>";
    public static final int MIN_SIZE = 7;
    public static final int MAX_SIZE = 13;
    public static final int MAX_OFFSET = 3;
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    public enum Slot {
        PRIMARY, CJK, LATIN, NUMBERS, SYMBOLS;

        public String key() {
            return "appreciation.slot." + name().toLowerCase(Locale.ROOT);
        }

        public static Slot forCodePoint(int codePoint) {
            if (Character.isDigit(codePoint)) {
                return NUMBERS;
            }
            if (codePoint >= 0x3000 && codePoint <= 0x303F || codePoint >= 0xFF01 && codePoint <= 0xFF60) {
                return CJK;
            }
            return switch (Character.UnicodeScript.of(codePoint)) {
                case HAN, HIRAGANA, KATAKANA, HANGUL, BOPOMOFO -> CJK;
                case LATIN -> LATIN;
                case COMMON, INHERITED -> SYMBOLS;
                default -> PRIMARY;
            };
        }
    }

    public FontSettings {
        faces = faces == null ? Map.of() : Map.copyOf(faces);
        size = Math.clamp(size, MIN_SIZE, MAX_SIZE);
        offset = Math.clamp(offset, -MAX_OFFSET, MAX_OFFSET);
    }

    // An empty primary selects the first usable file. Empty overrides follow the primary.
    public static FontSettings defaults() {
        return new FontSettings(Map.of(), 9, 0, false, true, true);
    }

    public static FontSettings vanilla() {
        return defaults().withFace(Slot.PRIMARY, VANILLA);
    }

    public String face(Slot slot) {
        return faces.getOrDefault(slot, "");
    }

    public FontSettings withFace(Slot slot, String name) {
        var selections = new EnumMap<Slot, String>(Slot.class);
        selections.putAll(faces);
        if (name.isEmpty()) {
            selections.remove(slot);
        } else {
            selections.put(slot, name);
        }
        return new FontSettings(selections, size, offset, bold, shadow, antialias);
    }

    public static FontSettings read(Path path) {
        if (Files.notExists(path)) {
            return defaults();
        }
        try (var input = Files.newBufferedReader(path)) {
            FontSettings settings = JSON.fromJson(input, FontSettings.class);
            return settings == null ? vanilla() : settings;
        } catch (IOException | JsonParseException | IllegalArgumentException | NullPointerException e) {
            Appreciation.LOGGER.warn("Invalid font settings at {}, using Minecraft fonts", path, e);
            return vanilla();
        }
    }

    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "appreciation-", ".tmp");
        try {
            Files.writeString(temp, JSON.toJson(this));
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
