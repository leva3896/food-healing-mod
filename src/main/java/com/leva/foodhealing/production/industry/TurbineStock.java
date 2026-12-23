package com.leva.foodhealing.production.industry;

import java.lang.ref.WeakReference;
import java.math.BigInteger;
import com.leva.foodhealing.production.YieldLedger;
import com.leva.foodhealing.production.YieldLedger.Product;
import com.leva.foodhealing.production.YieldLedger.Site;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.common.lib.multiblock.MultiblockData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.fluids.FluidStack;

/**
 * The generator's vent tank is shared by all vents and is absent from the
 * MultiblockData fluid cache. Its setStack replaces the last batch. Show a
 * capacity-bounded part of one receipt, and acknowledge it only on extraction.
 * The visible portion is included in the book, never added to it on reload.
 */
public final class TurbineStock {
    public interface Outlet {
        TurbineStock foodhealing$stock();
        IExtendedFluidTank foodhealing$vent();
    }

    private static final String VENT = "condensate";
    private WeakReference<ServerLevel> world = new WeakReference<>(null);
    private Site site;
    private Product product;
    private int visible;
    private boolean writing;

    public void changed(MultiblockData data, IExtendedFluidTank tank) {
        if (writing || visible == 0 || !data.isFormed() || tank == null) return;
        var level = world.get();
        if (level == null || !level.getServer().isSameThread()) return;
        int removed = visible - tank.getFluidAmount();
        if (removed > 0) {
            YieldLedger.get(level).withdraw(site, product, BigInteger.valueOf(removed));
            visible -= removed;
            if (visible == 0) product = null;
        }
    }

    private void credit(YieldLedger book, FluidStack output, long level) {
        if (output.isEmpty()) return;
        var proto = new FluidStack(output, 1).writeToNBT(new CompoundTag());
        book.credit(site, new Product(VENT, 0, proto), BigInteger.valueOf(output.getAmount())
                .multiply(BigInteger.valueOf(level).add(BigInteger.ONE)));
    }

    private void attach(ServerLevel level, Site id) {
        if (!id.equals(site) || world.get() != level) {
            world = new WeakReference<>(level);
            site = id;
            product = null;
            visible = 0;
        }
    }

    Runnable begin(ServerLevel level, Site id, IExtendedFluidTank tank, long rank) {
        var book = YieldLedger.get(level);
        if (rank == 0 && !book.has(id)) return null;
        attach(level, id);
        if (rank == 0 && visible == 0 && book.stock(site, VENT, null) == null) return null;
        // Retain a previous, unboosted batch exactly once on initial activation.
        if (visible == 0 && !tank.isEmpty() && book.stock(site, VENT, null) == null)
            credit(book, tank.getFluid(), 0);
        writing = true;
        return () -> {
            try {
                // Includes Mekanism Extras fluid substitution and optional native modifiers.
                credit(book, tank.getFluid(), rank);
                display(level, id, tank);
            } finally {
                writing = false;
            }
        };
    }

    void display(ServerLevel level, Site id, IExtendedFluidTank tank) {
        attach(level, id);
        var book = YieldLedger.get(level);
        var stock = book.stock(site, VENT, product);
        // In the earlier turbine prototype the only non-indexed fluid was the
        // shared vent. Never infer the destination of another machine or fluid.
        // Do this on formation/refill, outside setStack's accounting window.
        if (!writing && tank.getCapacity() > 0 && book.pending(site, "fluid").signum() > 0) {
            var water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1);
            if (tank.isFluidValid(water) && (tank.isEmpty() || tank.getFluid().isFluidEqual(water))) {
                var restored = book.restoreCondensate(site, water.writeToNBT(new CompoundTag()));
                if (restored.signum() > 0) {
                    // A previous unmetered native batch has its own stock. A
                    // projection of a current receipt is already included.
                    if (stock == null && visible == 0 && !tank.isEmpty()) credit(book, tank.getFluid(), 0);
                    stock = book.stock(site, VENT, product);
                    com.mojang.logging.LogUtils.getLogger().info(
                            "[FoodHealing] Output restored to the same turbine vent: {} mB", restored);
                }
            }
        }
        if (stock == null) return;
        var proto = FluidStack.loadFluidStackFromNBT(stock.product().material());
        if (proto.isEmpty() || !tank.isFluidValid(proto) || tank.getCapacity() <= 0) return;
        int count = stock.quantity().min(BigInteger.valueOf(tank.getCapacity())).intValueExact();
        product = stock.product();
        visible = count;
        if (tank.getFluidAmount() == count && tank.getFluid().isFluidEqual(proto)) return;
        writing = true;
        try {
            tank.setStack(new FluidStack(proto, count));
        } finally {
            writing = false;
        }
    }
}
