package dev.iku.appreciation;

import dev.iku.appreciation.FontSettings.Slot;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

final class FontScreen extends Screen {
    private final Screen parent;
    private final Appreciation mod;
    private final List<Button> rows = new ArrayList<>();
    private Slot picking;
    private EditBox search;
    private Button previous;
    private Button next;
    private List<String> files = List.of();
    private List<String> filtered = List.of();
    private int first;
    private int left;
    private int top;
    private int panelWidth;
    private boolean saveFailed;

    FontScreen(Screen parent, Appreciation mod) {
        super(Component.literal("Appreciation"));
        this.parent = parent;
        this.mod = mod;
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("appreciation." + key, args);
    }

    private Button button(int x, int y, int w, Component text, Runnable action) {
        return addRenderableWidget(Button.builder(text, button -> action.run())
                .bounds(left + x, top + y, w, 20).build());
    }

    @Override
    protected void init() {
        panelWidth = Math.min(380, width - 20);
        left = (width - panelWidth) / 2;
        top = Math.max(3, (height - 224) / 2);
        files = mod.library().names();
        rows.clear();
        if (picking == null) {
            initSettings();
        } else {
            initPicker();
        }
    }

    private void initSettings() {
        FontSettings s = mod.settings();
        int half = (panelWidth - 4) / 2;
        int third = (panelWidth - 8) / 3;
        faceButton(0, 48, panelWidth, Slot.PRIMARY);
        faceButton(0, 70, half, Slot.CJK);
        faceButton(half + 4, 70, half, Slot.LATIN);
        faceButton(0, 92, half, Slot.NUMBERS);
        faceButton(half + 4, 92, half, Slot.SYMBOLS);

        number(0, half, "size", s.size(), FontSettings.MIN_SIZE, FontSettings.MAX_SIZE,
                size -> change(new FontSettings(s.faces(), size, s.offset(), s.bold(), s.shadow(), s.antialias())));
        number(half + 4, half, "offset", s.offset(), -FontSettings.MAX_OFFSET, FontSettings.MAX_OFFSET,
                offset -> change(new FontSettings(s.faces(), s.size(), offset, s.bold(), s.shadow(), s.antialias())));
        button(0, 136, third, toggle("bold", s.bold()),
                () -> change(new FontSettings(s.faces(), s.size(), s.offset(), !s.bold(), s.shadow(), s.antialias())));
        button(third + 4, 136, third, toggle("shadow", s.shadow()),
                () -> change(new FontSettings(s.faces(), s.size(), s.offset(), s.bold(), !s.shadow(), s.antialias())));
        button((third + 4) * 2, 136, panelWidth - 2 * (third + 4), toggle("aa", s.antialias()),
                () -> change(new FontSettings(s.faces(), s.size(), s.offset(), s.bold(), s.shadow(), !s.antialias())));

        button(0, 158, half, label("folder"), this::openFolder)
                .setTooltip(Tooltip.create(Component.literal(mod.library().folder().toString())));
        button(half + 4, 158, half, label("refresh"), () -> {
            mod.refresh(true);
            rebuildWidgets();
        });
        button(0, 203, third, label("reset"), () -> change(FontSettings.vanilla()));
        button(third + 4, 203, third, CommonComponents.GUI_CANCEL, this::onClose);
        button((third + 4) * 2, 203, panelWidth - 2 * (third + 4), label("apply"), this::save);
    }

    private void faceButton(int x, int y, int w, Slot slot) {
        String selected = mod.settings().face(slot);
        Component name = displayName(slot, selected);
        var caption = Component.translatable(slot.key()).append("  ");
        String text = name.getString();
        if (text.toLowerCase(Locale.ROOT).matches(".*\\.(ttf|otf)$")) {
            text = text.substring(0, text.length() - 4);
        }
        int available = w - 12 - font.width(caption);
        if (font.width(text) > available) {
            text = font.plainSubstrByWidth(text, Math.max(0, available - font.width("..."))) + "...";
        }
        caption.append(text);
        button(x, y, w, caption, () -> {
            picking = slot;
            first = 0;
            rebuildWidgets();
        }).setTooltip(Tooltip.create(name));
    }

    private Component displayName(Slot slot, String choice) {
        if (FontSettings.VANILLA.equals(choice)) {
            return label("vanilla");
        }
        if (!choice.isEmpty()) {
            return Component.literal(choice);
        }
        if (slot != Slot.PRIMARY) {
            return label("inherit");
        }
        String primary = mod.glyphs().primaryName();
        return primary.isEmpty() ? label("auto") : label("auto_file", primary);
    }

