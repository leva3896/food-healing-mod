package com.leva.foodhealing.production;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import static com.leva.foodhealing.production.YieldLedger.*;

/** Harvest-only adapters. Neither output extraction nor filling a pot by hand reaches these receipts. */
public final class HarvestYield {
    private HarvestYield() {}
    private static final String POT = "pot", FARM = "farm", HAND = "hand";
    private static final BigInteger ZERO = BigInteger.ZERO;
    private static final int POT_START = 2, POT_END = 14, FARM_START = 25;

    /** The hopper can report success after accepting just one item of a roll.
     * Capture each already scaled stack on its first storage slot. A failed
     * auto-harvest has no receipt, even if the pot tries the same seed again. */
    public static final class PotBatch {
        private final int[] before;
        private final LinkedHashMap<Product,BigInteger> offered = new LinkedHashMap<>();

        private PotBatch(Container inv) {
            before = new int[Math.min(POT_END,inv.getContainerSize())];
            for (int i=POT_START;i<before.length;i++) before[i] = inv.getItem(i).getCount();
        }

        public void observe(int index, ItemStack result) {
            if (index == POT_START && !result.isEmpty())
                offered.merge(Product.item(POT,0,result), BigInteger.valueOf(result.getCount()), BigInteger::add);
        }
    }

    public static PotBatch beforePot(BlockEntity pot) {
        if (IndustrialYield.shared(pot.getLevel()) == 0) return null;
        return new PotBatch(((PotAccess)pot).getInventory());
    }

    public static void afterPot(BlockEntity pot, PotBatch batch) {
        if (batch == null || !(pot.getLevel() instanceof ServerLevel level)) return;
        long rank = IndustrialYield.shared(level);
        if (rank == 0) return;
        Container inv = ((PotAccess)pot).getInventory();
        var accepted = new LinkedHashMap<Product,BigInteger>();
        for (int i=POT_START;i<batch.before.length;i++) {
            ItemStack current = inv.getItem(i);
            int delta = current.getCount() - batch.before[i];
            if (delta > 0 && !current.isEmpty())
                accepted.merge(Product.item(POT,0,current), BigInteger.valueOf(delta), BigInteger::add);
        }
        if (accepted.isEmpty()) return;
        // A different inventory implementation can omit the Bookshelf entry
        // or transform the material. In that case only its exact deltas are known.
        boolean mapped = accepted.entrySet().stream()
                .allMatch(e -> e.getValue().compareTo(batch.offered.getOrDefault(e.getKey(),ZERO)) <= 0);
        var ledger = get(level);
        var site = ledger.resume(pot);
        (mapped ? batch.offered : accepted).forEach((product,amount) -> {
            BigInteger overflow = amount.subtract(accepted.getOrDefault(product,ZERO));
            ledger.credit(site,product,overflow.add(YieldBatch.extra(amount,rank)));
        });
        refillPot(pot);
    }

    /** Easy Mob Farm's native merge compares items only. If the rolled stack
     * would be merged into different NBT or reach a full/voiding buffer, keep
     * the exact original with its bonus. Earlier roll, filters and costs stand. */
    public static boolean deferFarm(BlockEntity be, ItemStack item, int slots) {
        if (item.isEmpty() || slots<=0 || !(be.getLevel() instanceof ServerLevel level)) return false;
        long rank=IndustrialYield.shared(level);
        if (rank<=0) return false;
        var inv=(Container)be;
        int remaining=item.getCount();
        int limit=Math.min(item.getMaxStackSize(),inv.getMaxStackSize());
        int end=Math.min(inv.getContainerSize(),FARM_START+Math.min(27,slots));
        for (int i=FARM_START;i<end;i++) {
            var present=inv.getItem(i);
            if (present.isEmpty()) {
                if (remaining<=limit) return false;
                break;
            }
            if (!present.is(item.getItem()) || present.getCount()>=present.getMaxStackSize()) continue;
            if (!ItemStack.isSameItemSameTags(present,item)) break;
            remaining-=Math.max(0,limit-present.getCount());
            if (remaining<=0) return false;
        }
        var ledger=get(level);
        BigInteger initial=BigInteger.valueOf(item.getCount());
        ledger.credit(ledger.resume(be),Product.item(FARM,0,item),initial.add(YieldBatch.extra(initial,rank)));
        return true;
    }

