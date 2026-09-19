package dev.bernardo.powergridflashback;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(PowerGridFlashbackCompat.MOD_ID)
public final class PowerGridFlashbackCompat {
    public static final String MOD_ID = "powergrid_flashback";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static Boolean powerGridLoaded;

    public PowerGridFlashbackCompat() {
        if (isPowerGridLoaded())
            LOGGER.info("Create: Power Grid detected, Flashback compatibility enabled.");
        else
            LOGGER.info("Create: Power Grid is not installed; nothing to do.");
    }

    /** Guard for code called from mixins into other mods (e.g. Flashback) before touching Power Grid classes. */
    public static boolean isPowerGridLoaded() {
        if (powerGridLoaded == null) {
            ModList mods = ModList.get();
            if (mods == null)
                return false;
            powerGridLoaded = mods.isLoaded("powergrid");
        }
        return powerGridLoaded;
    }
}
