package com.leva.foodhealing.production.industry;

import com.leva.foodhealing.production.*;
import com.leva.foodhealing.production.YieldLedger.Product;
import com.leva.foodhealing.production.YieldLedger.Site;
import mekanism.api.*;
import mekanism.api.chemical.*;
import mekanism.api.chemical.gas.*;
import mekanism.api.chemical.infuse.*;
import mekanism.api.chemical.pigment.*;
import mekanism.api.chemical.slurry.*;
import mekanism.api.energy.*;
import mekanism.api.fluid.*;
import mekanism.api.heat.IHeatCapacitor;
import mekanism.api.inventory.*;
import mekanism.api.math.FloatingLong;
import mekanism.common.capabilities.chemical.dynamic.*;
import mekanism.common.lib.multiblock.IMultiblock;
import mekanism.common.lib.multiblock.MultiblockData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import java.math.BigInteger;
import java.util.*;
import static java.math.BigInteger.ZERO;

/**
 * Loaded only from the optional Mekanism call sites. Observe the positive delta at
 * a production instruction. Never intercept a storage capability, recipe lookup or tick rate.
 */
public final class MekYield {
    private MekYield() {}
    private static final ThreadLocal<MachineFrame> ACTIVE = ThreadLocal.withInitial(MachineFrame::new);

    // One small frame per nested machine update. No tile, handler or stack references
    // survive the update. A real recipe can still need the last slot for a bucket,
    // a second output or a second parallel lane after its first successful write.
    private static final class MachineFrame {
        BlockEntity owner;
        MachineFrame parent, child;
        boolean staging;
        IdentityHashMap<ItemStack,Integer> rolls;
        boolean converted;
        final List<Runnable> receipts = new ArrayList<>();

        void accept(Runnable receipt) {
            if (staging) receipts.add(receipt);
            else receipt.run();
        }
    }
    private static final BigInteger PRECISION = BigInteger.valueOf(10_000);
    private static final BigInteger MAX_LONG = BigInteger.valueOf(Long.MAX_VALUE);
    private static final BigInteger MAX_INT = BigInteger.valueOf(Integer.MAX_VALUE);
    private static final Set<String> UNRESOLVED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static BlockEntity enter(BlockEntity owner) {
        var frame = ACTIVE.get();
        var previous = frame.owner;
        if (previous != null) {
            if (frame.child == null) frame.child = new MachineFrame();
            frame.child.parent = frame;
            ACTIVE.set(frame = frame.child);
        }
        frame.owner = owner;
        return previous;
    }

    public static void leave(BlockEntity previous) {
        var frame = ACTIVE.get();
        frame.owner = null;
        frame.receipts.clear();
        frame.staging = false;
        frame.rolls = null;
        frame.converted = false;
        if (previous != null) ACTIVE.set(frame.parent);
    }

    public static void stage() {
        ACTIVE.get().staging = true;
    }

    public static void settle() {
        var frame = ACTIVE.get();
        frame.staging = false;
        for (var receipt : frame.receipts) receipt.run();
    }

    private static final String SUPPLY = "supply/";
    private static String base(String kind) {
        return kind.startsWith(SUPPLY) ? kind.substring(SUPPLY.length()) : kind;
    }

    private record Storage(BlockEntity machine, Object ports, ServerLevel level, Site site) {
        static Storage of(BlockEntity be) {
            if (be == null || !(be.getLevel() instanceof ServerLevel level) || be.isRemoved()
                    || !level.getServer().isSameThread()) return null;
            if (be instanceof IMultiblock<?> controller) {
                var data = controller.getMultiblock();
                if (data != null && data.isFormed() && data.getMinPos() != null) {
                    // Only the controller tick produces. Port blocks do not create independent stocks.
                    return new Storage(be, data, level, structureSite(level,data));
                }
            }
            return new Storage(be, be, level, Site.at(be));
        }
        List<?> list(String kind) {
            return switch (base(kind)) {
                case "item" -> ((IMekanismInventory)ports).getInventorySlots(null);
                case "fluid" -> ((IMekanismFluidHandler)ports).getFluidTanks(null);
                case "gas" -> ((IGasTracker)ports).getGasTanks(null);
                case "infuse" -> ((IInfusionTracker)ports).getInfusionTanks(null);
                case "pigment" -> ((IPigmentTracker)ports).getPigmentTanks(null);
                case "slurry" -> ((ISlurryTracker)ports).getSlurryTanks(null);
                case "energy" -> ((IMekanismStrictEnergyHandler)ports).getEnergyContainers(null);
                default -> List.of();
            };
        }
        int index(Object target, String kind) {
            var all = list(kind);
            for (int i=0; i<all.size(); i++) if (all.get(i)==target) return i;
            return -1;
        }
        Storage local() {
            return new Storage(machine, machine, level, Site.at(machine));
        }

