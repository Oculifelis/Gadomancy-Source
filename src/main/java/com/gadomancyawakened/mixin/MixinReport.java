package com.gadomancyawakened.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * A hook that finds nothing to hold on to is skipped, and this says so in the log. The one feature it belongs to is off
 * and the game goes on. Hooks from MixinExtras go in later than this looks, so they are not judged here.
 */
public final class MixinReport implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("gadomancyawakened");
    private static final String HOOKS = "Lorg/spongepowered/asm/mixin/injection/";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        for (MethodNode hook : mixinInfo.getClassNode(0).methods) {
            if (isHook(hook) && !isCalled(targetClass, hook.name)) {
                LOG.warn("{} could not change {}, so that feature is off", mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1), targetClassName);
            }
        }
    }

    private static boolean isHook(MethodNode method) {
        if (method.visibleAnnotations != null) {
            for (AnnotationNode mark : method.visibleAnnotations) {
                if (mark.desc.startsWith(HOOKS)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isCalled(ClassNode target, String hook) {
        for (MethodNode method : target.methods) {
            for (var step : method.instructions) {
                // Merged hooks are renamed, but the old name stays at the end.
                if (step instanceof MethodInsnNode call && call.name.endsWith(hook)) {
                    return true;
                }
            }
        }
        return false;
    }
}
