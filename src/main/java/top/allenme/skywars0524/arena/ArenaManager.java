package top.allenme.skywars0524.arena;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import top.allenme.skywars0524.Main;

import java.io.File;
import java.util.*;

public class ArenaManager {
    private final Main plugin;
    private final Map<String, Arena> arenas;
    private final File arenasFolder;

    public ArenaManager(Main plugin) {
        this.plugin = plugin;
        this.arenas = new HashMap<>();
        this.arenasFolder = new File(plugin.getDataFolder(), "arenas");

        if (!arenasFolder.exists()) {
            arenasFolder.mkdirs();
        }

        // 啟動時載入所有競技場
        loadAll();
    }

    /**
     * 載入所有競技場（唯一的載入方法）
     */
    public void loadAll() {
        if (!arenasFolder.exists()) {
            arenasFolder.mkdirs();
            return;
        }

        File[] arenaFolders = arenasFolder.listFiles(File::isDirectory);
        if (arenaFolders == null) return;

        plugin.getLogger().info("§6========================================");
        plugin.getLogger().info("§6開始載入競技場...");
        plugin.getLogger().info("§6========================================");

        for (File folder : arenaFolders) {
            String arenaName = folder.getName();
            File configFile = new File(folder, arenaName + ".yml");

            if (configFile.exists()) {
                try {
                    // 先讀取配置獲取世界名稱
                    FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);
                    String worldName = config.getString("world");

                    if (worldName == null) {
                        plugin.getLogger().severe("§c競技場 " + arenaName + " 配置錯誤: 缺少世界名稱");
                        continue;
                    }

                    // 檢查世界是否已載入
                    World world = Bukkit.getWorld(worldName);
                    if (world == null) {
                        plugin.getLogger().warning("§c競技場 " + arenaName + " 的世界 " + worldName + " 未載入");
                        plugin.getLogger().info("§6正在嘗試載入世界...");

                        // 嘗試從 ZIP 解壓並載入
                        File zipFile = new File(folder, arenaName + ".zip");
                        if (zipFile.exists()) {
                            File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
                            if (!worldFolder.exists()) {
                                plugin.getLogger().info("§6首次載入，正在解壓縮地圖: " + arenaName);
                                plugin.getWorldManager().unzipWorld(zipFile, worldName);
                            }
                        }

                        world = plugin.getWorldManager().loadWorld(worldName);

                        if (world == null) {
                            plugin.getLogger().severe("§c無法載入世界 " + worldName + "，跳過競技場 " + arenaName);
                            continue;
                        }
                    }

                    // 載入競技場配置
                    Arena arena = Arena.load(configFile);
                    arenas.put(arenaName, arena);

                    plugin.getLogger().info("§a✓ 已載入競技場: " + arenaName);

                } catch (Exception e) {
                    plugin.getLogger().severe("§c載入競技場 " + arenaName + " 時發生錯誤:");
                    e.printStackTrace();
                }
            }
        }

        plugin.getLogger().info("§6========================================");
        plugin.getLogger().info("§a共載入 " + arenas.size() + " 個競技場");
        plugin.getLogger().info("§6========================================");
    }

    public void createArena(String name, String worldName) {
        Arena arena = new Arena(name);
        arena.setWorld(worldName);
        arena.setMinPlayers(2);
        arena.setMaxPlayers(12);
        arena.setTeamSize(1);
        arena.setVoidKillY(0);

        File arenaFolder = new File(arenasFolder, name);
        if (!arenaFolder.exists()) {
            arenaFolder.mkdirs();
        }

        File configFile = new File(arenaFolder, name + ".yml");
        arena.save(configFile);
        arenas.put(name, arena);
    }

    public void deleteArena(String name) {
        arenas.remove(name);
        File arenaFolder = new File(arenasFolder, name);
        deleteFolder(arenaFolder);
    }

    private void deleteFolder(File folder) {
        if (folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteFolder(file);
                    } else {
                        file.delete();
                    }
                }
            }
            folder.delete();
        }
    }

    public void saveAll() {
        for (Arena arena : arenas.values()) {
            File arenaFolder = new File(arenasFolder, arena.getName());
            File configFile = new File(arenaFolder, arena.getName() + ".yml");
            arena.save(configFile);
        }
    }

    public Arena getArena(String name) {
        return arenas.get(name);
    }

    public Map<String, Arena> getAllArenas() {
        return arenas;
    }

    public Arena getRandomAvailableArena() {
        List<Arena> availableArenas = new ArrayList<>();

        for (Arena arena : arenas.values()) {
            if (arena.getState() == ArenaState.WAITING) {
                // 檢查是否有足夠的配置
                if (arena.getSpawns().size() >= arena.getMinPlayers() &&
                        arena.getNormalChests().size() > 0) {
                    availableArenas.add(arena);
                }
            }
        }

        if (availableArenas.isEmpty()) {
            return null;
        }

        Random random = new Random();
        return availableArenas.get(random.nextInt(availableArenas.size()));
    }
}
