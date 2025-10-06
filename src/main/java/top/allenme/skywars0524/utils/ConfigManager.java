package top.allenme.skywars0524.utils;

import org.bukkit.configuration.file.FileConfiguration;
import top.allenme.skywars0524.Main;

public class ConfigManager {
    private final Main plugin;
    private FileConfiguration config;

    public ConfigManager(Main plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
        setupDefaultConfig();
    }

    private void setupDefaultConfig() {
        config.addDefault("lobby.world", "world");
        config.addDefault("lobby.x", 0.0);
        config.addDefault("lobby.y", 64.0);
        config.addDefault("lobby.z", 0.0);
        config.addDefault("lobby.pitch", 0.0);
        config.addDefault("lobby.yaw", 0.0);
        config.options().copyDefaults(true);
        plugin.saveConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public FileConfiguration getConfig() {
        return config;
    }
}
