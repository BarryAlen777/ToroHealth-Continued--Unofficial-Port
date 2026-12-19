package net.kairost.torohealth;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

@Mod(ToroHealth.ID)
public final class ToroHealth {
    public static final String ID = "torohealth";

    public ToroHealth() {
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> ClientHooks::initialize);
    }
}
