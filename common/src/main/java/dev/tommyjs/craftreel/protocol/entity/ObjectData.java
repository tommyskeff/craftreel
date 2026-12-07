package dev.tommyjs.craftreel.protocol.entity;

import dev.tommyjs.craftreel.util.Vec3;
import org.jetbrains.annotations.NotNull;

public final class ObjectData {

    public static final int ITEM_FRAME_WIDTH_PIXELS = 12;
    public static final int ITEM_FRAME_HEIGHT_PIXELS = 12;

    private static final int HANGING_RECORDED = 1 << 30;
    private static final double HANGING_INSET = 0.46875;

    private ObjectData() {
    }

    public static int fallingBlock(int state) {
        return state;
    }

    public static int fallingBlockState(int objectData) {
        return objectData;
    }

    public static int itemFrame(@NotNull HangingFacing facing) {
        return HANGING_RECORDED | facing.horizontalIndex();
    }

    public static int painting(int variant, @NotNull HangingFacing facing) {
        return HANGING_RECORDED | variant << 2 | facing.horizontalIndex();
    }

    public static boolean hasHanging(int objectData) {
        return (objectData & HANGING_RECORDED) != 0;
    }

    public static @NotNull HangingFacing hangingFacing(int objectData) {
        return HangingFacing.ofHorizontalIndex(objectData);
    }

    public static int paintingVariant(int objectData) {
        return (objectData & ~HANGING_RECORDED) >>> 2;
    }

    public static @NotNull Vec3 hangingBlock(double x, double y, double z, @NotNull HangingFacing facing, int widthPixels,
                                             int heightPixels) {
        HangingFacing along = facing.rotateCounterClockwise();
        double widthOffset = widthPixels % 32 == 0 ? 0.5 : 0.0;
        double heightOffset = heightPixels % 32 == 0 ? 0.5 : 0.0;
        double blockX = Math.round(x - 0.5 + facing.offsetX() * HANGING_INSET - along.offsetX() * widthOffset);
        double blockY = Math.round(y - 0.5 - heightOffset);
        double blockZ = Math.round(z - 0.5 + facing.offsetZ() * HANGING_INSET - along.offsetZ() * widthOffset);
        return new Vec3(blockX, blockY, blockZ);
    }

}
