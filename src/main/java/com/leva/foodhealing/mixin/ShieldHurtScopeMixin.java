package com.leva.foodhealing.mixin;

import com.leva.foodhealing.guard.GuardImpact;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Player.class)
public abstract class ShieldHurtScopeMixin extends LivingEntity {
    protected ShieldHurtScopeMixin(EntityType<? extends LivingEntity> type, Level level) { super(type, level); }

    // Forge has already qualified the weapon. Suppress only this blocked attack's native disable.
    @Redirect(method = "blockUsingShield", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;disableShield(Z)V"))
    private void foodhealing$guardShieldUse(Player defender, boolean guaranteed, LivingEntity attacker) {
        if (!GuardImpact.protectsFromBlockedAttacker(defender, attacker)) {
            if (!(defender instanceof ServerPlayer p && com.leva.foodhealing.guard.AdvancedDefense.disable(p)))
                defender.disableShield(guaranteed);
        }
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method="blockUsingShield", at=@At(value="INVOKE", remap=false,
            target="Lnet/minecraft/world/item/ItemStack;canDisableShield(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z"),index=0)
    private net.minecraft.world.item.ItemStack foodhealing$equippedShield(net.minecraft.world.item.ItemStack used) {
        return (Object)this instanceof ServerPlayer p ? com.leva.foodhealing.guard.AdvancedDefense.equipped(p, used) : used;
    }

    // The plugin connects the native super call after argument modifiers have run.
    private boolean foodhealing$shieldImpact(DamageSource source, float amount) {
        LivingEntity self = this;
        if (!(self instanceof ServerPlayer player)) return super.hurt(source,amount);
        var combat = com.leva.foodhealing.CombatStats.beforeImpact(player);
        try {
            return foodhealing$blockedHurt(self, source, amount);
        } finally {
            if (combat != null) combat.finish(player, source);
        }
    }

    private boolean foodhealing$blockedHurt(LivingEntity self, DamageSource source, float amount) {
        if (!(self.isBlocking() || GuardImpact.scoped() || com.leva.foodhealing.guard.AdvancedDefense.needsScope((ServerPlayer)self))) return super.hurt(source,amount);
        try (GuardImpact hit = GuardImpact.enter(self, source, false)) {
            return super.hurt(source,amount);
        }
    }
    @Redirect(method="actuallyHurt", at=@At(value="INVOKE", remap=false,
            target="Lnet/minecraftforge/common/ForgeHooks;onLivingHurt(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float foodhealing$heroic(LivingEntity victim, DamageSource source, float amount) {
        float adjusted = net.minecraftforge.common.ForgeHooks.onLivingHurt(victim, source, amount);
        return victim instanceof ServerPlayer p ? GuardImpact.protect(p, source, adjusted, amount) : adjusted;
    }
    @ModifyVariable(method="hurtCurrentlyUsedShield",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private float foodhealing$finiteWear(float amount) {
        return (Object)this instanceof ServerPlayer p && GuardImpact.forPlayer(p) != null
                ? com.leva.foodhealing.guard.AdvancedDefense.durabilityInput(p,amount) : amount;
    }
    @Inject(method="hurtCurrentlyUsedShield", at=@At("HEAD"), cancellable=true)
    private void foodhealing$autoWear(float damage, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer p && com.leva.foodhealing.guard.AdvancedDefense.wear(p, damage)) ci.cancel();
    }
    // Preserve vanilla/Apothic armor and magic mitigation, then reduce the loss of either health pool.
    @Redirect(method="actuallyHurt", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/entity/player/Player;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"),
            require=1, allow=1)
    private float foodhealing$challengerDamage(Player self, DamageSource source, float damage) {
        float amount = getDamageAfterMagicAbsorb(source, damage);
        if (!(self instanceof ServerPlayer player) || !(amount > 0)) return amount;
        return player.getCapability(com.leva.foodhealing.capability.ShokugiProvider.SHOKUGI_CAPA)
                .map(data -> com.leva.foodhealing.AdvancedFoodCombat.incoming(player, data, amount)).orElse(amount);
    }
}
