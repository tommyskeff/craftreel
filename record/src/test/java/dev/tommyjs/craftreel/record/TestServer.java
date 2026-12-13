package dev.tommyjs.craftreel.record;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.SimplePluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class TestServer {

    private static final Logger LOGGER = Logger.getLogger("craftreel-test");
    private static final List<Runnable> TASKS = new ArrayList<>();
    private static Plugin plugin;

    private TestServer() {
    }

    public static synchronized Plugin plugin() {
        if (plugin == null) {
            Server server = stub(Server.class, (name, args) -> switch (name) {
                case "getLogger" -> LOGGER;
                case "getName", "getVersion", "getBukkitVersion" -> "test";
                case "isPrimaryThread" -> true;
                default -> null;
            });
            SimplePluginManager manager = new SimplePluginManager(server, new SimpleCommandMap(server));
            BukkitScheduler scheduler = stub(BukkitScheduler.class, (name, args) -> {
                if (name.startsWith("runTask")) {
                    Runnable task = (Runnable) args[1];
                    TASKS.add(task);
                    return stub(BukkitTask.class, (method, ignored) -> switch (method) {
                        case "getTaskId" -> TASKS.size();
                        case "cancel" -> TASKS.remove(task);
                        default -> null;
                    });
                }
                return null;
            });
            Bukkit.setServer(stub(Server.class, (name, args) -> switch (name) {
                case "getLogger" -> LOGGER;
                case "getName", "getVersion", "getBukkitVersion" -> "test";
                case "isPrimaryThread" -> true;
                case "getPluginManager" -> manager;
                case "getScheduler" -> scheduler;
                default -> null;
            }));
            plugin = stub(Plugin.class, (name, args) -> switch (name) {
                case "isEnabled" -> true;
                case "getName" -> "test";
                case "getLogger" -> LOGGER;
                default -> null;
            });
        }
        return plugin;
    }

    public static void runTasks() {
        for (Runnable task : new ArrayList<>(TASKS)) {
            task.run();
        }
    }

    public static <E extends Event> Runnable listen(HandlerList handlers, Class<E> type, Consumer<E> listener) {
        RegisteredListener registered = new RegisteredListener(new Listener() {
        }, (ignored, event) -> {
            if (type.isInstance(event)) {
                listener.accept(type.cast(event));
            }
        }, EventPriority.NORMAL, plugin(), false);
        handlers.register(registered);
        return () -> handlers.unregister(registered);
    }

    public static World world(String name) {
        UUID id = UUID.randomUUID();
        return stub(World.class, (method, args) -> switch (method) {
            case "getName" -> name;
            case "getUID" -> id;
            default -> null;
        });
    }

    @SuppressWarnings("unchecked")
    public static <T> T stub(Class<T> type, Handler handler) {
        return (T) Proxy.newProxyInstance(TestServer.class.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> switch (method.getName()) {
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> type.getSimpleName() + " stub";
                default -> handler.invoke(method.getName(), args);
            });
    }

    public interface Handler {

        Object invoke(String method, Object[] args);

    }

}
