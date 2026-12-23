package com.leva.foodhealing.client;

import com.leva.foodhealing.SkillTuning;
import com.leva.foodhealing.Supremacy;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import java.lang.reflect.*;
import java.util.function.Consumer;

/** Client-only, per new playback instance. Never writes a shared animation or resource. */
public final class AttackPlayback {
    private AttackPlayback() {}

    public interface Track {
        void foodhealing$attackClip(boolean value);
    }
    public static boolean attack(String clip) {
        return clip != null && (clip.equals("shoot") || clip.startsWith("shoot_") || clip.equals("melee")
                || clip.startsWith("melee_") || clip.startsWith("attack_") || clip.equals("attack")
                || clip.equals("fire") || clip.endsWith("_fire") || clip.endsWith("_fire_upper"));
    }
    public static void start(Object instance,String name) {
        if (instance instanceof Track track) track.foodhealing$attackClip(attack(name));
    }
    public static long nanos(long nativeDelta) {
        if (nativeDelta<=0 || !Supremacy.active(Minecraft.getInstance().getCameraEntity())) return nativeDelta;
        return Math.round(nativeDelta*((double)SkillTuning.ATTACK_FAST/SkillTuning.ATTACK_NORMAL));
    }

    private static final ThreadLocal<Boolean> CURRENT = new ThreadLocal<>();
    public static <T> Consumer<T> once(Consumer<T> nativeAction,String name) {
        boolean attack=attack(name);
        return clip -> {
            var old=CURRENT.get();
            CURRENT.set(attack);
            try { nativeAction.accept(clip); }
            finally {
                if (old==null) CURRENT.remove(); else CURRENT.set(old);
            }
        };
    }
    public static Object gun(Object playerAnimation, Entity actor) {
        return Boolean.TRUE.equals(CURRENT.get()) ? animate(playerAnimation,actor) : playerAnimation;
    }
    public static Object animate(Object playerAnimation, Entity actor) {
        if (playerAnimation==null || !Supremacy.active(actor)) return playerAnimation;
        return PlayerAnimator.wrap(playerAnimation);
    }

    /** PlayerAnimator is optional. SlashBlade supplies a private VMD clone and
     * TaCZ a fresh keyframe player, safe to wrap without touching other layers. */
    private static final class PlayerAnimator {
        private static Constructor<?> layer, speed;
        private static Method animation, modifier;
        private static boolean unavailable;
        static Object wrap(Object playback) {
            if (unavailable) return playback;
            try {
                if (layer==null) {
                    String api="dev.kosmx.playerAnim.api.layered.";
                    var type=Class.forName(api+"ModifierLayer");
                    animation=type.getMethod("setAnimation",Class.forName(api+"IAnimation"));
                    modifier=type.getMethod("addModifierBefore",Class.forName(api+"modifier.AbstractModifier"));
                    speed=Class.forName(api+"modifier.SpeedModifier").getConstructor(float.class);
                    layer=type.getConstructor();
                }
                var instance=layer.newInstance();
                animation.invoke(instance,playback);
                modifier.invoke(instance,speed.newInstance((float)SkillTuning.ATTACK_FAST/SkillTuning.ATTACK_NORMAL));
                return instance;
            } catch (ReflectiveOperationException | LinkageError ex) {
                unavailable=true;
                com.mojang.logging.LogUtils.getLogger().warn("[FoodHealing] Native animation retained: {}",ex.toString());
                return playback;
            }
        }
    }
}
