package com.leva.foodhealing.client;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Client-side visual extension. Register a main-hand item during client setup.
 * The sampler is chosen at action start, so changing slots cannot restart a clip. */
public final class DodgeAnimationRegistry {
    @FunctionalInterface
    public interface Sampler {
        /** Time is in ticks including the partial tick. The rig mirrors side steps. */
        DodgeClips.Key sample(DodgeClips defaultClip, float tick);
    }

    static final Sampler DEFAULT = DodgeClips::sample;
    private static final ConcurrentMap<ResourceLocation, Sampler> ITEMS = new ConcurrentHashMap<>();

    private DodgeAnimationRegistry() {}

    public static void register(ResourceLocation itemId, Sampler sampler) {
        if (ITEMS.putIfAbsent(Objects.requireNonNull(itemId), Objects.requireNonNull(sampler)) != null)
            throw new IllegalArgumentException("Duplicate dodge animation for " + itemId);
    }

    static Sampler forItem(ItemStack stack) {
        if (stack.isEmpty() || ITEMS.isEmpty()) return DEFAULT;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? DEFAULT : ITEMS.getOrDefault(id, DEFAULT);
    }
}
