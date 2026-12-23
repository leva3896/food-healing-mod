package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.tags.*;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
@Pseudo
@Mixin(targets = "net.darkhax.botanypots.data.recipes.crop.BasicCrop", remap = false)
public abstract class FruitChanceMixin {
    @Redirect(method = "generateDrops", at = @At(value = "INVOKE",
            target = "Lnet/darkhax/botanypots/data/recipes/crop/HarvestEntry;getChance()F"))
    private float foodhealing$fruitChance(@Coerce Object raw, java.util.Random rng, Level world, BlockPos pos, @Coerce Object pot) {
        var entry = (PotAccess.Entry)raw;
        float chance = entry.getChance();
        var seed = ((PotAccess)pot).getInventory().getItem(1);
        if (!(seed.is(ItemTags.SAPLINGS) || seed.getItem() instanceof net.minecraft.world.item.BlockItem plant
                && plant.getBlock().defaultBlockState().is(BlockTags.SAPLINGS))) return chance;
        var fruit = entry.getItem();
        var id = ForgeRegistries.ITEMS.getKey(fruit.getItem());
        boolean pamFruit = id != null && id.getNamespace().equals("pamhc2trees") && fruit.isEdible();
        if (!pamFruit && !fruit.is(FRUITS)) return chance;
        return (float)Math.min(1, chance * (1 + 4d * MassProduction.shared(world)));
    }
    @Unique private static final TagKey<Item> FRUITS = ItemTags.create(new ResourceLocation("foodhealing", "tree_fruits"));
}
