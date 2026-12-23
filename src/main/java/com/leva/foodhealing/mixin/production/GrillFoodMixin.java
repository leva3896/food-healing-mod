package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.mao.barbequesdelight.content.block.GrillBlockEntity$ItemEntry",remap=false)
public abstract class GrillFoodMixin {
    @Shadow public ItemStack stack;
    @Redirect(method="tick",at=@At(value="FIELD",opcode=org.objectweb.asm.Opcodes.PUTFIELD,
        target="Lcom/mao/barbequesdelight/content/block/GrillBlockEntity$ItemEntry;stack:Lnet/minecraft/world/item/ItemStack;",ordinal=1))
    private void foodhealing$cooked(@Coerce Object entry,ItemStack result,@Coerce Object grill,boolean heated) {
        stack=StationPortions.food((BlockEntity)grill,result,result.getMaxStackSize());
    }
}
