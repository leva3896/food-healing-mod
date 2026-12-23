package com.leva.foodhealing.compat;

import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Exact optional archives only. No optional gameplay classes are linked here. */
public final class SophisticatedFeedingGate {
    public static final String TARGET = "net/p3pp3rf1y/sophisticatedcore/upgrades/feeding/FeedingUpgradeWrapper";
    public static final String PLAYER_LEVEL = "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;)Z";
    public static final String STACK = "(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/entity/player/Player;Ljava/lang/Integer;Lnet/minecraft/world/item/ItemStack;Lnet/p3pp3rf1y/sophisticatedcore/inventory/ITrackedContentsItemHandler;)Z";
    private SophisticatedFeedingGate() { }
    private static final class Identity {
        static final boolean EXACT = archive("sophisticatedbackpacks", "3.24.43.1776",
                "C4921F8A2C164526F1F47ACBE29E372962AD66747A0769F16220C146275615E3")
                && archive("sophisticatedcore", "1.3.37.1868",
                "91E3634EE6E6D46D21EC19BF1A8CACC857451DDEA70DAAAD607C65D6316A4B62");
    }
    public static boolean exact() { return Identity.EXACT; }
    private static boolean archive(String id, String version, String hash) {
        var mod = FMLLoader.getLoadingModList().getMods().stream().filter(m -> m.getModId().equals(id)).findFirst();
        if (mod.isEmpty() || !version.equals(mod.get().getVersion().toString())) return false;
        try (var in = Files.newInputStream(mod.get().getOwningFile().getFile().getFilePath())) {
            var digest = MessageDigest.getInstance("SHA-256"); byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1;) digest.update(buffer, 0, n);
            return hash.equals(HexFormat.of().withUpperCase().formatHex(digest.digest()));
        } catch (Exception unavailable) { return false; }
    }
    private static MethodNode method(ClassNode node, String name, String desc) {
        var matches = node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).toList();
        if (matches.size() != 1) throw new IllegalStateException("Unsupported Sophisticated feeding descriptor: " + name);
        return matches.get(0);
    }
    private static void call(MethodNode method, String owner, String name, String desc, int expected) {
        int count = 0;
        for (var insn : method.instructions) if (insn instanceof MethodInsnNode c
                && c.owner.equals(owner) && c.name.equals(name) && c.desc.equals(desc)) count++;
        if (count != expected) throw new IllegalStateException("Unsupported Sophisticated feeding callsite: " + name);
    }
    public static void verifyShape(ClassNode node) {
        if (!TARGET.equals(node.name)) throw new IllegalStateException("Unexpected feeding target");
        var feed = method(node, "feedPlayerAndGetHungry", PLAYER_LEVEL);
        var code = new java.util.ArrayList<AbstractInsnNode>();
        for (var insn : feed.instructions) if (insn.getOpcode() >= 0) code.add(insn);
        int[] prefix = {Opcodes.BIPUSH, Opcodes.ALOAD, Opcodes.INVOKEVIRTUAL, Opcodes.INVOKEVIRTUAL,
                Opcodes.ISUB, Opcodes.ISTORE, Opcodes.ILOAD, Opcodes.IFNE, Opcodes.ICONST_0, Opcodes.IRETURN};
        if (code.size() < prefix.length || !(((IntInsnNode) code.get(0)).operand == 20))
            throw new IllegalStateException("Unsupported feeding deficit calculation");
        for (int i = 0; i < prefix.length; i++) if (code.get(i).getOpcode() != prefix[i])
            throw new IllegalStateException("Unsupported feeding early return");
        if (((VarInsnNode) code.get(5)).var != 3 || ((VarInsnNode) code.get(6)).var != 3)
            throw new IllegalStateException("Unsupported feeding deficit local");
        call(feed, TARGET, "tryFeedingFoodFromStorage", "(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/entity/player/Player;)Z", 1);
        var consume = method(node, "tryFeedingStack", STACK);
        call(consume, "net/minecraft/world/item/ItemStack", "m_41774_", "(I)V", 1);
        call(consume, "net/minecraft/world/item/Item", "m_5922_", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", 1);
        call(consume, "net/minecraftforge/event/ForgeEventFactory", "onItemUseFinish", "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;", 1);
        call(consume, "net/minecraft/core/NonNullList", "set", "(ILjava/lang/Object;)Ljava/lang/Object;", 3);
        var iterate = method(node, "lambda$tryFeedingFoodFromStorage$2", "(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/entity/player/Player;Lnet/p3pp3rf1y/sophisticatedcore/inventory/ITrackedContentsItemHandler;Ljava/lang/Integer;Lnet/minecraft/world/item/ItemStack;)Ljava/lang/Boolean;");
        call(iterate, TARGET, "tryFeedingStack", STACK, 1);
        method(node, "shouldFeedImmediatelyWhenHurt", "()Z");
    }
}
