package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard;

import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.WildcardManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.AggressionController;

public class PassiveAggressiveSwap extends Wildcard {
    @Override
    public Wildcards getType() {
        return Wildcards.PASSIVE_AGGRESSIVE_SWAP;
    }

    @Override
    public void activate() {
        AggressionController.reset();
        super.activate();
    }

    @Override
    public void tick() {
        AggressionController.tick();
    }

    @Override
    public void deactivate() {
        super.deactivate();
        AggressionController.reset();
    }

    public static boolean isEnabled() {
        return LifeSeries.isLogicalSide() && WildcardManager.isActiveWildcard(Wildcards.PASSIVE_AGGRESSIVE_SWAP);
    }
}
