package dev.tommyjs.craftreel.protocol.block;

public final class BlockState {

    public static final int AIR = 0;

    private BlockState() {
    }

    public static int legacy(int id, int data) {
        return (id & 0xFFF) << 4 | data & 0xF;
    }

    public static int legacyId(int state) {
        return state >> 4 & 0xFFF;
    }

    public static int legacyData(int state) {
        return state & 0xF;
    }

}
