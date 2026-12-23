package com.leva.foodhealing.compat;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import com.leva.foodhealing.compat.turrets.TurretShape;

/** Exact 1.2.0-hotfix boundaries. No game or optional class loading during selection. */
public final class Tacz120Shape {
    public static final String SHOT = "lambda$shootOnce$2(ZLcom/tacz/guns/resource/modifier/AttachmentCacheProperty;ILcom/tacz/guns/resource/pojo/data/gun/GunData;Lcom/tacz/guns/resource/pojo/data/gun/BulletData;Lcom/tacz/guns/api/entity/IGunOperator;FFFIZ)Ljava/lang/Boolean;";
    private Tacz120Shape() { }
    public static boolean artifact() { return Exact.VALUE; }
    private static final class Exact {
        private static final boolean VALUE = resolve();
        private static boolean resolve() {
            var mod = FMLLoader.getLoadingModList().getMods().stream()
                    .filter(m -> m.getModId().equals("tacz") && m.getVersion().toString().equals("1.2.0-hotfix")).findFirst();
            if (mod.isEmpty()) return false;
            try (var in = Files.newInputStream(mod.get().getOwningFile().getFile().getFilePath())) {
                var md = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1;) md.update(buffer, 0, n);
                return HexFormat.of().formatHex(md.digest()).equals("6b26506e73cfbc8ad56c39d4da09b9463dfa7e23b8b13389b80354e526548f5d");
            } catch (Exception error) { return false; }
        }
    }
    public static void before(ClassNode node, String mixin) {
        Map<String, String> expected;
        if (mixin.endsWith("TaczScript120Mixin")) expected = Map.of(
                SHOT, "71282b1fdeb812d3149bdc51bf163c2ddc00e2c0c30b71f906ae992367fa73bc",
                "handleShootHeat()V", "c3ce4d5e00ae53c039c97feb675616dc9e3a125a101c6a87feca60cdeb0f83b0");
        else if (mixin.endsWith("TaczShoot118Mixin")) expected = Map.of(
                "shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;JFZ)Lcom/tacz/guns/api/entity/ShootResult;", "2271223ccfeee5c115b7f715de533e306e245450f76561a5f3e2c7404974f148");
        else if (mixin.endsWith("ClientTaczBoltMixin")) expected = Map.of(
                "lambda$bolt$0(Lcom/tacz/guns/resource/pojo/data/gun/GunData;Lcom/tacz/guns/api/item/IGun;Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/client/resource/GunDisplayInstance;)V", "6aa186dbc7ef844eab5c0a4009583142d8ceb30e3ef96b1f408e7a29912d4555",
                "tickAutoBolt()V", "83bdc734db4216bd98bf89e437fe40089b3edcd490f2bc68fffcb83eca8cef9e");
        else if (mixin.endsWith("TaczBoltMixin")) expected = Map.of(
                "lambda$bolt$0(Lcom/tacz/guns/api/item/gun/AbstractGunItem;Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/index/CommonGunIndex;)V", "772659a23183b60c6ad000907847d36ccc1fae3cac2b39c369a4ff7d0886abd3",
                "lambda$tickBolt$1(Lcom/tacz/guns/api/item/gun/AbstractGunItem;Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/index/CommonGunIndex;)Ljava/lang/Boolean;", "b2786996ddc9458612487f87088bc73f18d3ce5476d6c5f6bc6e6017e45099c0");
        else return; // Invader has its existing independent atomic structural check.
        for (var entry : expected.entrySet()) {
            var methods = node.methods.stream().filter(m -> (m.name + m.desc).equals(entry.getKey())).toList();
            String actual = methods.size() == 1 ? TurretShape.fingerprint(methods.get(0)) : "missing-or-ambiguous";
            // Exact production Trial BEFORE/AFTER + No-Sugar AFTER decoration of
            // the native alive check. All external calls remain in their original order.
            boolean runtimeShot = mixin.endsWith("TaczScript120Mixin") && entry.getKey().equals(SHOT)
                    && (actual.equals("ea8098828e05c516944728670a56998bf4f5b226ad48c66fb1d5e4dc162dafca") // Trial Monolith alone decorates the alive check.
                    || actual.equals("b4e0027fd52cefe2a31d3e5e23efcc67663564b09f32b9352bb5944a048fb4b5"));
            if (!actual.equals(entry.getValue()) && !runtimeShot) throw new IllegalStateException("Unknown TaCZ120 shape " + node.name + " " + entry.getKey() + " " + actual);
        }
    }
}