        private YieldLedger.LegacyBinding legacyRoutes() {
            // This cache is scoped to a single loaded account, never a world or tile lifetime.
            var resolver = new LegacyPorts(ports);
            return (k, originals) -> {
                String decision = resolver.identify(base(k.kind()), k, originals);
                if (!decision.startsWith("member/1/")) {
                    warn(k.kind(), "old port (" + decision + "); see Machine, Kind, Port, Route in the receipt");
                }
                return decision;
            };
        }

        BigInteger pay(Product k, BigInteger n) {
            if (k.port() < 0) return ZERO; // Known legacy condensate is recovered separately by the turbine.
            if (k.route().startsWith("member/")) {
                if (k.port() != Product.NAMED) return ZERO;
                var destination = OutputMember.resolve(ports, k.route());
                if (destination == null || !base(k.kind()).equals(channel(destination))) {
                    warn(k.kind(), "named member missing");
                    return ZERO;
                }
                return insert(destination, k.kind(), k.material(), n);
            }
            if (k.route().startsWith("legacy/")) return ZERO;
            if (!k.route().isEmpty()) {
                if (Product.UNRESOLVED.equals(k.route())) return ZERO;
                // A port that was not addressed by a named member must retain
                // its recorded layout. A smaller list can shift a different
                // factory lane into a previously valid position.
                var candidates = list(k.kind());
                if (!k.route().equals(layout(candidates, k.port()))) {
                    warn(k.kind(), "output layout changed");
                    return ZERO;
                }
                return insert(candidates.get(k.port()), k.kind(), k.material(), n);
            }
            if ("ore".equals(k.kind())) {
                BigInteger remaining=n;
                var main = list("item");
                for (int i=0; i<Math.min(k.port(),main.size()) && remaining.signum()>0; i++)
                    remaining=remaining.subtract(insert(main.get(i),"item",k.material(),remaining));
                return n.subtract(remaining);
            }
            if ("ae".equals(k.kind())) return NetworkYield.pay(machine,k.material(),n);
            // Numeric-only balances must be proved before payout. In particular
            // a different receiver can occupy a valid position in today's view.
            return ZERO;
        }

        private static String layout(List<?> ports, int index) {
            // An ordinal and a list width alone cannot distinguish a swap
            // between two equal-looking ports. Require a unique class in
            // both views. Repeated lanes need a proven owner address.
            if (index < 0 || index >= ports.size() || ports.get(index) == null) return null;
            Class<?> type = ports.get(index).getClass();
            for (int i = 0; i < ports.size(); i++) {
                if (i == index) continue;
                Object other = ports.get(i);
                if (other == null || other.getClass() == type) return null;
            }
            return "index/1/" + ports.size() + "/" + type.getName();
        }

        private void warn(String kind, String detail) {
            String key = ports.getClass().getName()+" "+kind+" "+detail;
            if (UNRESOLVED.add(key)) com.mojang.logging.LogUtils.getLogger().warn(
                    "[FoodHealing] Output held: {}. Preserving balance, no alternate recipient.", key);
        }

        void deposit(Object target, String kind, CompoundTag material, BigInteger n) {
            deposit(target, target, kind, material, n);
        }