    private static Component toggle(String option, boolean on) {
        return label(option, on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private void number(int x, int w, String key, int value, int min, int max, IntConsumer action) {
        var minus = button(x, 114, 21, Component.literal("-"), () -> action.accept(value - 1));
        var plus = button(x + w - 21, 114, 21, Component.literal("+"), () -> action.accept(value + 1));
        minus.active = value > min;
        plus.active = value < max;
        minus.setTooltip(Tooltip.create(label(key, Math.max(min, value - 1))));
        plus.setTooltip(Tooltip.create(label(key, Math.min(max, value + 1))));
    }

    private void initPicker() {
        top = 10;
        search = addRenderableWidget(new EditBox(font, left + 1, top + 19, panelWidth - 2, 18, label("search")));
        search.setMaxLength(128);
        int half = (panelWidth - 4) / 2;
        button(0, 42, half, label(picking == Slot.PRIMARY ? "auto" : "inherit"), () -> choose(""));
        button(half + 4, 42, half, label("vanilla"), () -> choose(FontSettings.VANILLA));

        int count = Math.max(1, (height - 110) / 22);
        for (int row = 0; row < count; row++) {
            int index = row;
            rows.add(button(0, 67 + 22 * row, panelWidth, Component.empty(),
                    () -> choose(filtered.get(first + index))));
        }
        int bottom = height - 39;
        previous = button(0, bottom, 28, Component.literal("<"), () -> scroll(-rows.size()));
        next = button(panelWidth - 28, bottom, 28, Component.literal(">"), () -> scroll(rows.size()));
        button(panelWidth / 2 - 42, bottom, 84, CommonComponents.GUI_BACK, this::onClose);
        search.setResponder(value -> {
            first = 0;
            filter();
        });
        filter();
        setInitialFocus(search);
    }

    private void filter() {
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        search.setSuggestion(search.getValue().isEmpty() ? label("search").getString() : null);
        filtered = files.stream().filter(name -> name.toLowerCase(Locale.ROOT).contains(query)).toList();
        scroll(0);
    }

    private void scroll(int delta) {
        first = Math.clamp(first + delta, 0, Math.max(0, filtered.size() - rows.size()));
        previous.active = first > 0;
        next.active = first + rows.size() < filtered.size();
        for (int row = 0; row < rows.size(); row++) {
            Button button = rows.get(row);
            int index = first + row;
            button.visible = index < filtered.size();
            if (button.visible) {
                String name = filtered.get(index);
                String prefix = mod.settings().face(picking).equals(name) ? "> " : "";
                button.setMessage(Component.literal(prefix + name));
            }
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (picking != null && vertical != 0) {
            scroll(vertical > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    private void choose(String file) {
        Slot slot = picking;
        picking = null;
        change(mod.settings().withFace(slot, file));
    }

    private void change(FontSettings settings) {
        saveFailed = false;
        mod.preview(settings);
        rebuildWidgets();
    }

    private void openFolder() {
        mod.refresh(false);
        if (!mod.scanFailed()) {
            Util.getPlatform().openFile(mod.library().folder().toFile());
        }
    }

    private void save() {
        try {
            mod.save();
            minecraft.setScreen(parent);
        } catch (IOException | SecurityException e) {
            saveFailed = true;
            Appreciation.LOGGER.warn("Cannot save font settings", e);
        }
    }

    @Override
    public void tick() {
        List<String> updated = mod.library().names();
        if (!files.equals(updated)) {
            files = updated;
            if (picking != null) {
                filter();
            } else {
                rebuildWidgets();
            }
        }
    }

    @Override
    public void onClose() {
        if (picking != null) {
            picking = null;
            rebuildWidgets();
        } else {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void removed() {
        mod.discard();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        if (picking != null) {
            var heading = Component.translatable(picking.key()).append("  (" + filtered.size() + ")");
            graphics.drawCenteredString(font, heading, center, top + 2, 0xFFFFFF);
            if (filtered.isEmpty()) {
                graphics.drawCenteredString(font, label(files.isEmpty() ? "empty" : "no_match"), center, top + 78, 0xD4DBE3);
            }
            return;
        }
        FontSettings s = mod.settings();
        graphics.drawCenteredString(font, title, center, top + 1, 0xFFFFFF);
        graphics.fill(left, top + 16, left + panelWidth, top + 43, 0xBC10161D);
        graphics.drawCenteredString(font, label("sample"), center, top + 25, 0xAEECD9);
        int half = (panelWidth - 4) / 2;
        graphics.drawCenteredString(font, label("size", s.size()), left + half / 2, top + 120, 0xFFFFFF);
        graphics.drawCenteredString(font, label("offset", s.offset()), left + half + 4 + half / 2, top + 120, 0xFFFFFF);
        Component status = label("count", files.size());
        boolean error = true;
        if (saveFailed) {
            status = label("save_error");
        } else if (mod.scanFailed()) {
            status = label("scan_error");
        } else if (!mod.glyphs().unavailable().isEmpty()) {
            status = label("unavailable", mod.glyphs().unavailable());
        } else {
            error = false;
            if (files.isEmpty()) {
                status = label("empty");
            }
        }
        String message = font.plainSubstrByWidth(status.getString(), panelWidth);
        graphics.drawCenteredString(font, message, center, top + 186, error ? 0xFFAB94 : 0xD4DBE3);
    }
}
