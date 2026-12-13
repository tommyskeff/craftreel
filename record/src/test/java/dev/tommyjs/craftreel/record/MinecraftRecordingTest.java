package dev.tommyjs.craftreel.record;

import dev.tommyjs.reel.recorder.ReelRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftRecordingTest {

    @TempDir
    Path directory;

    @Test
    void reportsListenerErrorsToErrorListeners() {
        MinecraftRecording recording = recording(false);
        IllegalStateException failure = new IllegalStateException("tick");
        List<RecordingError> errors = new ArrayList<>();
        recording.addErrorListener(errors::add);
        recording.addTickListener(() -> {
            throw failure;
        });
        recording.addPostTickListener(() -> {
            throw new IllegalArgumentException("post");
        });

        recording.start();
        TestServer.runTasks();
        TestServer.runTasks();

        assertTrue(recording.isRunning());
        assertEquals(4, errors.size());
        assertEquals(RecordingError.Stage.TICK, errors.get(0).stage());
        assertSame(failure, errors.get(0).cause());
        assertEquals(RecordingError.Stage.POST_TICK, errors.get(1).stage());
        assertEquals(2, recording.getCurrentFrame());
        recording.stop();
    }

    @Test
    void stopsOnTheFirstErrorWhenAsked() {
        MinecraftRecording recording = recording(true);
        List<RecordingError> errors = new ArrayList<>();
        List<String> ran = new ArrayList<>();
        recording.addErrorListener(errors::add);
        recording.addTickListener(() -> {
            throw new IllegalStateException("tick");
        });
        recording.addTickListener(() -> ran.add("tick"));
        recording.addPostTickListener(() -> ran.add("post"));

        recording.start();
        TestServer.runTasks();

        assertFalse(recording.isRunning());
        assertEquals(1, errors.size());
        assertEquals(List.of(), ran);
        assertTrue(recording.isStopOnError());
    }

    @Test
    void reportsWriteAndStopListenerErrors() {
        ReelRecorder delegate = TestReel.recorder(directory.resolve("failing.reel"));
        IllegalStateException failure = new IllegalStateException("disk full");
        ReelRecorder failing = (ReelRecorder) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{ReelRecorder.class}, (proxy, method, args) -> {
                if (method.getName().equals("advanceFrame")) {
                    throw failure;
                }
                try {
                    return method.invoke(delegate, args);
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
            });
        MinecraftRecording recording = MinecraftRecording.builder()
            .setPlugin(TestServer.plugin())
            .setRecorder(failing)
            .build();
        List<RecordingError> errors = new ArrayList<>();
        recording.addErrorListener(errors::add);
        recording.addStopListener(() -> {
            throw new IllegalArgumentException("stop");
        });

        recording.start();
        TestServer.runTasks();
        recording.stop();

        assertEquals(List.of(RecordingError.Stage.WRITE, RecordingError.Stage.STOP),
            errors.stream().map(RecordingError::stage).toList());
        assertSame(failure, errors.get(0).cause());
    }

    @Test
    void addsTimingSourcesToTheTickTime() {
        MinecraftRecording recording = recording(false);
        recording.addTickListener(() -> {
            long until = System.nanoTime() + 1_000_000;
            while (System.nanoTime() < until) {
                Thread.onSpinWait();
            }
        });
        recording.addTimingSource(() -> 5_000);

        recording.start();
        TestServer.runTasks();
        recording.stop();

        assertTrue(recording.getTickNanos() >= 1_000_000, String.valueOf(recording.getTickNanos()));
        assertEquals(recording.getTickNanos() + 5_000, recording.getTotalNanos());
    }

    private MinecraftRecording recording(boolean stopOnError) {
        ReelRecorder recorder = TestReel.recorder(directory.resolve("recording.reel"));
        return MinecraftRecording.builder()
            .setPlugin(TestServer.plugin())
            .setRecorder(recorder)
            .setStopOnError(stopOnError)
            .build();
    }

}
