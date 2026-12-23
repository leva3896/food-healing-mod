package com.leva.foodhealing.mixin.fantasyending;

import com.leva.foodhealing.dodge.ServerDodge;
import java.util.function.Predicate;
import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.guard.AdvancedDefense;
import com.leva.foodhealing.guard.GuardSequence;
import com.leva.foodhealing.compat.fantasyending.UomPulse;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mega.uom.common.damagesource.ModDamageSources;
import com.mega.uom.util.entity.EntityActuallyHurt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets="com.mega.uom.common.entity.boss.uom.UomWither",remap=false)
public abstract class UomFinalContactMixin {
    @ModifyArg(method="finalSkillAttack",at=@At(value="INVOKE",target="Ljava/util/List;removeIf(Ljava/util/function/Predicate;)Z"),index=0,require=1)
    private Predicate<Entity> foodhealing$dodgePulse(Predicate<Entity> excluded) {
        return excluded.or(entity -> entity instanceof ServerPlayer player && ServerDodge.immune(player));
    }
    @WrapMethod(method="finalSkillAttack")
    private void foodhealing$onePulse(Operation<Void> original) {
        GuardSequence.run(() -> original.call());
    }

    @WrapOperation(method="finalSkillAttack", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/entity/LivingEntity;m_7292_(Lnet/minecraft/world/effect/MobEffectInstance;)Z"), require=1, allow=1)
    private boolean foodhealing$newEffect(LivingEntity target, MobEffectInstance effect, Operation<Boolean> original,
                                          @Share("pulse") LocalRef<UomPulse> state) {
        state.set(null);
        if (!(target instanceof ServerPlayer p) || !AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.GUARD_UP)
                || !(p.isBlocking() || AdvancedDefense.needsScope(p))) return original.call(target,effect);
        LivingEntity owner = (LivingEntity)(Object)this;
        state.set(new UomPulse(p, owner, ModDamageSources.causeDeathFeDamage(owner), effect));
        return false; // native method discards this return value
    }

    @WrapOperation(method="finalSkillAttack", at=@At(value="INVOKE",
            target="Lcom/mega/uom/util/entity/EntityASMUtil;addDelta(Lnet/minecraft/world/entity/LivingEntity;F)V"), require=3, allow=3)
    private void foodhealing$delta(LivingEntity target, float signed, Operation<Void> original,
                                   @Share("pulse") LocalRef<UomPulse> state) {
        float remainder = state.get() == null ? signed : state.get().delta(signed);
        if (state.get() == null || remainder != 0) original.call(target,remainder);
    }

    @WrapOperation(method="finalSkillAttack", at=@At(value="INVOKE",
            target="Lcom/mega/uom/util/entity/EntityActuallyHurt;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;FZ)V"), require=3, allow=3)
    private void foodhealing$numeric(EntityActuallyHurt helper, DamageSource source, float amount, boolean forced,
                                     Operation<Void> original, @Share("pulse") LocalRef<UomPulse> state) {
        if (state.get() == null) original.call(helper,source,amount,forced);
        else state.get().numeric(helper,source,() -> original.call(helper,source,amount,forced));
    }

    @WrapOperation(method="finalSkillAttack", at=@At(value="FIELD", opcode=org.objectweb.asm.Opcodes.PUTFIELD,
            target="Lnet/minecraft/world/entity/LivingEntity;f_20916_:I"), require=1, allow=1)
    private void foodhealing$reaction(LivingEntity target, int ticks, Operation<Void> original,
                                      @Share("pulse") LocalRef<UomPulse> state) {
        if (state.get() == null || !state.get().protectedReaction()) original.call(target,ticks);
    }

    @WrapOperation(method="finalSkillAttack", at=@At(value="INVOKE", ordinal=5,
            target="Lnet/minecraft/world/entity/LivingEntity;m_21223_()F"), require=1, allow=1)
    private float foodhealing$finish(LivingEntity target, Operation<Float> original,
                                     @Share("pulse") LocalRef<UomPulse> state) {
        if (state.get() != null) state.get().finish();
        state.set(null);
        return original.call(target);
    }

    // The native beam grants both effects only when hurt returned true.
    @org.spongepowered.asm.mixin.injection.Redirect(method="dreamShadowBeam", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/entity/LivingEntity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), require=1)
    private boolean foodhealing$dreamBeam(net.minecraft.world.entity.LivingEntity victim,
            net.minecraft.world.damagesource.DamageSource source, float amount) {
        return com.leva.foodhealing.guard.SpecialContact.dreamBeam(victim, (Entity)(Object)this, source, amount);
    }
}
