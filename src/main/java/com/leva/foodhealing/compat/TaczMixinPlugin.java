package com.leva.foodhealing.compat;

import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import java.util.List;
import java.util.Set;

/** Mandatory when applicable; absence/version filtering is not an injection failure fallback. */
public final class TaczMixinPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (mixin.contains(".mixin.cadence.")) return WeaponSites.enabled(mixin);
        if (mixin.contains(".mixin.industry.")) return IndustrialSites.allowed(mixin);
        if (mixin.contains(".mixin.production.")) {
            String mod = mixin.endsWith(".CoffeeServingMixin") ? "coffee_delight"
                    : mixin.endsWith(".MixingFoodMixin") ? "extradelight"
                    : mixin.endsWith(".FryerFoodMixin") ? "casualness_delight"
                    : mixin.endsWith(".BlockPlateTargetMixin") ? "cuisinedelight"
                    : mixin.endsWith(".PlayerPlateTargetMixin") ? "cuisinedelight"
                    : mixin.endsWith(".PlatedCuisineMixin") ? "cuisinedelight"
                    : mixin.endsWith(".KettleDrinkMixin") ? "farmersrespite"
                    : mixin.endsWith(".KettleServingMixin") ? "farmersrespite"
                    : mixin.endsWith(".KegDrinkMixin") ? "brewinandchewin"
                    : mixin.endsWith(".KegServingMixin") ? "brewinandchewin"
                    : (mixin.endsWith(".OvenFoodMixin") || mixin.endsWith(".OvenRecipeMixin")) ? "extradelight"
                    : mixin.endsWith(".GrillFoodMixin") ? "barbequesdelight"
                    : mixin.endsWith(".CookingBatchMixin") ? "farmersdelight"
                    : mixin.endsWith(".MobFarmMixin") ? "easy_mob_farm"
                    : (mixin.endsWith(".TieredPotMixin") || mixin.endsWith(".TieredPotManualMixin")) ? "botanypotstiers" : "botanypots";
            return FMLLoader.getLoadingModList().getMods().stream().anyMatch(entry -> entry.getModId().equals(mod));
        }
        if (mixin.endsWith(".SlashBladeSwordContactMixin")) {
            return FMLLoader.getLoadingModList().getMods().stream().anyMatch(mod ->
                    mod.getModId().equals("slashblade") && mod.getVersion().toString().equals("1.9.65"));
        }
        if (mixin.endsWith(".RadiationEntityMixin")) return MekanismRadiationGate.exact();
        if (mixin.endsWith(".TaczInvaderCandidateMixin")) return InvaderArtifactGate.trial() && InvaderArtifactGate.tacz();
        // The standalone route retains its exact vanilla absorption floor. Only the
        // audited provider selects float input composition; no optional class is loaded.
        if (mixin.equals("com.leva.foodhealing.mixin.LivingEntityMixin")
                || mixin.equals("com.leva.foodhealing.mixin.ApothicHeroicsArmorMixin")) {
            boolean apothicArmor = FMLLoader.getLoadingModList().getMods().stream().anyMatch(mod ->
                    mod.getModId().equals("attributeslib") && mod.getVersion().toString().equals("1.3.7"));
            return mixin.endsWith(".ApothicHeroicsArmorMixin") ? apothicArmor : !apothicArmor;
        }
        if (!mixin.contains(".mixin.tacz.")) return true;
        return FMLLoader.getLoadingModList().getMods().stream().anyMatch(mod -> {
            if (!mod.getModId().equals("tacz")) return false;
            String version = mod.getVersion().toString();
            boolean hotfix120 = TaczAmmoCompatibility.HOTFIX_120_VERSION.equals(version);
            if (hotfix120 && !Tacz120Shape.artifact()) return false;
            if (mixin.endsWith(".TaczSpreadVectorMixin") || mixin.endsWith(".TaczPrecisionMixin") || mixin.endsWith(".TaczRecoilMixin"))
                return hotfix120 || TaczAmmoCompatibility.RELEASE_118_VERSION.equals(version);
            if (mixin.contains(".TaczWeakpoint")) {
                boolean supported = hotfix120 || TaczAmmoCompatibility.RELEASE_118_VERSION.equals(version);
                return supported && (!mixin.endsWith("DamageMixin")
                        || !com.leva.foodhealing.compat.turrets.TurretMixinPlugin.matchedPair());
            }
            if (mixin.endsWith(".TaczScript120Mixin")) return hotfix120;
            if (mixin.endsWith(".TaczScriptMixin") && hotfix120) return false;
            if (mixin.endsWith(".TaczShootMixin")) return TaczAmmoCompatibility.SUPPORTED_VERSION.equals(version);
            if (mixin.endsWith(".TaczShoot118Mixin")) return TaczAmmoCompatibility.RELEASE_118_VERSION.equals(version) || hotfix120;
            return TaczAmmoCompatibility.supportedVersion(version);
        });
    }
    @Override public void onLoad(String name) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".RadiationEntityMixin")) MekanismRadiationGate.verifyShape(node);
        if (mixin.contains(".mixin.tacz.") && Tacz120Shape.artifact()) Tacz120Shape.before(node, mixin);
    }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".TaczInvaderCandidateMixin")) TaczInvaderCandidatePatch.apply(node);
        if (mixin.contains(".mixin.cadence.")) WeaponSites.apply(node);
        if (mixin.contains(".mixin.industry.") && mixin.endsWith("Products")) IndustrialSites.weave(node);
        if (mixin.endsWith(".ShieldHurtScopeMixin")) PlayerGuardCallSite.apply(node);
    }
}