        // The native call has just returned. Resolve its owner now, before
        // another factory lane or an ejection can change the observed storage.
        void deposit(Object target, Object backing, String kind, CompoundTag material, BigInteger n) {
            if (n.signum() <= 0) return;
            int index = index(backing, kind);
            if (index < 0 && ports != machine) {
                var local = local();
                if (local.index(backing,kind) >= 0) {
                    local.deposit(target, backing, kind, material, n);
                    return;
                }
            }
            ACTIVE.get().accept(() -> deliver(target, backing, index, kind, material, n));
        }

        private void deliver(Object target, Object backing, int index, String kind, CompoundTag material, BigInteger n) {
            // Via the original receiver, preserving its automation mode and restrictions.
            BigInteger rest = n.subtract(insert(target, kind, material, n));
            if (rest.signum() <= 0) return;
            var book = YieldLedger.get(level);
            var all = list(kind);
            boolean listed = index >= 0 && index < all.size() && all.get(index) == backing;
            // Even an indexed factory output can change ordinal when an
            // adjacent lane is hidden or restored. A typed owner member is
            // authoritative. Never look for a slot just because it has room.
            String key = OutputMember.identify(ports, backing);
            Site account = site;
            if (key == null && ports != machine) {
                key = OutputMember.identify(machine, backing);
                if (key != null) account = Site.at(machine);
            }
            if (key == null && listed) {
                var route = layout(all, index);
                if (route != null) {
                    book.credit(site, new Product(kind, index, material, route), rest);
                    return;
                }
            }
            if (key == null) {
                warn(kind, target.getClass().getName());
                key = Product.UNRESOLVED;
            }
            book.credit(account, new Product(kind, Product.NAMED, material, key), rest);
        }
    }

    static String channel(Object o) {
        if (o instanceof IInventorySlot) return "item";
        if (o instanceof IExtendedFluidTank) return "fluid";
        if (o instanceof IGasTank) return "gas";
        if (o instanceof IInfusionTank) return "infuse";
        if (o instanceof IPigmentTank) return "pigment";
        if (o instanceof ISlurryTank) return "slurry";
        if (o instanceof IEnergyContainer) return "energy";
        return "";
    }

    /** A wrapper need not expose its delegate. Observe just the one native
     * write, never a time window. Only use the unique matching change in a
     * stable, owner-local list. Contents alone, class and capacity are not proof. */
    private record Witness(Object[] destinations, BigInteger[] prior) {
        static Witness capture(Storage owner, Object target) {
            String kind = channel(target);
            if (kind.isEmpty() || owner.index(target,kind) >= 0) return null;
            var first = owner.list(kind);
            var second = owner.ports == owner.machine ? List.of() : owner.local().list(kind);
            for (var receiver : second) if (receiver == target) return null;
            var distinct = new IdentityHashMap<Object,Boolean>();
            for (var receiver : first) if (receiver != null) distinct.put(receiver,true);
            for (var receiver : second) if (receiver != null) distinct.put(receiver,true);
            // A transient capability view may hide the actual delegate.
            // Observe only owner-held endpoints of the same storage kind.
            var members = new ArrayList<Object>();
            OutputMember.collect(owner.ports, members);
            if (owner.ports != owner.machine) OutputMember.collect(owner.machine, members);
            for (var receiver : members) {
                if (receiver == target) return null; // A direct named port.
                if (kind.equals(channel(receiver))) distinct.put(receiver, true);
            }
            var receivers = distinct.keySet().toArray();
            var prior = new BigInteger[receivers.length];
            for (int i=0; i<receivers.length; i++) prior[i] = amount(receivers[i]);
            return new Witness(receivers, prior);
        }

        Object backing(Object target, BigInteger before) {
            Object found = null;
            var after = amount(target);
            for (int i=0; i<destinations.length; i++) {
                Object current = destinations[i];
                var value = amount(current);
                if (prior[i].equals(value)) continue;
                if (found != null || !prior[i].equals(before) || !value.equals(after)
                        || !sameProduct(current,target)) return target;
                found = current;
            }
            return found == null ? target : found;
        }

