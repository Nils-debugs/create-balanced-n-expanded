package andesite.fixes;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** A fix that no longer fits after a mod update must not stop the server, but it must not fail silently either. */
public final class FixPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LogUtils.getLogger();

    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        String fix = mixin.substring(mixin.lastIndexOf('.') + 1);
        for (MethodNode method : node.methods)
            for (AbstractInsnNode i : method.instructions)
                if (i instanceof MethodInsnNode call && call.name.contains("andesite_fixes$")) {
                    LOG.info("{} is active in {}", fix, target);
                    return;
                }
        LOG.error("{} does not fit the installed version of {} any more. The bug behind it may be back, see the Andesite Fixes readme.", fix, target);
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
