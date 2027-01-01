package io.github.azenenen.burfinal.command;

import java.util.List;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** How answers to administrators look. */
final class Reply {

    private static final TextColor TITLE = TextColor.color(0xC58BFF);
    private static final int PAGE = 12;

    private Reply() {}

    static void title(Audience to, String text) {
        to.sendMessage(Component.text(text, TITLE));
    }

    static void ok(Audience to, String text) {
        to.sendMessage(Component.text(text, NamedTextColor.GREEN));
    }

    static void problem(Audience to, String text) {
        to.sendMessage(Component.text(text, NamedTextColor.RED));
    }

    static void hint(Audience to, String text) {
        to.sendMessage(Component.text(text, NamedTextColor.GRAY));
    }

    static void line(Audience to, String name, Object value) {
        to.sendMessage(Component.text("  " + name + ": ", NamedTextColor.GRAY)
                .append(value instanceof ComponentLike component ? component.asComponent().colorIfAbsent(NamedTextColor.WHITE) : Component.text(String.valueOf(value), NamedTextColor.WHITE)));
    }

    /** A text that puts a command into the chat of whoever clicks on it. */
    static Component link(Component text, String command, String hover) {
        return text.hoverEvent(HoverEvent.showText(Component.text(hover, NamedTextColor.GRAY))).clickEvent(ClickEvent.suggestCommand(command));
    }

    /** One page of a long list. @param command what shows another page, without its number */
    static void pages(Audience to, String title, List<Component> lines, int page, String command) {
        var pages = Math.max(1, (lines.size() + PAGE - 1) / PAGE);
        var shown = Math.clamp(page, 1, pages);
        title(to, title + (pages == 1 ? "" : " (page " + shown + " of " + pages + ")"));
        if (lines.isEmpty()) {
            hint(to, "  Nothing");
        }
        lines.stream().skip((shown - 1L) * PAGE).limit(PAGE).forEach(line -> to.sendMessage(Component.text("  ").append(line)));
        if (shown < pages) {
            to.sendMessage(Component.text("  Next page", NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand(command + " " + (shown + 1))));
        }
    }
}
