package com.leva.foodhealing.compat;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.IntSupplier;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Exact optional runtime adapter. Config files are not gameplay authority. */
public final class ApotheosisPowerCompat {
    private static volatile Method maxLevel;
    private ApotheosisPowerCompat() { }

    /** Called on the initialized server thread at launch/load, never on target impact. */
    public static int allowedMax() {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread() || server.overworld() == null) return 5;
        String version = ModList.get().getModContainerById("apotheosis")
                .map(mod -> mod.getModInfo().getVersion().toString()).orElse("");
        return evaluate(version, ApotheosisPowerCompat::query);
    }

    // Kept separate so every provider boundary and exception path can be verified without an optional mod.
    static int evaluate(String version, IntSupplier provider) {
        if (!"7.4.8".equals(version)) return 5;
        try {
            int value = provider.getAsInt();
            return value >= 1 && value <= 127 ? Math.max(5, value) : 5;
        } catch (RuntimeException | LinkageError failure) {
            return 5;
        }
    }

    private static int query() {
        try {
            Method method = maxLevel;
            if (method == null) {
                method = Class.forName("dev.shadowsoffire.apotheosis.ench.asm.EnchHooks")
                        .getMethod("getMaxLevel", Enchantment.class);
                if (method.getReturnType() != int.class || !Modifier.isStatic(method.getModifiers())) return 5;
                maxLevel = method;
            }
            // EnchModule.reload rebuilds its info map. Cache only the method, never its numeric result.
            return (int) method.invoke(null, Enchantments.POWER_ARROWS);
        } catch (ReflectiveOperationException failure) {
            return 5;
        }
    }
}
