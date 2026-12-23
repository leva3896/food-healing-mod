package com.leva.foodhealing.mixin.hyperlink.terminal;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.Pseudo;
@Pseudo @Mixin(targets={"com.sakurafuld.hyperdaimc.content.hyper.fumetsu.FumetsuEntity","net.minecraft.world.entity.LivingEntity","net.minecraft.world.entity.Entity","net.minecraft.world.level.entity.PersistentEntitySectionManager$Callback","net.minecraft.world.level.entity.EntitySection","net.minecraft.server.level.ServerLevel$EntityCallbacks","net.minecraft.server.level.ServerLevel","net.minecraft.world.level.entity.EntityLookup","net.minecraft.server.level.ChunkMap"},remap=false,priority=500)
public abstract class FumetsuTerminalMarker {}
