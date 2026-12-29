package com.komaro.island;

import android.os.Bundle;
import com.jme3.app.AndroidHarnessFragment;
import com.jme3.app.LegacyApplication;
import com.komaro.island.game.IslandApplication;

public final class IslandFragment extends AndroidHarnessFragment {
    private IslandApplication game;
    public IslandFragment() { }
    public IslandApplication getGame() { return game; }
    @Override public void onCreate(Bundle state) {
        finishOnAppStop=false;
        super.onCreate(state);
    }
    @Override protected LegacyApplication createApplication() {
        game = new IslandApplication();
        return game;
    }
}
