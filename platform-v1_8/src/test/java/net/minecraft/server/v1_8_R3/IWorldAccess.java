package net.minecraft.server.v1_8_R3;

public interface IWorldAccess {

    void a(BlockPosition position);

    void b(BlockPosition position);

    void a(int minX, int minY, int minZ, int maxX, int maxY, int maxZ);

    void a(String sound, double x, double y, double z, float volume, float pitch);

    void a(EntityHuman source, String sound, double x, double y, double z, float volume, float pitch);

    void a(int particle, boolean force, double x, double y, double z, double offsetX, double offsetY,
           double offsetZ, int... data);

    void a(Entity entity);

    void b(Entity entity);

    void a(String record, BlockPosition position);

    void a(int type, BlockPosition position, int data);

    void a(EntityHuman source, int type, BlockPosition position, int data);

    void b(int entityId, BlockPosition position, int progress);

}
