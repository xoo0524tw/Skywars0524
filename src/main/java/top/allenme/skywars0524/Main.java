package top.allenme.skywars0524;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import top.allenme.skywars0524.arena.*;
import top.allenme.skywars0524.command.*;
import top.allenme.skywars0524.event.*;
import top.allenme.skywars0524.game.*;
import top.allenme.skywars0524.lobby.*;
import top.allenme.skywars0524.utils.*;

public class Main extends JavaPlugin {
    private static Main instance;
    private ConfigManager configManager;
    private LobbyManager lobbyManager;
    private ArenaManager arenaManager;
    private GameManager gameManager;
    private WorldManager worldManager;
    private ProtectionManager protectionManager;
    private int originalSpawnRadius;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        configManager = new ConfigManager(this);

        originalSpawnRadius = Bukkit.getSpawnRadius();
        Bukkit.setSpawnRadius(0); //禁用Spawn保護

        protectionManager = new ProtectionManager(this);
        worldManager = new WorldManager(this);
        lobbyManager = new LobbyManager(this);
        arenaManager = new ArenaManager(this);
        gameManager = new GameManager(this);

        getCommand("sw").setExecutor(new SwCommand(this));
        getCommand("arena").setExecutor(new ArenaCommand(this));

        getServer().getPluginManager().registerEvents(new GameEventListener(this), this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);

        getLogger().info("Skywars0524 插件已啟用!");
    }

    @Override
    public void onDisable() {
        if (arenaManager != null) {
            arenaManager.saveAll();
        }
        Bukkit.setSpawnRadius(originalSpawnRadius); //恢復Spawn保護
        getLogger().info("Skywars0524 插件已關閉!");
    }

    public static Main getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LobbyManager getLobbyManager() {
        return lobbyManager;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public WorldManager getWorldManager() {
        return worldManager;
    }

    public ProtectionManager getProtectionManager() {
        return protectionManager;
    }
}
