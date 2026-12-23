package com.leva.foodhealing;

import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Read-only server stack validation before vanilla's 0..255 clamp or integer narrowing. */
final class CrossbowQuickCharge {
    private static final ResourceLocation ID = new ResourceLocation("minecraft", "quick_charge");
    private CrossbowQuickCharge() { }
    static int read(ItemStack weapon) {
        CompoundTag root = weapon.getTag();
        Tag raw = root == null ? null : root.get("Enchantments");
        if (raw != null) {
            if (!(raw instanceof ListTag list) || (!list.isEmpty() && list.getElementType() != Tag.TAG_COMPOUND)) return -1;
            for (int i = 0; i < list.size(); i++) {
                CompoundTag enchant = list.getCompound(i);
                if (ID.equals(EnchantmentHelper.getEnchantmentId(enchant)) && !validRawLevel(enchant.get("lvl"))) return -1;
            }
        }
        int level = weapon.getEnchantmentLevel(Enchantments.QUICK_CHARGE);
        return CrossbowShotClock.supportedLevel(level) ? level : -1;
    }
    static boolean validRawLevel(Tag raw) {
        // Native enchant levels are integral. Reject floats, missing values and strings without repairing NBT.
        return raw instanceof NumericTag number && raw.getId() >= Tag.TAG_BYTE && raw.getId() <= Tag.TAG_LONG
                && CrossbowShotClock.supportedLevel(number.getAsLong());
    }
}
