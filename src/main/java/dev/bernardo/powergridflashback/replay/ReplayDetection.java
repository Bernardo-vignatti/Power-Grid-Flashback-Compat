package dev.bernardo.powergridflashback.replay;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/** Detects the integrated server Flashback uses to play replays, without depending on its classes. */
public final class ReplayDetection {
    private static final String REPLAY_SERVER_CLASS = "com.moulberry.flashback.playback.ReplayServer";

    private ReplayDetection() {
    }

    public static boolean isReplayServer(@Nullable MinecraftServer server) {
        if (server == null)
            return false;
        for (Class<?> c = server.getClass(); c != null && c != MinecraftServer.class; c = c.getSuperclass()) {
            if (REPLAY_SERVER_CLASS.equals(c.getName()))
                return true;
        }
        return false;
    }

    /** A server-side level inside the ReplayServer (never the ClientLevel). */
    public static boolean isReplayLevel(@Nullable Level level) {
        return level instanceof ServerLevel serverLevel && isReplayServer(serverLevel.getServer());
    }

    /** The current server is a ReplayServer and we are on its thread. */
    public static boolean onReplayServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread() && isReplayServer(server);
    }
}
