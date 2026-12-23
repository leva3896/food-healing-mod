package com.leva.foodhealing.production.industry;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.chemical.merged.MergedChemicalTank;
import mekanism.common.capabilities.merged.MergedTank;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Addresses for machine-owned outputs, including factory lanes. The port
 * order in an unsided capability view is not the lane number. A key is
 * created only by reference identity in the owning field.
 * On load enumerate the installed type again. Never resolve classes or read
 * fields by arbitrary names supplied in saved data.
 */
final class OutputMember {
    private OutputMember() {}

    private static boolean orderedSlots(Class<?> owner) {
        return switch (owner.getName()) {
            case "mekanism.common.tile.machine.TileEntityFormulaicAssemblicator",
                 "mekanism.common.tile.factory.TileEntityFactory",
                 "com.jerry.mekanism_extras.common.tile.factory.TileEntityExtraFactory",
                 "io.github.masyumero.emextras.common.tile.factory.TileEntityEMExtraFactory" -> true;
            default -> false;
        };
    }
    private record Member(Field field, boolean lanes, String prefix, String part) {
        // A merged tank is one stable owner field with a different wrapper per
        // medium. Never infer the part from iteration order or its contents.
        private Object value(Object owner) throws IllegalAccessException {
            Object value = field.get(owner);
            if (part.isEmpty()) return value;
            if (!(value instanceof MergedChemicalTank merged)) return null;
            return switch (part) {
                case "gas" -> merged.getGasTank();
                case "infuse" -> merged.getInfusionTank();
                case "slurry" -> merged.getSlurryTank();
                case "pigment" -> merged.getPigmentTank();
                case "fluid" -> merged instanceof MergedTank tank ? tank.getFluidTank() : null;
                default -> null;
            };
        }

        private static List<?> elements(Object obj) {
            if (obj instanceof List<?> list) return list;
            if (obj instanceof IInventorySlot[] array) return Arrays.asList(array);
            return List.of();
        }

        void collect(Object owner, List<Object> result) {
            try {
                Object obj = value(owner);
                if (!lanes) {
                    if (obj != null) result.add(obj);
                } else result.addAll(elements(obj));
            } catch (IllegalAccessException | RuntimeException ignored) {
                // Not evidence of ownership.
            }
        }

        Object find(Object owner, Object identity, String saved) {
            if (saved != null && !saved.startsWith(prefix)) return null;
            try {
                Object obj = value(owner);
                if (!lanes) return match(obj, identity, saved, prefix);
                var list = elements(obj);
                int lane = -1;
                if (saved == null) {
                    for (int i = 0; i < list.size(); i++) {
                        if (list.get(i) == identity) {
                            lane = i;
                            break;
                        }
                    }
                } else {
                    // A receipt cannot choose a field or class to load. Parse
                    // only its lane, then require the entire key to match.
                    int sizeEnd = saved.indexOf('/', prefix.length());
                    if (sizeEnd < 0) return null;
                    int end = saved.indexOf('/', sizeEnd + 1);
                    if (end < 0) return null;
                    lane = Integer.parseInt(saved, sizeEnd + 1, end, 10);
                }
                if (lane < 0 || lane >= list.size()) return null;
                return match(list.get(lane), identity, saved, prefix + list.size() + "/" + lane + "/");
            } catch (IllegalAccessException | RuntimeException ignored) {
                // An inaccessible or changed member cannot authorize payment.
            }
            return null;
        }

        private static Object match(Object value, Object identity, String saved, String prefix) {
            if (value == null || identity != null && identity != value) return null;
            String key = prefix + value.getClass().getName();
            return identity != null ? key : key.equals(saved) ? value : null;
        }
    }

    private static final ClassValue<List<Member>> MEMBERS = new ClassValue<>() {
        @Override protected List<Member> computeValue(Class<?> owner) {
            var result = new ArrayList<Member>();
            // Machine output members live in concrete machines and their
            // prefabs, above the common capability plumbing. Enumerating
            // TileEntityMekanism's declared fields tries to link activeSound
            // (client-only SoundInstance) on a dedicated server, even if that
            // particular field is filtered out afterwards.
            for (Class<?> type = owner; type != null && type != Object.class
                    && type != TileEntityMekanism.class && type != BlockEntity.class; type = type.getSuperclass()) {
                try {
                    for (Field f : type.getDeclaredFields()) {
                        if (f.isSynthetic() || Modifier.isStatic(f.getModifiers())) continue;
                        Class<?> t = f.getType();
                        String name = f.getName();
                        boolean slotArray = t.isArray() && IInventorySlot.class.isAssignableFrom(t.getComponentType());
                        boolean list = orderedSlots(type) && List.class.isAssignableFrom(t);
                        boolean lanes = switch (name) {
                            case "outputSlots", "inputSlots" -> slotArray || list;
                            case "secondaryOutputSlots" -> slotArray;
                            case "inventorySlotsA", "inventorySlotsB" -> slotArray && type.getName().equals(
                                    "astral_mekanism.block.blockentity.storage.BEUniversalStorage");
                            default -> false;
                        };
                        boolean merged = MergedChemicalTank.class.isAssignableFrom(t);
                        if (!lanes && !merged && !IInventorySlot.class.isAssignableFrom(t)
                                && !IChemicalTank.class.isAssignableFrom(t)
                                && !IExtendedFluidTank.class.isAssignableFrom(t)
                                && !IEnergyContainer.class.isAssignableFrom(t)) continue;
                        if (!f.trySetAccessible()) continue;
                        String prefix = "member/1/" + type.getName() + "/" + name + "/";
                        if (merged) {
                            for (String part : List.of("gas", "infuse", "slurry", "pigment", "fluid"))
                                result.add(new Member(f, false, prefix + part + "/", part));
                        } else result.add(new Member(f, lanes, prefix, ""));
                    }
                } catch (LinkageError | RuntimeException ignored) {
                    // Other optional subclasses can also have unavailable
                    // field types. Forge can throw RuntimeException during
                    // linking. Only fully resolved members can authorize a payout.
                }
            }
            return List.copyOf(result);
        }
    };

    static void collect(Object owner, List<Object> result) {
        for (var member : MEMBERS.get(owner.getClass())) member.collect(owner, result);
    }

    static String identify(Object owner, Object target) {
        if (target == null) return null;
        for (var member : MEMBERS.get(owner.getClass())) {
            Object found = member.find(owner, target, null);
            if (found instanceof String key) return key;
        }
        return null;
    }

    static Object resolve(Object owner, String key) {
        if (!key.startsWith("member/1/")) return null;
        for (var member : MEMBERS.get(owner.getClass())) {
            Object exact = member.find(owner, null, key);
            if (exact != null) return exact;
        }
        return null;
    }
}
