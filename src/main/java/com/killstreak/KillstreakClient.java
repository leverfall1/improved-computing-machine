package com.killstreak;

import com.killstreak.config.KillstreakConfig;
import com.killstreak.hud.KillstreakHud;
import com.killstreak.tracker.KillTracker;
import net.fabricmc.api.ClientModInitializer;

public class KillstreakClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KillstreakConfig.load();
        KillstreakHud.register();
        KillTracker.register();
    }
}
