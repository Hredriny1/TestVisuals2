package fun.enoughvisuals.systems.modules.modules.visual.knife;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Minimal animatable for GeckoLib 4.8.
 * Controllers are registered via the manager if available.
 */
public final class KnifeAnimatable implements GeoAnimatable {
    public static final KnifeAnimatable INSTANCE = new KnifeAnimatable();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private String currentAnim = "idle";
    private boolean looping = true;

    private KnifeAnimatable() {}

    public void setAnimation(String name, boolean loop) {
        this.currentAnim = name;
        this.looping = loop;
    }

    public String getCurrentAnim() {
        return currentAnim;
    }

    public boolean isLooping() {
        return looping;
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar controllers) {
        // Controllers registered if the package exists; otherwise silent
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public double getTick(Object object) {
        return 0;
    }
}
