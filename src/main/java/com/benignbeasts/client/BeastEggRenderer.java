package com.benignbeasts.client;

import com.benignbeasts.block.BeastEggBlockEntity;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class BeastEggRenderer extends GeoBlockRenderer<BeastEggBlockEntity> {
    public BeastEggRenderer() {
        super(new BeastEggModel());
    }
}