        private static boolean sameProduct(Object a, Object b) {
            if (a instanceof IInventorySlot x && b instanceof IInventorySlot y)
                return ItemStack.isSameItemSameTags(x.getStack(),y.getStack());
            if (a instanceof IExtendedFluidTank x && b instanceof IExtendedFluidTank y)
                return x.getFluid().isFluidEqual(y.getFluid());
            if (a instanceof IChemicalTank<?,?> x && b instanceof IChemicalTank<?,?> y)
                return x.getStack().write(new CompoundTag()).equals(y.getStack().write(new CompoundTag()));
            return a instanceof IEnergyContainer && b instanceof IEnergyContainer;
        }
    }

    // Inserting the filtered item itself is a transfer, not production.
    public static void conversion(ItemStack result, ItemStack source) {
        var frame = ACTIVE.get();
        frame.converted = frame.staging && !result.isEmpty() && !source.isEmpty() && !result.is(source.getItem());
    }

    public static Object convert(Object destination) {
        return ACTIVE.get().converted ? before(destination) : null;
    }

    /** Never multiply a broken inventory, loose items, overflow retries or a
     * placement ticket. A failed mining attempt creates no receipt. */
    public static void oreDrops(List<ItemStack> result, net.minecraft.world.level.block.state.BlockState state) {
        var frame=ACTIVE.get();
        frame.rolls=null;
        if (!frame.staging || state.hasBlockEntity() || result.isEmpty()
                || IndustrialYield.shared(frame.owner.getLevel())==0) return;
        frame.rolls=new IdentityHashMap<>();
        for (var stack:result) {
            var tag=stack.getTag();
            if (!stack.isEmpty() && (tag==null || !tag.contains("BlockEntityTag")
                    && !tag.contains("foodhealing:industrial_receipt")))
                frame.rolls.merge(stack,1,Integer::sum);
        }
    }

    public static void harvest(List<?> outputs, ItemStack ore) {
        var frame=ACTIVE.get();
        if (!frame.staging || frame.rolls==null || !frame.rolls.containsKey(ore) || ore.isEmpty()) return;
        frame.rolls.computeIfPresent(ore,(item,n)->n>1 ? n-1 : null);
        var ctx=Storage.of(frame.owner);
        if (ctx==null || outputs.isEmpty()) return;
        var nativeSlots=ctx.list("item");
        if (nativeSlots.size()<outputs.size()) return;
        for(int i=0; i<outputs.size(); i++) if(nativeSlots.get(i)!=outputs.get(i)) return;
        // The full original roll is committed, including native buffer overflow
        // or a spill. Keep the extra in the ledger until an output can accept it.
        var bonus=YieldBatch.extra(BigInteger.valueOf(ore.getCount()),IndustrialYield.shared(ctx.level));
        if (bonus.signum()==0) return;
        var key=Product.item("ore",outputs.size(),ore);
        frame.accept(() -> {
            var balance=bonus.subtract(ctx.pay(key,bonus));
            if (balance.signum()>0) YieldLedger.get(ctx.level).credit(ctx.site,key,balance);
        });
    }

    /** Native inventory IDs can change at every reformation. A weak identity
     * is only a fast guard for the one-time carrier lookup. It owns no goods. */
    private static final class Formation {
        final Site site;
        final UUID inventory;
        boolean checked;
        Formation(ServerLevel level, MultiblockData data) {
            var pos=data.getMinPos();
            // Some structures (notably SPS) have open corners. Choose one
            // real frame block deterministically, not a hole in the bounding box.
            if (!data.locations.isEmpty() && !data.locations.contains(pos)) pos=Collections.min(data.locations);
            site=Site.at(level,pos,"multiblock/"+data.getClass().getName());
            inventory=data.inventoryID;
        }
    }
    private static final ThreadLocal<Map<MultiblockData, Formation>> FORMED =
            ThreadLocal.withInitial(WeakHashMap::new);

