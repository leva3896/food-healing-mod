package com.leva.foodhealing.production.industry;

import com.leva.foodhealing.production.YieldLedger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.math.BigInteger;
import static java.math.BigInteger.ZERO;

/** Resolved only when an Applied machine inserts a real product. Reacquire the
 * live grid and machine action source on each retry, never retain a stale grid. */
final class NetworkYield {
    private static final BigInteger LIMIT = BigInteger.valueOf(Long.MAX_VALUE);
    private NetworkYield() {}
    private record Api(Method write, Method read, Method insert, Method actor, Object perform) {
        static Api find() {
            try {
                var key = Class.forName("appeng.api.stacks.AEKey");
                var source = Class.forName("appeng.api.networking.security.IActionSource");
                var action = Class.forName("appeng.api.config.Actionable");
                var storage = Class.forName("appeng.api.storage.MEStorage");
                var host = Class.forName("appeng.api.networking.security.IActionHost");
                return new Api(key.getMethod("toTagGeneric"),key.getMethod("fromTagGeneric",CompoundTag.class),
                        storage.getMethod("insert",key,long.class,action,source),
                        source.getMethod("ofMachine",host),action.getField("MODULATE").get(null));
            } catch (ReflectiveOperationException | LinkageError ex) {
                com.mojang.logging.LogUtils.getLogger().warn("[FoodHealing] AE2 product path unavailable: {}",ex.toString());
                return null;
            }
        }
    }
    private static final Api API = Api.find();

    private static BigInteger put(Object storage,Object key,Object action,Object source,BigInteger count)
            throws ReflectiveOperationException {
        long offer = count.min(LIMIT).longValueExact();
        try {
            long sent = (Long)API.insert.invoke(storage,key,offer,action,source);
            return BigInteger.valueOf(Math.max(0,Math.min(sent,offer)));
        } catch (InvocationTargetException failure) {
            throw new IllegalStateException("Indeterminate AE2 product receipt",failure.getCause());
        }
    }
    static void deposit(ServerLevel level, YieldLedger.Site site, Object storage, Object key,
                        Object action, Object source, BigInteger amount) {
        if (API==null || storage==null || key==null || source==null || action!=API.perform) return;
        try {
            var type = (CompoundTag)API.write.invoke(key);
            var remainder = amount.subtract(put(storage,key,action,source,amount));
            if (remainder.signum()>0)
                YieldLedger.get(level).credit(site,new YieldLedger.Product("ae",0,type),remainder);
        } catch (ReflectiveOperationException ex) {
            com.mojang.logging.LogUtils.getLogger().warn("[FoodHealing] Cannot serialize AE product: {}",ex.toString());
        }
    }
    static BigInteger pay(BlockEntity tile, CompoundTag tag, BigInteger available) {
        if (API==null) return ZERO;
        try {
            var grid = tile.getClass().getMethod("getMeStorage").invoke(tile);
            if (grid==null) return ZERO;
            var key = API.read.invoke(null,tag.copy());
            if (key==null) return ZERO;
            return put(grid,key,API.perform,API.actor.invoke(null,tile),available);
        } catch (ReflectiveOperationException | IllegalArgumentException ex) {
            return ZERO;
        }
    }
}
