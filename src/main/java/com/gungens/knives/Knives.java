package com.gungens.knives;

import com.gungens.knives.libs.SetupAnnotations;
import org.bukkit.plugin.java.JavaPlugin;

public final class Knives extends JavaPlugin {

    @Override
    public void onEnable() {
        new SetupAnnotations(this,
                "com.gungens.knives.commands",
                "com.gungens.knives.listeners"
        );

    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
