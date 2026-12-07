package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.injector.ChannelInjector;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.NettyManager;
import io.github.retrooper.packetevents.impl.netty.NettyManagerImpl;

public final class PacketEventsRuntime {

    private static boolean started;

    private PacketEventsRuntime() {
    }

    public static synchronized void start() {
        if (started || PacketEvents.getAPI() != null) {
            started = true;
            return;
        }
        PacketEvents.setAPI(new OfflineApi());
        started = true;
    }

    private static final class OfflineApi extends PacketEventsAPI<Object> {

        private final NettyManager netty = new NettyManagerImpl();

        @Override
        public boolean isLoaded() {
            return true;
        }

        @Override
        public void init() {
        }

        @Override
        public boolean isInitialized() {
            return true;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public Object getPlugin() {
            return null;
        }

        @Override
        public ServerManager getServerManager() {
            return () -> ServerVersion.getLatest();
        }

        @Override
        public ProtocolManager getProtocolManager() {
            throw new UnsupportedOperationException("the converter has no network protocol");
        }

        @Override
        public PlayerManager getPlayerManager() {
            throw new UnsupportedOperationException("the converter has no players");
        }

        @Override
        public NettyManager getNettyManager() {
            return netty;
        }

        @Override
        public ChannelInjector getInjector() {
            throw new UnsupportedOperationException("the converter has no channels");
        }

    }

}
