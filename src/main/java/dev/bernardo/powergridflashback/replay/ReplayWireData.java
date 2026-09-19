package dev.bernardo.powergridflashback.replay;

import dev.bernardo.powergridflashback.PowerGridFlashbackCompat;
import dev.bernardo.powergridflashback.mixin.PacketSetAccessor;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.patryk3211.powergrid.collections.ModPackets;
import org.patryk3211.powergrid.electricity.wire.BaseWireEntity;
import org.patryk3211.powergrid.network.CustomPayloadWrapper;
import org.patryk3211.powergrid.network.packets.EntityDataS2CPacket;
import org.patryk3211.powergrid.utility.PlayerLookup;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Bridges Power Grid and Flashback for wire data (EntityDataS2CPacket).
 * <p>
 * Recording: makes the "powergrid:s2c" payload recordable and adds each wire's data to the snapshot.
 * Playback: the ReplayServer stores that data by entity id and re-sends it when the wire is paired
 * with the viewer, just like Power Grid does on a normal server.
 * <p>
 * Only touched when Power Grid is loaded ({@link PowerGridFlashbackCompat#isPowerGridLoaded()}).
 */
public final class ReplayWireData {
    /** Stored data for one wire on the ReplayServer: "full" has Item/Endpoints; "terminals" is the "V" packet of dynamic wires. */
    public static final class Stored {
        public CompoundTag full;
        public CompoundTag terminals;
    }

    private static final Map<MinecraftServer, Int2ObjectMap<Stored>> STORE = new WeakHashMap<>();
    private static final ThreadLocal<Boolean> SENDING = ThreadLocal.withInitial(() -> false);

    private ReplayWireData() {
    }

    private static ResourceLocation s2cChannel() {
        return ModPackets.PACKETS.s2cPacket;
    }

    private static int entityDataPacketIndex() {
        return ((PacketSetAccessor) ModPackets.PACKETS).powergridflashback$getS2cTypes().getInt(EntityDataS2CPacket.class);
    }

    // ---------------------------------------------------------------- recording (client)

    /**
     * Power Grid hands the payload over in memory in singleplayer, and the client consumes/releases the
     * buffer before Flashback encodes it (async), so recording used to fail silently. Swap in an
     * independent copy before the packet is handled.
     */
    public static Packet<?> copyForRecording(Packet<?> packet) {
        if (packet instanceof ClientboundCustomPayloadPacket custom && custom.payload() instanceof CustomPayloadWrapper wrapper) {
            FriendlyByteBuf data = wrapper.data();
            if (data == null || data.refCnt() <= 0)
                return packet;
            ByteBuf copy = data.copy(data.readerIndex(), data.readableBytes());
            return new ClientboundCustomPayloadPacket(CustomPayloadWrapper.create(wrapper.id(), new FriendlyByteBuf(copy)));
        }
        return packet;
    }

    /** Packet with the current client-side data of a wire, to go along with the snapshot. */
    public static Packet<?> createSnapshotPacket(Entity entity, CompoundTag data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entityDataPacketIndex());
        new EntityDataS2CPacket(entity, data).write(buf);
        return new ClientboundCustomPayloadPacket(CustomPayloadWrapper.create(s2cChannel(), buf));
    }

    // ---------------------------------------------------------------- playback (ReplayServer)

    /**
     * Called for every packet decoded from the replay stream. If it's Power Grid wire data, store it for
     * that entity id and, if the wire already exists without data, send it right away.
     *
     * @param raw raw bytes of the packet in the stream (packet type + payload id + data), used when the
     *            payload wasn't decoded as a CustomPayloadWrapper
     */
    public static void captureFromReplay(MinecraftServer server, Object packet, ByteBuf raw) {
        if (!(packet instanceof ClientboundCustomPayloadPacket custom))
            return;
        if (!s2cChannel().equals(custom.payload().type().id()))
            return;

        FriendlyByteBuf data;
        if (custom.payload() instanceof CustomPayloadWrapper wrapper) {
            data = new FriendlyByteBuf(wrapper.data().duplicate());
        } else {
            data = new FriendlyByteBuf(raw);
            data.readVarInt();           // packet type id
            data.readResourceLocation(); // payload id
        }

        try {
            if (data.readVarInt() != entityDataPacketIndex())
                return;
            int entityId = data.readInt();
            CompoundTag tag = data.readNbt();
            if (tag == null)
                return;
            store(server, entityId, tag);
        } catch (RuntimeException e) {
            PowerGridFlashbackCompat.LOGGER.debug("Could not read a wire payload from the replay", e);
        }
    }

    private static void store(MinecraftServer server, int entityId, CompoundTag tag) {
        synchronized (STORE) {
            Stored stored = STORE.computeIfAbsent(server, s -> new Int2ObjectOpenHashMap<>()).computeIfAbsent(entityId, id -> new Stored());
            if (tag.contains("Item"))
                stored.full = tag;
            else if (tag.contains("V"))
                stored.terminals = tag;
            else
                return;
        }

        // The wire was paired with the viewer before its data arrived: send it now.
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(entityId);
            if (entity instanceof BaseWireEntity wire && wire.getWireEntry() == null) {
                sendToTracking(new EntityDataS2CPacket(entity, tag.copy()), entity);
                break;
            }
        }
    }

    /**
     * When a wire without wireEntry is paired on the ReplayServer, send its recorded data.
     *
     * @return true if there was data to send
     */
    public static boolean sendStored(Entity entity) {
        MinecraftServer server = entity.level().getServer();
        if (server == null)
            return false;
        Stored stored;
        synchronized (STORE) {
            Int2ObjectMap<Stored> map = STORE.get(server);
            stored = map == null ? null : map.get(entity.getId());
        }
        if (stored == null || stored.full == null)
            return false;
        sendToTracking(new EntityDataS2CPacket(entity, stored.full.copy()), entity);
        if (stored.terminals != null)
            sendToTracking(new EntityDataS2CPacket(entity, stored.terminals.copy()), entity);
        return true;
    }

    /** True while re-sending recorded data; PacketSetMixin lets these through on the ReplayServer. */
    public static boolean isSendingFromRecording() {
        return SENDING.get();
    }

    // Same as ModdedPackets.sendToClientsTracking, without depending on catnip classes.
    private static void sendToTracking(EntityDataS2CPacket packet, Entity entity) {
        SENDING.set(true);
        try {
            for (ServerPlayer player : PlayerLookup.tracking(entity))
                ModPackets.PACKETS.sendTo(player, packet);
        } finally {
            SENDING.set(false);
        }
    }
}
