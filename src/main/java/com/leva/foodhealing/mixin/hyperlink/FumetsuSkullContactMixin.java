package com.leva.foodhealing.mixin.hyperlink;

import com.leva.foodhealing.dodge.ServerDodge;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets="com.sakurafuld.hyperdaimc.content.hyper.fumetsu.skull.FumetsuSkull",remap=false)
public abstract class FumetsuSkullContactMixin {
    @ModifyArg(method="onHitEntity",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;m_6249_(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"),index=2,require=1)
    private Predicate<Entity> foodhealing$dodgeSkull(Predicate<Entity> original) {
        return original.and(entity -> !(entity instanceof ServerPlayer player && ServerDodge.immune(player)));
    }
}
