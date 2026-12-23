package com.leva.foodhealing.compat;

import net.minecraftforge.fml.loading.FMLLoader;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Loader-only gate: no Minecraft or optional-mod classes are resolved here. */
public final class InvaderArtifactGate {
    public static final String L2_EXACT = "l2hostility:2.5.19:168665D887B34C5BD79311F0F302531CBED3F1954C43D59C23FF8564DC16C65B";
    private InvaderArtifactGate() { }
    public static boolean trial() { return Trial.VALUE; }
    public static boolean tacz() { return Tacz.VALUE; }
    public static String l2Identity() { return L2.VALUE; }
    private static boolean exact(String id, String version, String sha) {
        var info = FMLLoader.getLoadingModList().getMods().stream().filter(m -> m.getModId().equals(id)).findFirst();
        if (info.isEmpty() || !info.get().getVersion().toString().equals(version)) return false;
        try (var input = Files.newInputStream(info.get().getOwningFile().getFile().getFilePath())) {
            var digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            for (int n; (n = input.read(buffer)) != -1;) digest.update(buffer, 0, n);
            return HexFormat.of().withUpperCase().formatHex(digest.digest()).equals(sha);
        } catch (Exception unavailable) { return false; }
    }
    private static final class Trial {
        private static final boolean VALUE = exact("the_trial_monolith", "1.4.9",
                "5EFE4C068F24E611C215A0A20FE9698D5C5F7EFC1476C8E5CEAEA78B8CE1A0AD");
    }
    private static final class Tacz {
        private static final boolean VALUE = exact("tacz", "1.1.7-hotfix2",
                "FC5F1DAB09AFD5399604DB0F60845D41D46CF015C158CBC12E7EF716CF6BDB46")
                || exact("tacz", "1.1.8",
                "34FD14C5B88B09F95B4F6759939370710D73352A6C910B3067E6F2C281043FEF")
                || Tacz120Shape.artifact();
    }
    private static final class L2 {
        private static final String VALUE = resolve();
        private static String resolve() {
            if (FMLLoader.getLoadingModList().getMods().stream().noneMatch(m -> m.getModId().equals("l2hostility"))) return "absent";
            return exact("l2hostility", "2.5.19", "168665D887B34C5BD79311F0F302531CBED3F1954C43D59C23FF8564DC16C65B")
                    && exact("l2library", "2.5.3", "C36A9C5C93B6114C15AEA11D084600A8ED230F179F1B70D6222633A50F77FC18")
                    && exact("l2complements", "2.6.1", "2AAE9D5FC4286F2952939F9EDDA636AD85D6A9451C960D1C2ECE6732B8862E43")
                    && exact("curios", "5.12.0+1.20.1", "E2EDACD8DD16FB4172B517A2FA1B642DFFF45B6E94712E468ED5B8F7D673AA03")
                    && exact("patchouli", "1.20.1-84-FORGE", "E883F33AE0E5EB128B36E145072027E620E9992E24809DC07BF4E7AC195B9519")
                    && FMLLoader.getLoadingModList().getMods().stream().anyMatch(m -> m.getModId().equals("l2damagetracker") && m.getVersion().toString().equals("0.4.4"))
                    ? L2_EXACT : "unsupported";
        }
    }
}
