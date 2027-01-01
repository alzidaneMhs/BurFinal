package io.github.azenenen.burfinal.guide;

import io.github.azenenen.burfinal.util.Text;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/** Divides texts into the pages of a book. Minecraft cuts off what does not fit on a page, so this counts the lines as the client does. */
final class Pages {

    static final int LINES = 14;

    /** Pixels in a line. A normal letter has six. */
    private static final int WIDTH = 114;

    private final List<Component> done = new ArrayList<>();
    private Component page = Component.empty();
    private int used;

    /** Adds a paragraph. It is never divided. @param gap empty lines above it, unless it is the first one of a page */
    void add(Component paragraph, int gap) {
        var lines = lines(paragraph);
        var space = used == 0 ? 0 : gap;
        if (used > 0 && used + space + lines > LINES) {
            next();
            space = 0;
        }
        for (int i = used == 0 ? 1 : 0; i <= space; i++) {
            page = page.appendNewline();
        }
        page = page.append(paragraph);
        used += space + lines;
    }

    /** What comes now begins on a new page. */
    void next() {
        if (used > 0) {
            done.add(page);
            page = Component.empty();
            used = 0;
        }
    }

    /** The number of the page on which the next paragraph begins if it is a new one. */
    int coming() {
        return done.size() + (used > 0 ? 2 : 1);
    }

    List<Component> finish() {
        next();
        return List.copyOf(done);
    }

    static int lines(Component text) {
        int lines = 0;
        var bold = text.hasDecoration(TextDecoration.BOLD);
        for (var line : Text.plain(text).split("\n", -1)) {
            lines += lines(line, bold);
        }
        return lines;
    }

    private static int lines(String text, boolean bold) {
        int lines = 1;
        int at = 0;
        for (var word : text.split(" ")) {
            var width = width(word, bold);
            if (at > 0 && at + width > WIDTH) {
                lines++;
                at = 0;
            }
            // A word that is longer than a line goes on in the next one.
            for (; width > WIDTH; width -= WIDTH) {
                lines++;
            }
            at += width + width(" ", bold);
        }
        return lines;
    }

    private static int width(String word, boolean bold) {
        return word.chars().map(letter -> switch (letter) {
            case 'i', '!', ',', '.', '\'', ':', ';', '|' -> 2;
            case 'l', '`' -> 3;
            case 'I', 't', '[', ']', ' ', '"' -> 4;
            case '(', ')', '{', '}', '<', '>', 'f', 'k', '*' -> 5;
            case '@', '~' -> 7;
            default -> letter < 0x250 ? 6 : 9;
        } + (bold ? 1 : 0)).sum();
    }
}