    public static void refillPot(BlockEntity be) {
        if (be.getLevel() instanceof ServerLevel level && get(level).needed(be))
            refill(be, ((PotAccess)be).getInventory(), POT, POT_START, POT_END);
    }

    public static void farm(BlockEntity be, ItemStack committed) {
        if (committed.isEmpty()) return;
        long rank = IndustrialYield.shared(be.getLevel());
        if (rank > 0) {
            var ledger=get((ServerLevel)be.getLevel());
            ledger.credit(ledger.resume(be),Product.item(FARM,0,committed),
                    YieldBatch.extra(BigInteger.valueOf(committed.getCount()),rank));
        }
    }

    public static void refillFarm(BlockEntity be, int slots) {
        if (slots > 0 && be.getLevel() instanceof ServerLevel level && get(level).needed(be))
            refill(be,(Container)be,FARM,FARM_START,FARM_START+Math.min(27,slots));
    }

    private static void refill(BlockEntity be, Container inv, String kind, int from, int to) {
        var ledger = get((ServerLevel)be.getLevel());
        ledger.flush(ledger.resume(be), 12, (k,n) -> {
            if (!k.kind().equals(kind)) return ZERO;
            ItemStack model = ItemStack.of(k.material().copy());
            if (model.isEmpty()) return ZERO;
            int limit = Math.min(inv.getMaxStackSize(),model.getMaxStackSize());
            int sent = 0;
            for (int i=from; i<Math.min(to,inv.getContainerSize()); i++) {
                ItemStack stock = inv.getItem(i);
                if (!stock.isEmpty() && !ItemStack.isSameItemSameTags(stock,model)) continue;
                int fit = limit - stock.getCount();
                if (fit <= 0) continue;
                int delta = n.subtract(BigInteger.valueOf(sent)).min(BigInteger.valueOf(fit)).intValue();
                if (delta <= 0) break;
                int before = stock.getCount();
                inv.setItem(i, model.copyWithCount(before+delta));
                ItemStack actual = inv.getItem(i);
                if (ItemStack.isSameItemSameTags(actual,model))
                    sent += Math.max(0,Math.min(delta,actual.getCount()-before));
            }
            if (sent > 0) { inv.setChanged(); be.setChanged(); }
            return BigInteger.valueOf(sent);
        });
    }

    /** One normal drop per rolled stack. Oversize harvests are collected by right-click in bounded pages. */
    public static void hand(Level world, BlockPos pos, ItemStack item) {
        long rank = IndustrialYield.shared(world);
        if (rank == 0 || item.isEmpty() || !world.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)
                || !(world instanceof ServerLevel level) || level.getBlockEntity(pos)==null) {
            Block.popResource(world,pos,item);
            return;
        }
        BigInteger total = BigInteger.valueOf(item.getCount()).multiply(BigInteger.valueOf(rank).add(BigInteger.ONE));
        int first = total.min(BigInteger.valueOf(item.getMaxStackSize())).intValueExact();
        Block.popResource(world,pos,item.copyWithCount(first));
        if (total.compareTo(BigInteger.valueOf(first))>0)
            get(level).credit(get(level).resume(level.getBlockEntity(pos)),Product.item(HAND,0,item),total.subtract(BigInteger.valueOf(first)));
    }

    public static boolean collect(Level world, BlockPos pos, Player player) {
        if (!(world instanceof ServerLevel level) || player.isSpectator() || player.getAbilities().instabuild
                || get(level).empty() || level.getBlockEntity(pos)==null) return false;
        var book = get(level);
        var site = book.resume(level.getBlockEntity(pos));
        if (book.pending(site,HAND).signum()==0) return false;
        book.flush(site, 8, (k,n) -> {
            if (!k.kind().equals(HAND)) return ZERO;
            var stack = ItemStack.of(k.material().copy());
            if (stack.isEmpty()) return ZERO;
            int amount = n.min(BigInteger.valueOf(stack.getMaxStackSize())).intValueExact();
            stack.setCount(amount);
            player.getInventory().add(stack);
            return BigInteger.valueOf(amount-stack.getCount());
        });
        return true;
    }
}
