package com.leva.foodhealing.guard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.eventbus.api.Event;

/** Notification after Forge's final positive block decision, once per native attack. */
public final class GuardSuccess extends Event {
    public final ServerPlayer player;
    public final DamageSource source;
    public final GuardWindow.Result result;
    public final float blockedDamage;

    public GuardSuccess(ServerPlayer player, DamageSource source, GuardWindow.Result result, float blockedDamage) {
        this.player = player;
        this.source = source;
        this.result = result;
        this.blockedDamage = blockedDamage;
    }
}