    private static Formation formation(ServerLevel level, MultiblockData data) {
        var map=FORMED.get();
        var f=map.get(data);
        if (f==null || !Objects.equals(data.inventoryID,f.inventory)) {
            f=new Formation(level,data);
            map.put(data,f);
        }
        return f;
    }
    public static Site structureSite(ServerLevel level, MultiblockData data) {
        return formation(level,data).site;
    }

    public static void refill(BlockEntity owner) {
        if (!(owner.getLevel() instanceof ServerLevel level)) return;
        var ledger = YieldLedger.get(level);
        if (ledger.empty()) return;
        if (owner instanceof IMultiblock<?> multi && !multi.isMaster()) return;
        boolean local=ledger.needed(owner);
        if (!local && (!(owner instanceof IMultiblock<?>) || !ledger.hasAssemblies())) return;
        if (local) ledger.resume(owner);
        var storage = Storage.of(owner);
        if (storage != null) {
            if (storage.ports instanceof MultiblockData multi && multi.inventoryID!=null && ledger.hasAssemblies()) {
                var formed=formation(level,multi);
                if (!formed.checked) {
                    ledger.resumeAssembly(level,storage.site,multi.locations);
                    formed.checked=true;
                }
            }
            if (storage.ports instanceof TurbineStock.Outlet v && v.foodhealing$stock() != null && ledger.has(storage.site))
                v.foodhealing$stock().display(level,storage.site,v.foodhealing$vent());
            ledger.bindLegacy(storage.site, storage::legacyRoutes);
            ledger.flush(storage.site, 64, storage::pay);
            if (storage.ports != owner && local) {
                var single = new Storage(owner,owner,level,Site.at(owner));
                ledger.bindLegacy(single.site, single::legacyRoutes);
                ledger.flush(single.site, 32, single::pay);
            }
        }
    }

    private static BigInteger units(FloatingLong f) {
        return new BigInteger(Long.toUnsignedString(f.getValue())).multiply(PRECISION).add(BigInteger.valueOf(f.getDecimal()));
    }

    private static BigInteger amount(Object target) {
        if (target instanceof IInventorySlot slot) return BigInteger.valueOf(slot.getCount());
        if (target instanceof IExtendedFluidTank tank) return BigInteger.valueOf(tank.getFluidAmount());
        if (target instanceof IChemicalTank<?,?> tank) return BigInteger.valueOf(tank.getStored());
        if (target instanceof IEnergyContainer energy) return units(energy.getEnergy());
        return ZERO;
    }

    private record Snapshot(Storage storage, Object target, BigInteger before, boolean supply, Witness witness) {
        Snapshot(Storage storage, Object target, BigInteger before) {
            this(storage, target, before, false, Witness.capture(storage,target));
        }
        private void submit(String kind, CompoundTag material, BigInteger bonus) {
            Object backing = witness == null ? target : witness.backing(target,before);
            storage.deposit(target, backing, route(kind), material, bonus);
        }
        private String route(String kind) { return supply ? SUPPLY + kind : kind; }
        void commit() {
            BigInteger delta = amount(target).subtract(before);
            if (delta.signum() <= 0 || target instanceof IEnergyContainer
                    && !com.leva.foodhealing.SkillTuning.GENERATOR_PRODUCTS) return;
            var bonus = YieldBatch.extra(delta,IndustrialYield.shared(storage.level));
            if (bonus.signum()<=0) return;
            if (target instanceof IInventorySlot slot) {
                var stack = slot.getStack();
                if (!stack.isEmpty()) submit("item", stack.copyWithCount(1).save(new CompoundTag()), bonus);
            } else if (target instanceof IExtendedFluidTank tank) {
                var stack = tank.getFluid();
                if (!stack.isEmpty()) submit("fluid",new FluidStack(stack,1).writeToNBT(new CompoundTag()),bonus);
            } else if (target instanceof IChemicalTank<?,?> tank) {
                var stack = tank.getStack();
                String kind = stack instanceof GasStack ? "gas" : stack instanceof InfusionStack ? "infuse"
                        : stack instanceof PigmentStack ? "pigment" : stack instanceof SlurryStack ? "slurry" : null;
                if (kind != null && !stack.isEmpty()) {
                    CompoundTag proto = stack.write(new CompoundTag());
                    proto.putLong("amount",1L);
                    submit(kind,proto,bonus);
                }
            } else if (target instanceof IEnergyContainer energy) {
                submit("energy",new CompoundTag(),bonus);
            }
        }
    }

