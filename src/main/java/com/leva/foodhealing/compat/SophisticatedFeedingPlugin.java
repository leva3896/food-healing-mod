package com.leva.foodhealing.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import java.util.List;
import java.util.Set;

public final class SophisticatedFeedingPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) { return SophisticatedFeedingGate.exact(); }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { SophisticatedFeedingGate.verifyShape(node); }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) { }
    @Override public void onLoad(String name) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
}
