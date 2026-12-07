package dev.tommyjs.craftreel.converter.data;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class LegacyItemNames {

    private static final String RESOURCE = "/dev/tommyjs/craftreel/converter/legacy-items.txt";
    private static final String NAMESPACE = "minecraft:";

    private static LegacyItemNames instance;

    private final Map<Integer, String> names;
    private final Map<String, Integer> ids;

    private LegacyItemNames(Map<Integer, String> names, Map<String, Integer> ids) {
        this.names = Map.copyOf(names);
        this.ids = Map.copyOf(ids);
    }

    public static synchronized @NotNull LegacyItemNames instance() {
        if (instance == null) {
            instance = read();
        }
        return instance;
    }

    public @Nullable String name(int id) {
        return names.get(id);
    }

    public @Nullable Integer id(@NotNull String name) {
        return ids.get(name.startsWith(NAMESPACE) ? name : NAMESPACE + name);
    }

    private static LegacyItemNames read() {
        Map<Integer, String> names = new HashMap<>();
        Map<String, Integer> ids = new HashMap<>();
        try (InputStream stream = LegacyItemNames.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException("The converter jar has no " + RESOURCE);
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split(" ");
                if (parts.length != 2) {
                    continue;
                }
                int id = Integer.parseInt(parts[0]);
                names.put(id, parts[1]);
                ids.put(parts[1], id);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return new LegacyItemNames(names, ids);
    }

}
