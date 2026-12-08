package fun.enoughvisuals.systems.modules.modules.visual.knife;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animatable.processing.AnimationController;
import software.bernie.geckolib.animatable.processing.AnimationTest;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Singleton animatable for the current knife model.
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
        controllers.add(new AnimationController<KnifeAnimatable>("main", 4, this::handle));
    }

    private PlayState handle(AnimationTest<KnifeAnimatable> test) {
        return test.setAndContinue(this.currentAnimation);
    }

    @Override
    public double getTick(Object object) {
        return RenderUtil.getCurrentTick();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
