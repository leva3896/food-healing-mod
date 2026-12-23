package com.leva.foodhealing.critical;

import com.leva.foodhealing.CombatStats;
import com.leva.foodhealing.RushCombat;
import com.leva.foodhealing.DamageEventHandler;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.compat.turrets.TurretAuthority;
import com.leva.foodhealing.weakpoint.WeakpointHit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** A roll belongs to one native contact, possibly composed of two TaCZ damage sources. */
@Mod.EventBusSubscriber(modid = "foodhealing")
public final class CriticalCombat {
    public static final class Gather extends Event {
        public final ServerPlayer attacker;
        public final LivingEntity target;
        public final WeakpointHit hit;
        public CriticalFormula.Skills skills;
        public double additionalChance;
        /** Optional authoritative region classification. False takes precedence over a physical HEAD. */
        public java.util.Optional<Boolean> regionWeakness = java.util.Optional.empty();
        private Gather(ServerPlayer p, LivingEntity target, WeakpointHit hit) {
            this.attacker=p; this.target=target; this.hit=hit;
            this.skills = p.getCapability(com.leva.foodhealing.capability.ShokugiProvider.SHOKUGI_CAPA)
                    .filter(com.leva.foodhealing.FoodHealingSkills::advancedUnlocked)
                    .map(data -> new CriticalFormula.Skills(
                            data.getBaseStatPoints(com.leva.foodhealing.FoodHealingBaseStatIds.CRITICAL_EYE),
                            data.getBaseStatPoints(com.leva.foodhealing.FoodHealingBaseStatIds.CRITICAL_BOOST), CombatStats.level(data, "steadfast_stance"),
                            com.leva.foodhealing.FoodHealingSkills.isEnabled(data,
                                    com.leva.foodhealing.FoodHealingSkillIds.WEAKNESS_EXPLOIT)))
                    .orElse(CriticalFormula.Skills.NONE);
        }
    }
    public record Roll(ServerPlayer attacker, LivingEntity target, WeakpointHit hit,
                         boolean effectiveWeak, double rate, boolean critical, double multiplier) {}
    public static final class Landed extends Event {
        public final Roll result;
        public final double actualLoss;
        public final int effectiveHits;
        public final boolean rushEligible;
        private Landed(Strike strike) {
            result = strike.result;
            actualLoss = strike.actualLoss;
            effectiveHits = strike.effectiveHits;
            rushEligible = strike.rushEligible;
        }
    }
    public static final class Strike {
        private Roll result;
        private boolean confirmed;
        private double actualLoss;
        private int effectiveHits = 1;
        private RushCombat.Hits hits = new RushCombat.Hits(0, false);
        private boolean rushEligible;
        private int rushMultiplier = 1;
        public void recordLoss(double loss) {
            if (loss > 0 && Double.isFinite(loss)) actualLoss += loss;
        }
        private float amount(ServerPlayer attacker, LivingEntity target, WeakpointHit hit, DamageSource source, float incoming) {
            if (result==null) {
                if (source.getEntity() == attacker) {
                    attacker.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
                        hits = RushCombat.hits(data);
                        rushEligible = RushCombat.enabled(data);
                        rushMultiplier = RushCombat.multiplier(data);
                    });
                } else {
                    var proof = TurretAuthority.hitSkills(target, source);
                    if (proof != null) {
                        hits = new RushCombat.Hits(proof.pursuit(), proof.wolf());
                        rushEligible = proof.rush();
                        rushMultiplier = proof.rushMultiplier();
                    }
                }
                var gather=new Gather(attacker,target,hit);
                MinecraftForge.EVENT_BUS.post(gather);
                var skills=gather.skills;
                boolean weak=skills.weak(target instanceof Mob, gather.regionWeakness.orElse(hit != null && hit.weak()));
                double rate=skills.rate(weak) + CombatStats.challengerChance(attacker) + gather.additionalChance;
                boolean crit=CriticalFormula.critical(rate,attacker.getRandom()::nextDouble);
                result=new Roll(attacker,target,hit,weak,rate,crit,crit?skills.criticalMultiplier(rate):1);
            }
            return result.attacker==attacker ? CriticalFormula.scale(incoming,result.multiplier * rushMultiplier) : incoming;
        }
        public void confirm() {
            if (confirmed || result==null) return;
            confirmed=true;
            MinecraftForge.EVENT_BUS.post(new Landed(this));
            if (!result.critical) return;
            var target=result.target;
            var level=result.attacker.serverLevel();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,target.getX(),target.getY(.65),target.getZ(),6,.16,.15,.16,.08);
            level.playSound(null,target.getX(),target.getY(),target.getZ(),SoundEvents.AMETHYST_BLOCK_HIT,SoundSource.PLAYERS,.4f,1.65f);
        }
    }

    private static final ThreadLocal<Damage> current = new ThreadLocal<>();
    public static final class Damage implements AutoCloseable {
        private final LivingEntity victim;
        private final DamageSource source;
        private final WeakpointHit hit;
        private final Strike strike;
        private final Damage parent;
        private boolean applied;
        private float repeatDamage;
        private boolean inNativeDamage;
        private boolean unsafeLink;

        public void insideNativeHurt() { inNativeDamage = true; }

        /** Repeat only after the native primary has consumed health or absorption. */
        public void landed(double primaryLoss) {
            if (unsafeLink || !Double.isFinite(primaryLoss)) return;
            strike.recordLoss(primaryLoss);
            if (!applied || !(primaryLoss > 0) || strike.hits.total() == 1) return;
            float hp = victim.getHealth(), absorption = victim.getAbsorptionAmount();
            int repeats = DamageEventHandler.repeat(victim, source,
                    repeatDamage > 0 ? repeatDamage : (float)primaryLoss, strike.hits.total() - 1, inNativeDamage);
            strike.recordLoss(CriticalFormula.observedLoss(hp, absorption, victim.getHealth(), victim.getAbsorptionAmount()));
            // Armor and penetrating components describe the same sequence of hits.
            strike.effectiveHits = Math.max(strike.effectiveHits, repeats + 1);
        }
        public Damage(LivingEntity victim, DamageSource source, WeakpointHit hit, Strike strike) {
            this.victim=victim; this.source=source; this.hit=hit; this.strike=strike;
            parent=current.get(); current.set(this);
        }
        @Override public void close() {
            if (parent==null) current.remove(); else current.set(parent);
        }
    }

    /**
     * Keep the provenance of an invalid input on this one component only.
     * A defensive multiplier may legitimately turn infinity into a finite
     * float. That must not authorize a new attack from the normalized value.
     */
    public static boolean allowLink(LivingEntity target, DamageSource source, float damage) {
        boolean finite = Float.isFinite(damage)
                && CriticalFormula.finiteVitals(target.getHealth(), target.getAbsorptionAmount());
        var scope = current.get();
        if (scope == null || scope.victim != target || scope.source != source) return finite;
        if (!finite) {
            scope.unsafeLink = true;
            scope.repeatDamage = 0;
        }
        return !scope.unsafeLink;
    }

    public static boolean captureRepeatDamage(LivingEntity target, DamageSource source, float damage) {
        var scope = current.get();
        if (scope == null || !scope.applied || scope.victim != target || scope.source != source) return false;
        if (!Float.isFinite(damage)) scope.unsafeLink = true;
        scope.repeatDamage = scope.unsafeLink ? 0 : damage;
        return true;
    }

    /** Applies only once per component, after ordinary outgoing bonuses and before armor. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void apply(LivingHurtEvent event) {
        var scope=current.get();
        if (com.leva.foodhealing.guard.AdvancedDefense.reflected(event.getSource()) || DamageEventHandler.isPursuitDamageTransaction() || scope==null || scope.applied || scope.victim!=event.getEntity() || scope.source!=event.getSource()
                || !(event.getAmount()>0) || !Float.isFinite(event.getAmount())) return;
        var source=scope.source;
        ServerPlayer attacker;
        if (source.getEntity() instanceof ServerPlayer p && (source.is(DamageTypes.PLAYER_ATTACK)
                || source.getDirectEntity() instanceof Projectile projectile && projectile.getOwner()==p)) attacker=p;
        else attacker=TurretAuthority.criticalPlayer(scope.victim,source);
        if (attacker==null) return;
        scope.applied=true;
        event.setAmount(scope.strike.amount(attacker,scope.victim,scope.hit,source,event.getAmount()));
    }

    /** Player targets have no mob weakpoint record. Preserve the same native shield/HP boundary. */
    public static void playerDamage(LivingEntity victim, DamageSource source, Runnable nativeDamage) {
        var outer=current.get();
        if (!(victim instanceof ServerPlayer) || outer!=null && outer.victim==victim && outer.source==source) {
            nativeDamage.run(); return;
        }
        var strike=new Strike();
        float hp=victim.getHealth(), absorption=victim.getAbsorptionAmount();
        try (var scope=new Damage(victim,source,null,strike)) {
            scope.insideNativeHurt();
            nativeDamage.run();
            double loss = CriticalFormula.observedLoss(hp, absorption, victim.getHealth(), victim.getAbsorptionAmount());
            if (loss > 0) { scope.landed(loss); strike.confirm(); }
        }
    }
    private CriticalCombat() {}
}
