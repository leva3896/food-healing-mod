package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowFullAutoController;
import com.leva.foodhealing.CrossbowInfinity;
import com.leva.foodhealing.CrossbowShotEffects;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import com.leva.foodhealing.CrossbowProjectileProvenance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void foodhealing$use(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> ci) {
        if (player instanceof ServerPlayer server && CrossbowFullAutoController.onUse(server, hand, player.getItemInHand(hand)))
            ci.setReturnValue(InteractionResultHolder.consume(player.getItemInHand(hand)));
    }
    @Redirect(method="releaseUsing",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/CrossbowItem;tryLoadProjectiles(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean foodhealing$load(LivingEntity actor,ItemStack weapon) { return CrossbowInfinity.load(actor,weapon); }
    @Inject(method="tryLoadProjectiles",at=@At("HEAD"))
    private static void foodhealing$enterLoad(LivingEntity actor,ItemStack weapon,CallbackInfoReturnable<Boolean> ci) { CrossbowInfinity.enterLoad(); }
    @Inject(method="tryLoadProjectiles",at=@At("RETURN"))
    private static void foodhealing$exitLoad(LivingEntity actor,ItemStack weapon,CallbackInfoReturnable<Boolean> ci) { CrossbowInfinity.exitLoad(); }
    @Redirect(method="loadProjectile",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack foodhealing$nonConsuming(ItemStack source,int count,LivingEntity actor,ItemStack weapon,ItemStack ammo,boolean secondary,boolean creative) {
        return CrossbowInfinity.split(source,count,actor,weapon,secondary,creative);
    }
    @Redirect(method="loadProjectile",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;copy()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack foodhealing$sideProvenance(ItemStack source,LivingEntity actor,ItemStack weapon,ItemStack ammo,boolean secondary,boolean creative) {
        return CrossbowInfinity.sideCopy(source,actor,weapon,secondary,creative);
    }
    @Inject(method = "loadProjectile", at = @At("HEAD"), cancellable = true)
    private static void foodhealing$ammo(LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean secondary, boolean creative, CallbackInfoReturnable<Boolean> ci) {
        if (CrossbowProjectileProvenance.loading(shooter, weapon) && !CrossbowProjectileProvenance.supportedAmmo(ammo)) ci.setReturnValue(false);
    }
    @Inject(method = "performShooting", at = @At("HEAD"))
    private static void foodhealing$enter(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float velocity, float inaccuracy, CallbackInfo ci) {
        CrossbowProjectileProvenance.enterNative();
        CrossbowShotEffects.enterNative();
    }
    @Inject(method = "performShooting", at = @At("RETURN"))
    private static void foodhealing$exit(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float velocity, float inaccuracy, CallbackInfo ci) {
        CrossbowShotEffects.exitNative();
        CrossbowProjectileProvenance.exitNative();
    }
    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;performShooting(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;FF)V"))
    private void foodhealing$manual(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float velocity, float inaccuracy) {
        try (var ignored = CrossbowShotEffects.openManual(level, shooter, hand, weapon)) {
            CrossbowItem.performShooting(level, shooter, hand, weapon, velocity, inaccuracy);
        }
    }
    @ModifyArg(method = "performShooting", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;shootProjectile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;FZFFF)V"), index = 9, require = 3)
    private static float foodhealing$angles(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, ItemStack ammo, float pitch, boolean creative, float velocity, float inaccuracy, float angle) {
        return CrossbowShotEffects.angle(level, shooter, hand, weapon, angle);
    }
    @ModifyArg(method = "performShooting", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;shootProjectile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;FZFFF)V"), index = 7, require = 3)
    private static float foodhealing$velocity(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, ItemStack ammo, float pitch, boolean creative, float velocity, float inaccuracy, float angle) {
        return CrossbowShotEffects.velocity(level, shooter, hand, weapon, ammo, velocity);
    }
    @Redirect(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private static void foodhealing$sound(Level target, Player excluded, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch,
            Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, ItemStack ammo, float shotPitch, boolean creative, float velocity, float inaccuracy, float angle) {
        CrossbowShotEffects.playShotSound(target, excluded, x, y, z, sound, source, volume, pitch, shooter, hand, weapon);
    }
    @Redirect(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean foodhealing$spawn(Level target, Entity entity, Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, ItemStack ammo, float pitch, boolean creative, float velocity, float inaccuracy, float angle) {
        CrossbowProjectileProvenance.markNativeSpawn(entity, shooter, hand, weapon);
        CrossbowShotEffects.markSpeedSpawn(entity, shooter, hand, weapon, ammo);
        CrossbowInfinity.markSpawn(entity, shooter, weapon, ammo);
        CrossbowShotEffects.markIFrameSpawn(entity, shooter, hand, weapon, ammo);
        CrossbowShotEffects.markPowerAndVisual(entity, shooter, hand, weapon, ammo);
        CrossbowShotEffects.markImmunitySpawn(entity, shooter, hand, weapon, ammo);
        return target.addFreshEntity(entity);
    }
}
