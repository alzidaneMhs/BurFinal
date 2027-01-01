package io.github.azenenen.burfinal.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Puts the files that come with the plugin into its folder. A file that the owner of the server has changed or deleted is
 * never touched again; one that is still as it was delivered is updated together with the plugin.
 */
public final class DefaultFiles {

    /** Remembers which version of a file was delivered. */
    static final String RECORD = ".delivered";

    /** What config.yml was in version 0.1.0, which had no such record. */
    private static final String FIRST_CONFIG = "burfinal:poc";

    private DefaultFiles() {}

    /** All files that come with the plugin, such as {@code bosses/mini/void_stalker.yml}. */
    public static List<String> names() throws IOException {
        return new String(read("/content-index.txt"), StandardCharsets.UTF_8).lines().filter(line -> !line.isBlank()).toList();
    }

    public static byte[] content(String name) throws IOException {
        return read("/content/" + name);
    }

    private static byte[] read(String path) throws IOException {
        try (InputStream stream = DefaultFiles.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException(path + " is missing in the plugin, so the JAR is damaged or was built wrongly");
            }
            return stream.readAllBytes();
        }
    }

    /** @return how many files were written */
    public static int install(Path folder) throws IOException {
        var record = folder.resolve(RECORD);
        var delivered = new TreeMap<String, String>();
        if (Files.exists(record)) {
            for (var line : Files.readAllLines(record)) {
                var space = line.indexOf(' ');
                if (space > 0) {
                    delivered.put(line.substring(space + 1), line.substring(0, space));
                }
            }
        }
        var before = Map.copyOf(delivered);
        int written = 0;
        for (var name : names()) {
            var content = content(name);
            var hash = hash(content);
            var target = folder.resolve(name);
            var known = delivered.get(name);
            var exists = Files.exists(target);
            var untouched = exists && (hash(Files.readAllBytes(target)).equals(known) || known == null && isFirstConfig(name, target));
            if (known == null && !exists || untouched && !hash.equals(known)) {
                Files.createDirectories(target.getParent());
                Files.write(target, content);
                delivered.put(name, hash);
                written++;
            } else if (known == null) {
                delivered.put(name, "changed");
            }
        }
        if (!before.equals(delivered)) {
            Files.createDirectories(folder);
            Files.write(record, delivered.entrySet().stream().map(entry -> entry.getValue() + " " + entry.getKey()).toList());
        }
        return written;
    }

    private static boolean isFirstConfig(String name, Path file) throws IOException {
        if (!name.equals("config.yml")) {
            return false;
        }
        var text = Files.readString(file);
        return text.contains(FIRST_CONFIG) && text.lines().anyMatch(line -> line.strip().equals("enabled: true"));
    }

    /** Line ends do not count as a change, because editors replace them. */
    static String hash(byte[] content) {
        try {
            var text = new String(content, StandardCharsets.UTF_8).replace("\r\n", "\n");
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)), 0, 12);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
