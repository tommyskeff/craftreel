package dev.tommyjs.craftreel.platform;

import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

final class MinecraftPlatforms {

    private static MinecraftPlatform current;

    private MinecraftPlatforms() {
    }

    static synchronized @NotNull MinecraftPlatform current() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    private static MinecraftPlatform load() {
        List<String> found = new ArrayList<>();
        Iterator<MinecraftPlatform> providers = ServiceLoader.load(MinecraftPlatform.class,
            MinecraftPlatform.class.getClassLoader()).iterator();
        while (true) {
            MinecraftPlatform platform;
            boolean supported;
            try {
                if (!providers.hasNext()) {
                    break;
                }
                platform = providers.next();
                supported = platform.supportsServer();
            } catch (LinkageError | ServiceConfigurationError ignored) {
                continue;
            }
            if (supported) {
                return platform;
            }
            found.add(platform.minecraftVersion());
        }
        throw new IllegalStateException("CraftReel has no platform for this server (" + Bukkit.getVersion()
            + "). Add the craftreel-platform module for its version; found " + (found.isEmpty() ? "none" : found));
    }

}
