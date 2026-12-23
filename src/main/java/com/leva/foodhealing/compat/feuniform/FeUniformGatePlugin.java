package com.leva.foodhealing.compat.feuniform;

import java.util.List;
import java.util.Set;
import java.nio.file.Files;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public class FeUniformGatePlugin implements IMixinConfigPlugin {
    private Boolean active;
    private PatchContract.Profile profile;
    private String parentParserBefore;
    /** Reads early loader metadata without linking optional FE classes. */
    protected PatchContract.Profile readProfile() throws Exception {
        var version=FMLLoader.versionInfo(); var mods=FMLLoader.getLoadingModList();
        PatchContract.require(version!=null && mods!=null && FMLLoader.getDist()!=null,
                "loader metadata not initialized");
        if(!"CLIENT".equals(FMLLoader.getDist().name()) || !"1.20.1".equals(version.mcVersion()) || !PatchContract.supportsForge(version.forgeVersion()))
            return new PatchContract.Profile(FMLLoader.getDist().name(),version.mcVersion(),version.forgeVersion(),null,null);
        var fe=mods.getMods().stream().filter(m->"fantasy_ending".equals(m.getModId())).findFirst();
        if(fe.isEmpty()) return new PatchContract.Profile(FMLLoader.getDist().name(),version.mcVersion(),version.forgeVersion(),null,null);
        if(!"2.7.20".equals(fe.get().getVersion().toString()))return new PatchContract.Profile("CLIENT",version.mcVersion(),version.forgeVersion(),fe.get().getVersion().toString(),null);
        var file=fe.get().getOwningFile().getFile();
        var result=new PatchContract.Profile(FMLLoader.getDist().name(),version.mcVersion(),version.forgeVersion(),fe.get().getVersion().toString(),PatchContract.hash(file.getFilePath()));
        if(PatchContract.acceptsFe(result)) {
            ClassNode n=new ClassNode();new ClassReader(java.nio.file.Files.readAllBytes(file.findResource(PatchContract.FE+".class"))).accept(n,0);
            PatchContract.checkBridgeBefore(n);
            var ccl=mods.getMods().stream().filter(m->"codechickenlib".equals(m.getModId())).toList();
            PatchContract.require(ccl.size()<=1,"ambiguous selected CCL metadata");
            if(!ccl.isEmpty()) {
                var selected=ccl.get(0).getOwningFile().getFile();
                var path=selected.getFilePath();
                PatchContract.require(selected.getProvider()!=null && Files.isRegularFile(path)
                        && "file".equals(path.getFileSystem().provider().getScheme())
                        && PatchContract.MODS_FOLDER_PROVIDER.equals(selected.getProvider().getClass().getName()),
                        "CCL experimental profile requires selected top-level mods-folder artifact");
                String artifactHash=PatchContract.hash(path);
                PatchContract.require("4.4.0.516".equals(ccl.get(0).getVersion().toString())
                        && PatchContract.CCL_HASH.equals(artifactHash),"unreviewed CCL artifact");
                byte[] shader=Files.readAllBytes(selected.findResource(PatchContract.CC+".class"));
                byte[] uniform=Files.readAllBytes(selected.findResource(PatchContract.CC_UNIFORM+".class"));
                byte[] at=Files.readAllBytes(selected.findResource("META-INF/accesstransformer.cfg"));
                var identity=new PatchContract.CclIdentity(ccl.get(0).getVersion().toString(),artifactHash,
                        selected.getProvider().getClass().getName(),path.getFileSystem().provider().getScheme(),
                        PatchContract.hash(shader),PatchContract.hash(uniform),PatchContract.hash(at));
                result=new PatchContract.Profile(result.side(),result.mc(),result.forge(),result.fe(),result.hash(),identity);
                PatchContract.require(PatchContract.accepts(result),"unsupported exact CCL experimental profile");
                ClassNode cc=new ClassNode(),cu=new ClassNode();
                new ClassReader(shader).accept(cc,0);new ClassReader(uniform).accept(cu,0);
                PatchContract.checkCclClasses(cc,cu);
            }
        }
        return result;
    }
    public void onLoad(String pkg) { }
    public String getRefMapperConfig(){return null;}
    public synchronized boolean shouldApplyMixin(String target,String mixin) {
        if(active==null) {
            try {
                var p=readProfile();
                PatchContract.require(p!=null,"loader profile not initialized");
                if(PatchContract.acceptsFe(p))PatchContract.require(PatchContract.accepts(p),"unreviewed CCL profile");
                profile=p;active=PatchContract.accepts(p);
                System.getLogger("foodhealing.feuniform").log(System.Logger.Level.DEBUG,"FECP profile="+p+" active="+active);
            }
            catch(Exception e) { throw new IllegalStateException("FECP profile read/structure failure",e); }
        }
        return active;
    }
    public void acceptTargets(Set<String>a,Set<String>b) { }
    public List<String> getMixins(){return null;}
    public void preApply(String target,ClassNode n,String mixin,IMixinInfo info) {
        PatchContract.require(Boolean.TRUE.equals(active) && profile!=null,"active profile required before transformation");
        if(n.name.equals(PatchContract.PARENT)) {
            PatchContract.checkParentBefore(n,profile);
            parentParserBefore=PatchContract.parserFingerprint(n);
        }
        else if(n.name.equals(PatchContract.FE))PatchContract.checkBridgeBefore(n);
        else throw new IllegalStateException("FECP unexpected target "+n.name);
    }
    public void postApply(String target,ClassNode n,String mixin,IMixinInfo info) {
        PatchContract.require(Boolean.TRUE.equals(active) && profile!=null,"active profile required after transformation");
        if(n.name.equals(PatchContract.PARENT)) {
            PatchContract.checkParentAfter(n,profile);
            PatchContract.require(parentParserBefore!=null && parentParserBefore.equals(PatchContract.parserFingerprint(n)),"parent parser body changed");
            parentParserBefore=null;
        }
        else if(n.name.equals(PatchContract.FE))PatchContract.checkBridgeAfter(n);
        else throw new IllegalStateException("FECP unexpected target "+n.name);
    }
}
