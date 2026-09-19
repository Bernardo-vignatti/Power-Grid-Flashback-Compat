package dev.bernardo.powergridflashback;

import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/** Implemented on BaseWireEntity by BaseWireEntityMixin. */
public interface WireEntityExt {
    /** Same content as Power Grid's extra-data packet, or null if the wire has no data yet. */
    @Nullable
    CompoundTag powergridflashback$createExtraData();
}
