package com.leva.foodhealing.compat.turrets;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLLoader;

/** Read-only evidence captured at the existing native shot boundary, never persisted. */
public final class RagnarokMagicShot {
    private RagnarokMagicShot() { }

    public static boolean marked(Projectile bullet, ItemStack gun) {
        if (!Exact.VALUE || !bullet.getPersistentData().getBoolean("apotheosis_modern_ragnarok:is_magical_shot")) return false;
        try {
            // Use the original affix registry, rather than trusting item NBT or a display name.
            Class<?> type = Class.forName("mod.chloeprime.apotheosismodernragnarok.common.affix.content.MagicalShotAffix");
            return Boolean.TRUE.equals(type.getMethod("isMagicGun", ItemStack.class).invoke(null, gun));
        } catch (ReflectiveOperationException | LinkageError error) { return false; }
    }

    private static final class Exact {
        private static final boolean VALUE = resolve();
        private static boolean resolve() {
            if (FMLLoader.getLoadingModList() == null) return false;
            var mod = FMLLoader.getLoadingModList().getMods().stream().filter(m ->
                    m.getModId().equals("apotheosis_modern_ragnarok") && m.getVersion().toString().equals("8.0.0")).findFirst();
            if (mod.isEmpty() || !com.leva.foodhealing.compat.Tacz120Shape.artifact()) return false;
            try (var in = Files.newInputStream(mod.get().getOwningFile().getFile().getFilePath())) {
                var md = MessageDigest.getInstance("SHA-256"); byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1;) md.update(buffer, 0, n);
                return HexFormat.of().formatHex(md.digest()).equals("e3b193009b0f244406c2c6c1931eaf4287378d5aee33244aa7aa28a1169ef19c");
            } catch (Exception error) { return false; }
        }
    }
}
