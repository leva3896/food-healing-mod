package com.leva.foodhealing;

import com.leva.foodhealing.capability.IShokugiData;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.dodge.DodgeAction;
import com.leva.foodhealing.network.PacketHandler;
import com.leva.foodhealing.network.SupremacySignal;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import java.util.Map;
import java.util.WeakHashMap;

/** A paid interval belongs to this skill, independent of Rush, exhaustion and weapon cooldowns. */
@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID)
public final class Supremacy {
    private Supremacy() {}
    public interface View {
        boolean foodhealing$supremacy();
        void foodhealing$showSupremacy(boolean active);
    }

    private static final class Meter {
        long lastActive = Long.MIN_VALUE;
        boolean announced;
    }

    private static final Map<ServerPlayer,Meter> METERS = new WeakHashMap<>();

    static boolean eligible(IShokugiData data, int food) {
        return food > 0 && data.getSkillLevel(FoodHealingSkillIds.SUPREMACY) == 1
                && !data.isSkillDisabled(FoodHealingSkillIds.SUPREMACY) && FoodHealingSkills.advancedUnlocked(data);
    }

    public static boolean active(Entity entity) {
        if (!(entity instanceof Player player) || !player.isAlive() || player.isRemoved()) return false;
        if (player.level().isClientSide && !player.isLocalPlayer()) return ((View)player).foodhealing$supremacy();
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(d -> eligible(d, player.getFoodData().getFoodLevel())).orElse(false);
    }

    /** Rounding is per completed activation tick. Disabling never erases unpaid ticks. */
    static boolean accrue(IShokugiData data) {
        int next = data.supremacyTicks() + 1;
        boolean due = next >= SkillTuning.SUPREMACY_PERIOD;
        data.setSupremacyTicks(due ? 0 : next);
        return due;
    }

    public static void account(ServerPlayer player, IShokugiData data) {
        var food = player.getFoodData();
        if (!player.isAlive() || !eligible(data, food.getFoodLevel())) return;
        var meter = METERS.computeIfAbsent(player, p -> new Meter());
        long tick = player.level().getGameTime();
        if (meter.lastActive == tick) return;
        meter.lastActive = tick;
        if (accrue(data)) {
            var cost = DodgeAction.charge(food.getFoodLevel(), food.getSaturationLevel(), 0);
            if (cost == null) return;
            food.setFoodLevel(cost.food());
            food.setSaturation(cost.saturation());
            player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), cost.food(), cost.saturation()));
        }
    }

    public static void announce(ServerPlayer player) {
        boolean on = active(player);
        Meter meter = METERS.get(player);
        if (!on && meter == null) return;
        if (meter == null) meter = METERS.computeIfAbsent(player,p -> new Meter());
        if (on != meter.announced) {
            meter.announced = on;
            PacketHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new SupremacySignal(player.getId(), on));
        }
    }

    /**
     * Use Forge's remaining draw time for continuous bow and spear pulls. Release,
     * min charge, arrow selection, ammunition and durability still run natively.
     * Never accelerate crossbow reload, food, blocking or a custom charge technique.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pull(LivingEntityUseItemEvent.Tick e) {
        if (e.getDuration() <= 1 || !(e.getEntity() instanceof Player player)) return;
        var stack = e.getItem();
        int elapsed = stack.getUseDuration() - e.getDuration();
        if (elapsed < 0 || elapsed % SkillTuning.ATTACK_FAST != SkillTuning.ATTACK_NORMAL - 1) return;
        var item = stack.getItem();
        var type = stack.getUseAnimation();
        String name = item.getClass().getName();
        int mode = INFINITY_LAUNCHER.equals(name) && stack.hasTag()
                ? stack.getTag().getInt("Plunger") : 0;
        int limit = drawTicks(name, type.name(),
                item instanceof BowItem, item instanceof TridentItem, mode);
        if (elapsed < limit && active(player)) e.setDuration(e.getDuration() - 1);
    }

    private static final String INFINITY_LAUNCHER = "com.buuz135.industrial.item.infinity.item.ItemInfinityLauncher";

    /** Native release still chooses the projectile, stage, cost and cooldown.
     * Some spell, utility and package items also report BOW. Never infer an
     * attack from the use animation alone, nor advance a generic spell clock. */
    static int drawTicks(String item, String animation, boolean bow, boolean trident, int mode) {
        if ("BOW".equals(animation)) {
            return switch (item) {
                case "slimeknights.tconstruct.library.tools.item.ranged.ModifiableBowItem",
                     "com.brandon3055.draconicevolution.items.equipment.ModularBow" -> Integer.MAX_VALUE;
                // IF 3.5.22 uses the same pose for RELEASE, CAPTURE and DAMAGE.
                case INFINITY_LAUNCHER -> mode == 2 ? 20 : 0;
                case "twilightforest.item.MoonwormQueenItem" -> 13;
                default -> bow ? 20 : 0;
            };
        }
        if ("GUNGNIR_SPEAR".equals(animation)
                && "com.mega.revelationfix.common.item.tool.combat.trident.GungnirItem".equals(item)) return 7;
        if (!"SPEAR".equals(animation)) return 0;
        return switch (item) {
            case "auviotre.enigmatic.addon.contents.items.AstralSpear" -> 60;
            case "auviotre.enigmatic.addon.contents.items.IchorSpear",
                 "io.redspace.ironsspellbooks.item.weapons.TwilightGaleItem" -> 8;
            case "com.buuz135.industrial.item.infinity.item.ItemInfinityTrident" -> 10;
            default -> trident ? 10 : 0;
        };
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)
                || p.connection == null || p.isRemoved()) return;
        p.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> account(p,data));
        announce(p);
    }

    @SubscribeEvent public static void track(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer observer && e.getTarget() instanceof ServerPlayer other && active(other))
            PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> observer), new SupremacySignal(other.getId(),true));
    }

    @SubscribeEvent public static void disconnect(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) METERS.remove(p);
    }

    /** Tick rounding with a per-actor residual. Never update age, attackStrengthTicker or game time. */
    public static final class Rhythm {
        private int remainder;
        public int shorten(int duration) {
            if (duration <= 1) return duration;
            long numerator = (long)duration * SkillTuning.ATTACK_NORMAL + remainder;
            remainder = (int)(numerator % SkillTuning.ATTACK_FAST);
            return (int)(numerator / SkillTuning.ATTACK_FAST);
        }
    }

    public static long millis(long original) {
        if (original <= 1) return original;
        return original / SkillTuning.ATTACK_FAST * SkillTuning.ATTACK_NORMAL
                + Math.round((original % SkillTuning.ATTACK_FAST) * SkillTuning.ATTACK_DURATION);
    }
}
