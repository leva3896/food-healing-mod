package com.leva.foodhealing.mixin.hyperlink;
import com.leva.foodhealing.compat.hyperlink.FumetsuAdapter;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.syncher.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import com.leva.foodhealing.compat.hyperlink.FumetsuDataAccess;

@Mixin(value=SynchedEntityData.class,remap=false,priority=600)
public abstract class FumetsuDataMixin implements FumetsuDataAccess {
    @Shadow protected abstract <T> SynchedEntityData.DataItem<T> m_135379_(EntityDataAccessor<T> key);
    @Override public Object foodhealing$fumetsuRawValue(Object key) {
        return key instanceof EntityDataAccessor<?> accessor ? m_135379_(accessor).getValue() : null;
    }
    @WrapMethod(method="m_276349_(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V")
    private void foodhealing$fumetsuData(EntityDataAccessor<?> key,Object value,boolean dirty,Operation<Void> original) {
        try(var access=FumetsuAdapter.dataWrite(this,key,value)) { original.call(key,value,dirty); }
    }
}
