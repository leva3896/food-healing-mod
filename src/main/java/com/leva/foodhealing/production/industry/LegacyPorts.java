package com.leva.foodhealing.production.industry;

import com.leva.foodhealing.production.YieldLedger.Product;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.math.BigInteger;
import java.util.*;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.resolver.manager.*;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * Read the original registration order for pre-Route accounts. A live
 * unsided capability view may be shortened or permuted, even at equal width.
 * Only read known Mekanism fields. No name from the save is reflected.
 */
final class LegacyPorts {
    private final Object owner;
    private final Map<String, Registration> registrations = new HashMap<>();

    LegacyPorts(Object owner) {
        this.owner = owner;
    }

    private enum Bank {
        ITEM("itemHandlerManager", ItemHandlerManager.class, "inventorySlots"),
        FLUID("fluidHandlerManager", FluidHandlerManager.class, "fluidTanks"),
        GAS("gasHandlerManager", ChemicalHandlerManager.GasHandlerManager.class, "gasTanks"),
        INFUSION("infusionHandlerManager", ChemicalHandlerManager.InfusionHandlerManager.class, "infusionTanks"),
        PIGMENT("pigmentHandlerManager", ChemicalHandlerManager.PigmentHandlerManager.class, "pigmentTanks"),
        SLURRY("slurryHandlerManager", ChemicalHandlerManager.SlurryHandlerManager.class, "slurryTanks"),
        ENERGY("energyHandlerManager", EnergyHandlerManager.class, "energyContainers");

        final VarHandle single, assembly;

        Bank(String name, Class<?> type, String list) {
            single = field(TileEntityMekanism.class, name, type);
            assembly = field(MultiblockData.class, list, List.class);
        }

        private static VarHandle field(Class<?> owner, String name, Class<?> type) {
            // A typed lookup avoids linking unrelated client-only sound fields on a server.
            try {
                return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findVarHandle(owner, name, type);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
                return null;
            }
        }

        List<?> registered(Object owner) {
            if (owner instanceof MultiblockData data && assembly != null && data.isFormed()
                    && assembly.get(data) instanceof List<?> list) return list;
            if (owner instanceof TileEntityMekanism tile && single != null
                    && single.get(tile) instanceof ICapabilityHandlerManager<?> manager) {
                return manager.getContainers(null);
            }
            return List.of();
        }
    }

    private record Evidence(Class<?> type, CompoundTag material) {}

    /** One inventory scan per medium and access mode. The port number is never
     * reconstructed by looking for the first matching or non-full item. */
    private static final class Registration {
        final List<?> all;
        final List<CompoundTag> material = new ArrayList<>();
        final Set<Object> aliases = Collections.newSetFromMap(new IdentityHashMap<>());
        final Set<Class<?>> repeated = new HashSet<>();
        final Set<Evidence> unaccounted = new HashSet<>();
        final Set<Evidence> unequal = new HashSet<>();

        Registration(List<?> slots, String kind, Map<Product, BigInteger> accounts) {
            all = slots;
            var identities = Collections.newSetFromMap(new IdentityHashMap<>());
            var classes = new HashSet<Class<?>>();
            var claims = new HashMap<Integer,Map<CompoundTag, BigInteger>>();
            var first = new HashMap<Evidence, BigInteger>();
            accounts.forEach((entry, due) -> {
                if (entry.legacyPort() && entry.kind().equals(kind) && entry.port() < slots.size()) {
                    claims.computeIfAbsent(entry.port(), ignored -> new HashMap<>())
                            .merge(entry.material(), due, BigInteger::add);
                }
            });
            for (int i = 0; i < slots.size(); i++) {
                Object slot = Objects.requireNonNull(slots.get(i));
                if (!identities.add(slot)) aliases.add(slot);
                Class<?> type = slot.getClass();
                if (!classes.add(type)) repeated.add(type);
                CompoundTag stack = prototype(slot);
                material.add(stack);
                var old = claims.getOrDefault(i, Map.of());
                if (stack != null && !old.containsKey(stack)) unaccounted.add(new Evidence(type, stack));
                // An old view could already be swapped at deposit. Two full
                // indistinguishable lanes with 4 and 6 due have the same save
                // as the opposite history. Never guess which lane owns more.
                // Equal balances are invariant under every such permutation.
                old.forEach((item, due) -> {
                    var key = new Evidence(type, item);
                    if (!item.equals(stack)) unaccounted.add(key);
                    var prior = first.putIfAbsent(key, due);
                    if (prior != null && !prior.equals(due)) unequal.add(key);
                });
            }
        }
    }

    String identify(String medium, Product k, Map<Product, BigInteger> originals) {
        try {
            Bank bank = switch (medium) {
                case "item" -> Bank.ITEM;
                case "fluid" -> Bank.FLUID;
                case "gas" -> Bank.GAS;
                case "infuse" -> Bank.INFUSION;
                case "pigment" -> Bank.PIGMENT;
                case "slurry" -> Bank.SLURRY;
                case "energy" -> Bank.ENERGY;
                default -> null;
            };
            if (bank == null) return "layout";
            var view = registrations.computeIfAbsent(k.kind(),
                    kind -> new Registration(bank.registered(owner), kind, originals));
            if (k.port() < 0 || k.port() >= view.all.size()) return "layout";
            Object target = view.all.get(k.port());
            if (view.aliases.contains(target)) return "alias";
            if (target == null || !medium.equals(MekYield.channel(target))) return "layout";
            String key = OutputMember.identify(owner, target);
            if (key == null || OutputMember.resolve(owner, key) != target) return "layout";
            boolean supply = k.kind().startsWith("supply/");
            if (supply && (key.contains("/outputSlots/") || key.contains("/secondaryOutputSlots/")
                    || key.contains("/outputSlot/")) || !supply && (key.contains("/inputSlots/")
                    || key.contains("/inputSlot/"))) return "role";

            // The registered slot, the typed owner and the stored material
            // must agree. A different full slot can have blocked a wrong old
            // ordinal before save. Do not unlock it later when that slot drains.
            CompoundTag stored = view.material.get(k.port());
            if (stored != null && !stored.equals(k.material())) return "conflict";
            if (stored == null && (view.repeated.contains(target.getClass())
                    || target instanceof IInventorySlot && !(supply ? key.contains("/inputSlot/") : key.contains("/outputSlot/"))))
                return "empty";
            if (stored != null) {
                var proof = new Evidence(target.getClass(), stored);
                if (view.unaccounted.contains(proof)) return "ambiguous";
                if (view.unequal.contains(proof)) return "unequal";
            }
            return key;
        } catch (RuntimeException | LinkageError unavailable) {
            return "layout";
        }
    }

    private static CompoundTag prototype(Object slot) {
        if (slot instanceof IInventorySlot item) return item.isEmpty() ? null
                : item.getStack().copyWithCount(1).save(new CompoundTag());
        if (slot instanceof IExtendedFluidTank fluid) return fluid.isEmpty() ? null
                : new FluidStack(fluid.getFluid(),1).writeToNBT(new CompoundTag());
        if (slot instanceof IChemicalTank<?,?> chemical && !chemical.isEmpty()) {
            var tag = chemical.getStack().write(new CompoundTag());
            tag.putLong("amount",1L);
            return tag;
        }
        if (slot instanceof IEnergyContainer) return new CompoundTag();
        return null;
    }
}