    /** Located immediately around the selected invocation, never a thread-wide "last result". */
    public static Object supply(Object destination) {
        var be=ACTIVE.get().owner;
        if (be==null || IndustrialYield.shared(be.getLevel())<=0) return null;
        var storage=Storage.of(be);
        return storage==null ? null : new Snapshot(storage,destination,amount(destination),true,Witness.capture(storage,destination));
    }

    public static Object before(Object destination) {
        var be = destination instanceof BlockEntity tile ? tile : ACTIVE.get().owner;
        if (be == null || IndustrialYield.shared(be.getLevel())==0) return null;
        var storage = Storage.of(be);
        if (storage == null) return null;
        if (destination instanceof BlockEntity || destination instanceof List<?> || destination instanceof Object[]) {
            var candidates = destination instanceof List<?> slots ? slots :
                    destination instanceof Object[] slots ? Arrays.asList(slots) : storage.list("item");
            var frame = new ArrayList<Snapshot>(candidates.size());
            // A bulk receiver may be a view. Do not assume the caller supplied
            // the owner's entire inventory. Index once for a large factory.
            IdentityHashMap<Object,Boolean> direct = null;
            if (!(destination instanceof BlockEntity) && candidates.size() > 4) {
                direct = new IdentityHashMap<>();
                for (var lane : storage.list("item")) direct.put(lane, true);
            }
            for (var slot : candidates) if (slot instanceof IInventorySlot) {
                boolean nativeList = destination instanceof BlockEntity || direct != null && direct.containsKey(slot);
                frame.add(new Snapshot(storage, slot, amount(slot), false, nativeList ? null : Witness.capture(storage,slot)));
            }
            return frame;
        }
        return new Snapshot(storage,destination,amount(destination));
    }

    public static void after(Object frame) {
        if (frame instanceof Snapshot s) s.commit();
        if (frame instanceof List<?> snapshots) for (Object item:snapshots) ((Snapshot)item).commit();
    }

    /** Both turbine types replace the prior batch. The compact machine has a
     * regular persisted fluid tank, while the multiblock has only a volatile vent. */
    public static void condense(Object destination) {
        var frame = ACTIVE.get();
        if (!frame.staging || !(destination instanceof IExtendedFluidTank tank)) return;
        var ctx = Storage.of(frame.owner);
        if (ctx == null) return;
        long rank = IndustrialYield.shared(ctx.level);
        if (ctx.ports instanceof TurbineStock.Outlet v) {
            if (v.foodhealing$stock() != null && v.foodhealing$vent() == tank) {
                var batch = v.foodhealing$stock().begin(ctx.level, ctx.site, tank, rank);
                if (batch != null) frame.accept(batch);
            }
            return;
        }
        if (ctx.ports != ctx.machine || ctx.index(tank, "fluid") < 0) return;
        String marker = "foodhealing:preserve_condensate";
        if (rank == 0 && !ctx.machine.getPersistentData().getBoolean(marker)
                && YieldLedger.get(ctx.level).pending(ctx.site, "fluid").signum() == 0) return;
        var prior = tank.getFluid().copy();
        if (rank == 0 && prior.isEmpty()) {
            ctx.machine.getPersistentData().remove(marker);
            return;
        }
        frame.accept(() -> {
            var current = tank.getFluid().copy();
            tank.setStack(prior);
            if (!current.isEmpty()) {
                BigInteger produced = BigInteger.valueOf(current.getAmount())
                        .multiply(BigInteger.valueOf(rank).add(BigInteger.ONE));
                ctx.deposit(tank, "fluid", new FluidStack(current, 1).writeToNBT(new CompoundTag()), produced);
            }
            ctx.machine.getPersistentData().putBoolean(marker, true);
            ctx.machine.setChanged();
        });
    }

