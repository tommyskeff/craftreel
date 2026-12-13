package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.craftreel.record.event.RecordingStartEvent;
import dev.tommyjs.craftreel.record.event.RecordingStopEvent;
import dev.tommyjs.reel.recorder.ReelRecorder;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.logging.Level;

public class MinecraftRecordingImpl implements MinecraftRecording {

    private final Plugin plugin;
    private final ReelRecorder recorder;
    private final boolean stopOnError;
    private final List<Runnable> stopListeners = new ArrayList<>();
    private final List<Runnable> tickListeners = new ArrayList<>();
    private final List<Runnable> postTickListeners = new ArrayList<>();
    private final List<Consumer<? super RecordingError>> errorListeners = new CopyOnWriteArrayList<>();
    private final List<LongSupplier> timingSources = new CopyOnWriteArrayList<>();
    private final Set<RecordingError.Stage> loggedStages = Collections.synchronizedSet(
        EnumSet.noneOf(RecordingError.Stage.class));
    private final Map<Class<?>, Object> defaults = Collections.synchronizedMap(new HashMap<>());

    private BukkitTask task;
    private volatile boolean running;
    private volatile long tickNanos;

    public MinecraftRecordingImpl(Plugin plugin, ReelRecorder recorder) {
        this(plugin, recorder, false);
    }

    public MinecraftRecordingImpl(Plugin plugin, ReelRecorder recorder, boolean stopOnError) {
        this.plugin = plugin;
        this.recorder = recorder;
        this.stopOnError = stopOnError;
        MinecraftPlatform platform = MinecraftPlatform.get();
        recorder.createEntity(CraftReelProtocol.Entities.RECORDING).recordState(CraftReelProtocol.Tracks.RECORDING_META,
            new RecordingMeta(platform.protocolVersion(), platform.minecraftVersion()));
    }

    @Override
    public void start() {
        if (running) {
            return;
        }

        running = true;
        this.task = new BukkitRunnable() {
            @Override
            public void run() {
                tick();
            }
        }.runTaskTimer(plugin, 1L, 1L);

        Bukkit.getPluginManager().callEvent(new RecordingStartEvent(this));
    }

    private void tick() {
        long start = System.nanoTime();
        try {
            dispatch(tickListeners, RecordingError.Stage.TICK);
            if (!running) {
                return;
            }
            try {
                recorder.advanceFrame();
            } catch (Throwable t) {
                reportError(new RecordingError(RecordingError.Stage.WRITE, t));
            }
            if (!running) {
                return;
            }
            dispatch(postTickListeners, RecordingError.Stage.POST_TICK);
        } finally {
            tickNanos += System.nanoTime() - start;
        }
    }

    @Override
    public void stop() {
        if (!running) {
            return;
        }

        running = false;

        if (task != null) {
            task.cancel();
            task = null;
        }

        for (Runnable listener : new ArrayList<>(stopListeners)) {
            try {
                listener.run();
            } catch (Throwable t) {
                reportError(new RecordingError(RecordingError.Stage.STOP, t));
            }
        }

        try {
            recorder.close();
        } catch (IOException | RuntimeException e) {
            reportError(new RecordingError(RecordingError.Stage.CLOSE, e));
        }

        Bukkit.getPluginManager().callEvent(new RecordingStopEvent(this));
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public ReelRecorder getRecorder() {
        return recorder;
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    @Override
    public long getCurrentFrame() {
        return recorder.currentFrame();
    }

    @Override
    public void addTickListener(Runnable listener) {
        tickListeners.add(listener);
    }

    @Override
    public void addPostTickListener(Runnable listener) {
        postTickListeners.add(listener);
    }

    @Override
    public void addStopListener(Runnable listener) {
        stopListeners.add(listener);
    }

    @Override
    public void addErrorListener(@NotNull Consumer<? super RecordingError> listener) {
        errorListeners.add(listener);
    }

    @Override
    public void reportError(@NotNull RecordingError error) {
        if (errorListeners.isEmpty()) {
            if (loggedStages.add(error.stage())) {
                plugin.getLogger().log(Level.WARNING, "craftreel " + stageName(error.stage()) + " failed",
                    error.cause());
            }
        } else {
            for (Consumer<? super RecordingError> listener : errorListeners) {
                try {
                    listener.accept(error);
                } catch (Throwable t) {
                    plugin.getLogger().log(Level.WARNING, "craftreel error listener failed", t);
                }
            }
        }

        if (stopOnError && running) {
            if (Bukkit.isPrimaryThread()) {
                stop();
            } else {
                Bukkit.getScheduler().runTask(plugin, this::stop);
            }
        }
    }

    @Override
    public boolean isStopOnError() {
        return stopOnError;
    }

    @Override
    public long getTickNanos() {
        return tickNanos;
    }

    @Override
    public long getTotalNanos() {
        long total = tickNanos;
        for (LongSupplier source : timingSources) {
            total += source.getAsLong();
        }
        return total;
    }

    @Override
    public void addTimingSource(@NotNull LongSupplier nanos) {
        timingSources.add(nanos);
    }

    @Override
    public <T> T getDefault(Class<T> type, Function<? super MinecraftRecording, ? extends T> factory) {
        return type.cast(defaults.computeIfAbsent(type, t -> factory.apply(this)));
    }

    @Override
    public void close() {
        stop();
    }

    private void dispatch(List<Runnable> listeners, RecordingError.Stage stage) {
        for (Runnable listener : new ArrayList<>(listeners)) {
            if (!running) {
                return;
            }
            try {
                listener.run();
            } catch (Throwable t) {
                reportError(new RecordingError(stage, t));
            }
        }
    }

    private static String stageName(RecordingError.Stage stage) {
        return stage.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

}
