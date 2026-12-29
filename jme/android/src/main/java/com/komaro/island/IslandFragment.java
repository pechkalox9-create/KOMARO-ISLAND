package com.komaro.island;

import android.os.Bundle;
import com.jme3.app.AndroidHarnessFragment;
import com.jme3.app.LegacyApplication;
import com.komaro.island.game.IslandApplication;

public final class IslandFragment extends AndroidHarnessFragment {
    private final IslandApplication game;
    public IslandFragment(IslandApplication game) { this.game=game; }
    @Override public void onCreate(Bundle state) {
        finishOnAppStop=false;
        super.onCreate(state);
    }
    @Override protected LegacyApplication createApplication() {
        return game;
    }
}
