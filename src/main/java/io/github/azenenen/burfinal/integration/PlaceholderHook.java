package io.github.azenenen.burfinal.integration;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/** The placeholders that start with {@code %burfinal_}. Only load this class if PlaceholderAPI is installed. */
final class PlaceholderHook extends PlaceholderExpansion {

    private final String version;
    private final Supplier<Map<UUID, Map<String, String>>> written;

    /** @param written the texts for everybody on the server. Some plugins ask from other threads, so they are written before */
    PlaceholderHook(String version, Supplier<Map<UUID, Map<String, String>>> written) {
        this.version = version;
        this.written = written;
    }

    @Override
    public String getIdentifier() {
        return "burfinal";
    }

    @Override
    public String getAuthor() {
        return "azenenen";
    }

    @Override
    public String getVersion() {
        return version;
    }

    /** Stay registered when PlaceholderAPI is reloaded. */
    @Override
    public boolean persist() {
        return true;
    }

    /** Everything is empty for players who are not on the server, and {@code null} for unknown placeholders. */
    @Override
    public String onRequest(OfflinePlayer player, String name) {
        var wanted = name.toLowerCase(Locale.ROOT);
        if (!Placeholders.NAMES.contains(wanted)) {
            return null;
        }
        return player == null ? "" : written.get().getOrDefault(player.getUniqueId(), Map.of()).getOrDefault(wanted, "");
    }
}
