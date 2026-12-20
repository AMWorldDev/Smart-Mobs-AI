package com.smartanimals.client;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class GuiTextCache {

    private static GuiCache<String> localized;
    private static GuiCache<Component> components;
    private static GuiCache<String> fitted;
    private static GuiCache<List<String>> wrapped;
    private static GuiCache<Integer> widths;

    private GuiTextCache() {
    }

    private static GuiCache<String> localized() {
        GuiCache<String> c = localized;
        if (c == null || !c.isActive()) {
            localized = c = GuiCacheCore.get().tryCache("gui.text.lang", String.class);
        }
        return c;
    }

    private static GuiCache<Component> components() {
        GuiCache<Component> c = components;
        if (c == null || !c.isActive()) {
            components = c = GuiCacheCore.get().tryCache("gui.text.component", Component.class);
        }
        return c;
    }

    private static GuiCache<String> fitted() {
        GuiCache<String> c = fitted;
        if (c == null || !c.isActive()) {
            fitted = c = GuiCacheCore.get().tryCache("gui.text.fit", String.class);
        }
        return c;
    }

    private static GuiCache<List<String>> wrapped() {
        GuiCache<List<String>> c = wrapped;
        if (c == null || !c.isActive()) {
            wrapped = c = GuiCacheCore.get().tryCache("gui.text.wrap", List.class);
        }
        return c;
    }

    private static GuiCache<Integer> widths() {
        GuiCache<Integer> c = widths;
        if (c == null || !c.isActive()) {
            widths = c = GuiCacheCore.get().tryCache("gui.text.width", Integer.class);
        }
        return c;
    }

    public static String localized(String key) {
        GuiCache<String> cache = localized();
        if (cache != null) {
            String cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
        }
        String resolved = Component.translatable(key).getString();
        if (cache != null) {
            cache.put(key, resolved);
        }
        return resolved;
    }

    public static Component fittedComponent(Font font, String source, int room) {
        if (room <= 0) {
            return Component.literal("");
        }
        String key = room + "\u0000" + source;
        GuiCache<Component> cache = components();
        if (cache != null) {
            Component cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
        }
        Component result = Component.literal(fit(font, source, room));
        if (cache != null) {
            cache.put(key, result);
        }
        return result;
    }

    public static String fit(Font font, String text, int maxWidth, String ellipsis) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String tail = ellipsis == null ? "" : ellipsis;
        if (maxWidth <= 0) {
            return "";
        }

        if (width(font, text) <= maxWidth) {
            return text;
        }
        String key = maxWidth + "\u0000" + tail + "\u0000" + text;
        GuiCache<String> cache = fitted();
        if (cache != null) {
            String cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
        }
        String result = measure(font, text, maxWidth, tail);
        if (cache != null) {
            cache.put(key, result);
        }
        return result;
    }

    public static String fit(Font font, String text, int maxWidth) {
        return fit(font, text, maxWidth, "...");
    }

    public static int width(Font font, String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        GuiCache<Integer> cache = widths();
        if (cache != null) {
            Integer cached = cache.get(text);
            if (cached != null) {
                return cached;
            }
        }
        int w = font.width(text);
        if (cache != null) {
            cache.put(text, w);
        }
        return w;
    }

    private static String measure(Font font, String text, int maxWidth, String ellipsis) {
        if (font.width(text) <= maxWidth) {
            return text;
        }

        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (font.width(text.substring(0, mid) + ellipsis) <= maxWidth) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }

        if (low > 0 && low < text.length() && Character.isHighSurrogate(text.charAt(low - 1))) {
            low--;
        }
        return low <= 0 ? ellipsis : text.substring(0, low) + ellipsis;
    }

    public static List<String> wrap(Font font, String text, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        String key = maxWidth + "\u0000" + text;
        GuiCache<List<String>> cache = wrapped();
        if (cache != null) {
            List<String> cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
        }
        List<String> lines = measureWrap(font, text, maxWidth);
        if (cache != null) {
            cache.put(key, lines);
        }
        return lines;
    }

    private static List<String> measureWrap(Font font, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (maxWidth < 8) {
            lines.add(text);
            return List.copyOf(lines);
        }
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }

            while (font.width(word) > maxWidth) {
                int cut = word.length();
                while (cut > 1 && font.width(word.substring(0, cut)) > maxWidth) {
                    cut--;
                }
                if (Character.isHighSurrogate(word.charAt(cut - 1))) {
                    cut = Math.max(1, cut - 1);
                }
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                lines.add(word.substring(0, cut));
                word = word.substring(cut);
            }
            if (current.length() == 0) {
                current.append(word);
            } else if (font.width(current + " " + word) <= maxWidth) {
                current.append(' ').append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return List.copyOf(lines);
    }
}
