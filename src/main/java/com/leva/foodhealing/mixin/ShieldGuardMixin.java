package com.leva.foodhealing.mixin;

import com.leva.foodhealing.guard.GuardImpact;
import com.leva.foodhealing.guard.ShieldGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ShieldGuardMixin {
    @Inject(method="isDamageSourceBlocked", at=@At("RETURN"), cancellable=true)
    private void foodhealing$advancedBlock(DamageSource source, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValue() && (Object)this instanceof ServerPlayer player && com.leva.foodhealing.guard.AdvancedDefense.additionalBlock(player, source))
            ci.setReturnValue(true);
    }
    // Both native iframe branches, after virtual damage calculation and before hurt effects.
    @Inject(method="hurt", at={
            @At(value="FIELD", target="Lnet/minecraft/world/entity/LivingEntity;lastHurt:F", opcode=181, ordinal=0),
            @At(value="FIELD", target="Lnet/minecraft/world/entity/LivingEntity;hurtDuration:I", opcode=181, ordinal=0)}, cancellable=true)
    private void foodhealing$heroicReaction(DamageSource source, float amount, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if ((Object)this instanceof ServerPlayer p && GuardImpact.cancelReaction(p, source)) ci.setReturnValue(false);
    }
    @ModifyConstant(method="isBlocking", constant=@Constant(intValue=5))
    private int foodhealing$raiseDelay(int vanilla) {
        if (!((Object)this instanceof Player p)) return vanilla;
        return p.getCooldowns().isOnCooldown(p.getUseItem().getItem()) ? Integer.MAX_VALUE : 0;
    }
    @Inject(method="startUsingItem", at=@At(value="FIELD", target="Lnet/minecraft/world/level/gameevent/GameEvent;ITEM_INTERACT_START:Lnet/minecraft/world/level/gameevent/GameEvent;"))
    private void foodhealing$raised(InteractionHand hand, CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer p) ShieldGuard.raised(p);
    }
    @Inject(method="stopUsingItem", at=@At("HEAD"))
    private void foodhealing$lowered(CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer p) ShieldGuard.stopped(p);
    }
    @Redirect(method="hurt", at=@At(value="INVOKE", target="Lnet/minecraftforge/common/ForgeHooks;onShieldBlock(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)Lnet/minecraftforge/event/entity/living/ShieldBlockEvent;", remap=false))
    private ShieldBlockEvent foodhealing$resolved(LivingEntity victim, DamageSource src, float damage) {
        ShieldBlockEvent decision = ForgeHooks.onShieldBlock(victim, src, damage);
        ShieldGuard.resolve(decision);
        return decision;
    }
    @Redirect(method="blockedByShield", at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void foodhealing$recoil(LivingEntity defender, double strength, double x, double z) {
        if (!GuardImpact.stopsRecoil(defender, (LivingEntity)(Object)this)) defender.knockback(strength,x,z);
    }
    @Redirect(method="hurt", at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void foodhealing$impact(LivingEntity victim,double strength,double x,double z,DamageSource src,float damage) {
        if (!GuardImpact.absorbs(victim,src)) victim.knockback(strength,x,z);
    }
}