    public static void heat(Object capacitor, double added) {
        var be = ACTIVE.get().owner;
        if (!com.leva.foodhealing.SkillTuning.GENERATOR_PRODUCTS || be == null || !(capacitor instanceof IHeatCapacitor sink) || !(added > 0)) return;
        double extra=IndustrialYield.shared(be.getLevel())*added;
        if (extra>0 && Double.isFinite(extra) && Double.isFinite(sink.getHeat()+extra+added))
            sink.handleHeat(extra);
    }

    public static void network(long accepted, Object storage, Object key, Object action, Object source) {
        if (accepted<=0 || !(action instanceof Enum<?> a) || !"MODULATE".equals(a.name())) return;
        var ctx = Storage.of(ACTIVE.get().owner);
        if (ctx == null) return;
        var bonus = YieldBatch.extra(BigInteger.valueOf(accepted), IndustrialYield.shared(ctx.level));
        if (bonus.signum()>0)
            ACTIVE.get().accept(() -> NetworkYield.deposit(ctx.level,ctx.site,storage,key,action,source,bonus));
    }

    @SuppressWarnings({"unchecked","rawtypes"})
    private static BigInteger insert(Object target, String route, CompoundTag material, BigInteger n) {
        String kind = base(route);
        var access = route.startsWith(SUPPLY) ? AutomationType.EXTERNAL : AutomationType.INTERNAL;
        if (target instanceof IInventorySlot slot && "item".equals(kind)) {
            if (!slot.isEmpty() && slot.getCount() >= Math.min(slot.getStack().getMaxStackSize(),slot.getLimit(slot.getStack()))) return ZERO;
            var item = ItemStack.of(material.copy());
            if (item.isEmpty()) return ZERO;
            int capacity = Math.min(item.getMaxStackSize(),slot.getLimit(item)) - slot.getCount();
            if (capacity <= 0) return ZERO;
            int count = n.min(BigInteger.valueOf(capacity)).intValueExact();
            item.setCount(count);
            var remainder = slot.insertItem(item,Action.EXECUTE,access);
            return BigInteger.valueOf(Math.max(0,count-remainder.getCount()));
        }
        if (target instanceof IExtendedFluidTank tank && "fluid".equals(kind)) {
            var fluid = FluidStack.loadFluidStackFromNBT(material.copy());
            if (fluid.isEmpty() || tank.getNeeded()<=0) return ZERO;
            int count = n.min(MAX_INT).min(BigInteger.valueOf(tank.getNeeded())).intValueExact();
            fluid.setAmount(count);
            var left = tank.insert(fluid,Action.EXECUTE,access);
            return BigInteger.valueOf(Math.max(0,count-left.getAmount()));
        }
        if (target instanceof IChemicalTank tank) {
            ChemicalStack chemical = switch(kind) {
                case "gas" -> GasStack.readFromNBT(material.copy());
                case "infuse" -> InfusionStack.readFromNBT(material.copy());
                case "pigment" -> PigmentStack.readFromNBT(material.copy());
                case "slurry" -> SlurryStack.readFromNBT(material.copy());
                default -> null;
            };
            if (chemical == null || chemical.isEmpty() || tank.getNeeded()<=0) return ZERO;
            long count = n.min(MAX_LONG).min(BigInteger.valueOf(tank.getNeeded())).longValueExact();
            var left = tank.insert(tank.createStack(chemical,count),Action.EXECUTE,access);
            return BigInteger.valueOf(Math.max(0,count-left.getAmount()));
        }
        if (target instanceof IEnergyContainer energy && "energy".equals(kind)) {
            BigInteger count=n.min(units(energy.getNeeded()));
            if (count.signum()<=0) return ZERO;
            BigInteger[] parts=count.divideAndRemainder(PRECISION);
            FloatingLong value=FloatingLong.create(parts[0].longValue(),parts[1].shortValueExact());
            return count.subtract(units(energy.insert(value,Action.EXECUTE,access))).max(ZERO);
        }
        return ZERO;
    }
}
