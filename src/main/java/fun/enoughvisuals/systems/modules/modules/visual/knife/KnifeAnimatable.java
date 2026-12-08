package fun.enoughvisuals.systems.modules.modules.visual.knife;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Singleton animatable for the current knife model (GeckoLib 4.8).
 */
public final class KnifeAnimatable implements GeoAnimatable {
    public static final KnifeAnimatable INSTANCE = new KnifeAnimatable();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private RawAnimation currentAnimation = RawAnimation.begin().thenLoop("idle");

    private KnifeAnimatable() {}

    public void setAnimation(String name, boolean loop) {
        if (loop) {
            this.currentAnimation = RawAnimation.begin().thenLoop(name);
        } else {
            this.currentAnimation = RawAnimation.begin().thenPlay(name);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::handle));
    }

    private PlayState handle(AnimationState<KnifeAnimatable> state) {
        return state.setAndContinue(this.currentAnimation);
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
