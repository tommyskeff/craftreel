package dev.tommyjs.craftreel.platform.v1_8.dynworld.operation;

public interface Operation {

    boolean execute(long maxTimeMillis);

    default void execute() {
        execute(0);
    }

}
