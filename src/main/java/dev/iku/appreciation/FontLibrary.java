package dev.iku.appreciation;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class FontLibrary {
    private record FileInfo(Path path, long bytes, FileTime modified) {}

    private final Path folder;
    // Keep recently previewed faces without retaining a whole collection of large CJK fonts.
    private final Map<FileInfo, Optional<Font>> cache = new LinkedHashMap<>(12, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<FileInfo, Optional<Font>> eldest) {
            return size() > 8;
        }
    };
    private Map<String, FileInfo> files = Map.of();

    FontLibrary(Path folder) {
        this.folder = folder;
    }

    Path folder() {
        return folder;
    }

    List<String> names() {
        return List.copyOf(files.keySet());
    }

    // Only files actually used by a selection are parsed. Never resolve paths from JSON.
    Optional<Font> load(String name) {
        FileInfo file = files.get(name);
        return file == null ? Optional.empty() : cache.computeIfAbsent(file, this::read);
    }

    private Optional<Font> read(FileInfo file) {
        // Loading from a stream allows the original file to be replaced on Windows.
        try (var input = Files.newInputStream(file.path())) {
            return Optional.of(Font.createFont(Font.TRUETYPE_FONT, input));
        } catch (FontFormatException | IOException | RuntimeException e) {
            Appreciation.LOGGER.warn("Cannot load font {}: {}", file.path(), e.getMessage());
            return Optional.empty();
        }
    }

    boolean scan(boolean force) throws IOException {
        Files.createDirectories(folder);
        var next = new LinkedHashMap<String, FileInfo>();
        try (var entries = Files.list(folder)) {
            var paths = entries.filter(FontLibrary::isFont)
                    .sorted((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.toString(), b.toString()))
                    .toList();
            for (Path path : paths) {
                try {
                    var attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                    if (attributes.isRegularFile()) {
                        next.put(path.getFileName().toString(),
                                new FileInfo(path, attributes.size(), attributes.lastModifiedTime()));
                    }
                } catch (java.nio.file.NoSuchFileException ignored) {
                    // A font was moved between listing and reading its metadata.
                }
            }
        }
        if (!force && files.equals(next)) {
            return false;
        }
        files = next;
        if (force) {
            cache.clear();
        } else {
            cache.keySet().retainAll(next.values());
        }
        return true;
    }

    private static boolean isFont(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".ttf") || name.endsWith(".otf");
    }
}
