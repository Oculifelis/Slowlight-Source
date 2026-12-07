package dev.slowlight.autotest;

import java.lang.reflect.Field;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * 1.20.1 has no /tick sprint (that came in 1.20.3). This stands in for it: while running, every server tick ends by
 * pulling MinecraftServer.nextTickTime (SRG f_129726_) back to now, so the server loop never sleeps between ticks and
 * the world runs as fast as the machine allows, until the requested number of ticks has passed.
 */
final class Sprint {
    private static final Field NEXT_TICK_TIME = ObfuscationReflectionHelper.findField(MinecraftServer.class, "f_129726_");
    private static long until = -1;

    private Sprint() {
    }

    static boolean request(MinecraftServer server, long ticks) {
        if (until >= 0) {
            return false;
        }
        until = server.overworld().getGameTime() + ticks;
        return true;
    }

    static boolean running() {
        return until >= 0;
    }

    /** Called at the end of every server tick. */
    static void tick(MinecraftServer server) {
        if (until < 0) {
            return;
        }
        if (server.overworld().getGameTime() >= until) {
            until = -1;
            return;
        }
        try {
            NEXT_TICK_TIME.setLong(server, Util.getMillis());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
