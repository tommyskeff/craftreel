package dev.tommyjs.craftreel.record;

import dev.tommyjs.reel.recorder.ReelRecorder;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.Closeable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;

public interface MinecraftRecording extends Closeable {

    static MinecraftRecordingBuilder builder() {
        return new MinecraftRecordingBuilder();
    }

    void start();

    void stop();

    boolean isRunning();

    ReelRecorder getRecorder();

    Plugin getPlugin();

    long getCurrentFrame();

    void addTickListener(Runnable listener);

    void addPostTickListener(Runnable listener);

    void addStopListener(Runnable listener);

    void addErrorListener(@NotNull Consumer<? super RecordingError> listener);

    void reportError(@NotNull RecordingError error);

    boolean isStopOnError();

    long getTickNanos();

    long getTotalNanos();

    void addTimingSource(@NotNull LongSupplier nanos);

    <T> T getDefault(Class<T> type, Function<? super MinecraftRecording, ? extends T> factory);

    @Override
    void close();

}
