package com.leva.foodhealing.production;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** One paid craft per player. Forge carries the persisted compound across player clones. */
public final class PreparedFood {
    private static final String KEY = "foodhealing:prepared_food";
    private PreparedFood() {}

    private static CompoundTag ledger(ServerPlayer p) {
        var data = p.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, 10)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static boolean pending(ServerPlayer p) {
        return ledger(p).contains(KEY, 10);
    }

    public static void store(ServerPlayer p, ItemStack unit, long count, String recipe) {
        if (count <= 0 || pending(p)) throw new IllegalStateException("Invalid prepared food transaction");
        var batch = new CompoundTag();
        batch.put("Item", unit.copyWithCount(1).serializeNBT());
        batch.putLong("Remaining", count);
        batch.putString("Recipe", recipe);
        ledger(p).put(KEY, batch);
    }

    public static void storePlated(ServerPlayer p, ItemStack meal, ItemStack plate, long count, String source) {
        if (count <= 0 || meal.isEmpty() || plate.isEmpty()) return;
        if (!pending(p)) {
            store(p, meal, count, source);
            ledger(p).getCompound(KEY).put("Container",plate.copyWithCount(1).serializeNBT());
        }
        inspect(p,false);
    }

    public static long insert(ServerPlayer p, ItemStack unit, long remaining) {
        var slots = p.getInventory().items;
        for (int pass = 0; pass < 2 && remaining > 0; pass++) {
            for (int i = 0; i < slots.size() && remaining > 0; i++) {
                var existing = slots.get(i);
                if (existing.isEmpty() != (pass == 1)) continue;
                if (!existing.isEmpty() && !ItemStack.isSameItemSameTags(unit, existing)) continue;
                int add = (int)Math.min(remaining, unit.getMaxStackSize() - existing.getCount());
                if (add <= 0) continue;
                slots.set(i, unit.copyWithCount(existing.getCount() + add));
                remaining -= add;
            }
        }
        p.getInventory().setChanged();
        return remaining;
    }

    public static int inspect(ServerPlayer p, boolean claim) {
        var owner = ledger(p);
        if (!owner.contains(KEY, 10)) {
            p.sendSystemMessage(Component.translatable("message.foodhealing.prepared_empty"));
            return 0;
        }
        var batch = owner.getCompound(KEY);
        var unit = ItemStack.of(batch.getCompound("Item"));
        long left = batch.getLong("Remaining");
        if (unit.isEmpty() || left <= 0) return 0;
        if (claim) {
            ItemStack container = ItemStack.of(batch.getCompound("Container"));
            long eligible = left;
            if (!container.isEmpty()) {
                eligible = 0;
                for (var s : p.getInventory().items)
                    if (ItemStack.isSameItemSameTags(s, container)) eligible += s.getCount();
                eligible = Math.min(left, eligible);
            }
            long delivered = eligible - insert(p, unit, eligible);
            left -= delivered;
            if (!container.isEmpty()) {
                long cost = delivered;
                for (var stack : p.getInventory().items) {
                    if (cost == 0) break;
                    if (ItemStack.isSameItemSameTags(stack, container)) {
                        int used = (int)Math.min(cost, stack.getCount());
                        stack.shrink(used);
                        cost -= used;
                    }
                }
            }
            if (left == 0) owner.remove(KEY);
            else batch.putLong("Remaining", left);
            p.containerMenu.broadcastChanges();
        }
        if (left > 0 && batch.contains("Container"))
            p.sendSystemMessage(Component.translatable("message.foodhealing.prepared_container", ItemStack.of(batch.getCompound("Container")).getHoverName()));
        p.sendSystemMessage(Component.translatable("message.foodhealing.prepared_count", unit.getHoverName(), left));
        return 1;
    }
}
