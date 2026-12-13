package dev.tommyjs.craftreel.replay;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.injector.ChannelInjector;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.NettyManager;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import io.github.retrooper.packetevents.impl.netty.NettyManagerImpl;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public final class TestPacketEvents {

    private static final List<PacketWrapper<?>> SENT = new ArrayList<>();
    private static volatile ServerVersion version = ServerVersion.getLatest();

    private TestPacketEvents() {
    }

    public static synchronized void use(ServerVersion serverVersion) {
        version = serverVersion;
        if (PacketEvents.getAPI() == null) {
            PacketEvents.setAPI(new OfflineApi());
        }
    }

    public static synchronized List<PacketWrapper<?>> takeSent() {
        List<PacketWrapper<?>> sent = new ArrayList<>(SENT);
        SENT.clear();
        return sent;
    }

    private static synchronized void record(PacketWrapper<?> packet) {
        SENT.add(packet);
    }

    private static final class OfflineApi extends PacketEventsAPI<Object> {

        private final NettyManager netty = new NettyManagerImpl();
        private final PlayerManager players = (PlayerManager) Proxy.newProxyInstance(
            TestPacketEvents.class.getClassLoader(), new Class<?>[]{PlayerManager.class},
            (proxy, method, args) -> {
                if (method.getName().startsWith("sendPacket") && args != null && args.length >= 2
                    && args[1] instanceof PacketWrapper<?> packet) {
                    record(packet);
                    return null;
                }
                throw new UnsupportedOperationException(method.getName());
            });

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
            return () -> version;
        }

        @Override
        public ProtocolManager getProtocolManager() {
            throw new UnsupportedOperationException();
        }

        @Override
        public PlayerManager getPlayerManager() {
            return players;
        }

        @Override
        public NettyManager getNettyManager() {
            return netty;
        }

        @Override
        public ChannelInjector getInjector() {
            throw new UnsupportedOperationException();
        }

    }

}
