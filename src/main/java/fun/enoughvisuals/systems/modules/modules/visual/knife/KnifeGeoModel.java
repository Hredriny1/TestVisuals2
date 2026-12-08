package fun.enoughvisuals.systems.modules.modules.visual.knife;

import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Geo model for knife (GeckoLib 4.8 signature).
 */
public class KnifeGeoModel extends GeoModel<KnifeAnimatable> {
    private static final String MOD = "enoughvisuals";
    private String knifeId = "butterfly";

    public void setKnifeId(String id) {
        this.knifeId = id;
    }

    @Override
    public Identifier getModelResource(KnifeAnimatable animatable) {
        return Identifier.of(MOD, "geckolib/models/knife/" + knifeId + ".geo.json");
    }

    @Override
    public Identifier getTextureResource(KnifeAnimatable animatable, GeoRenderer<KnifeAnimatable> renderer) {
        return Identifier.of(MOD, "textures/item/" + knifeId + ".png");
    }

    @Override
    public Identifier getAnimationResource(KnifeAnimatable animatable) {
        return Identifier.of(MOD, "geckolib/animations/knife/" + knifeId + ".animation.json");
    }
}
