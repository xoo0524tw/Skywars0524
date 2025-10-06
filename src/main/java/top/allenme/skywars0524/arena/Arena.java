package top.allenme.skywars0524.arena;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Arena {
    private String name;
    private String world;
    private int minPlayers;
    private int maxPlayers;
    private int teamSize;
    private int voidKillY;  // 新增：虛空死亡高度
    private List<Location> spawns;
    private List<Location> normalChests;
    private List<Location> rareChests;
    private ArenaState state;

    public Arena(String name) {
        this.name = name;
        this.spawns = new ArrayList<>();
        this.normalChests = new ArrayList<>();
        this.rareChests = new ArrayList<>();
        this.state = ArenaState.WAITING;
        this.voidKillY = 0;  // 默認為 Y=0
    }

    public void save(File file) {
        FileConfiguration config = new YamlConfiguration();
        config.set("name", name);
        config.set("world", world);
        config.set("min_players", minPlayers);
        config.set("max_players", maxPlayers);
        config.set("team_size", teamSize);
        config.set("void_kill_y", voidKillY);  // 保存虛空死亡高度

        List<String> spawnStrings = new ArrayList<>();
        for (Location loc : spawns) {
            spawnStrings.add(String.format("%.2f,%.2f,%.2f,%.2f,%.2f",
                    loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch()));
        }
        config.set("spawns", spawnStrings);

        List<String> normalChestStrings = new ArrayList<>();
        for (Location loc : normalChests) {
            normalChestStrings.add(String.format("%.2f,%.2f,%.2f",
                    loc.getX(), loc.getY(), loc.getZ()));
        }
        config.set("chests.normal", normalChestStrings);

        List<String> rareChestStrings = new ArrayList<>();
        for (Location loc : rareChests) {
            rareChestStrings.add(String.format("%.2f,%.2f,%.2f",
                    loc.getX(), loc.getY(), loc.getZ()));
        }
        config.set("chests.rare", rareChestStrings);

        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static Arena load(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        Arena arena = new Arena(config.getString("name"));

        arena.world = config.getString("world");
        arena.minPlayers = config.getInt("min_players");
        arena.maxPlayers = config.getInt("max_players");
        arena.teamSize = config.getInt("team_size");
        arena.voidKillY = config.getInt("void_kill_y", 0);

        if (arena.minPlayers == 0) arena.minPlayers = 2;
        if (arena.maxPlayers == 0) arena.maxPlayers = 12;
        if (arena.teamSize == 0) arena.teamSize = 1;

        // **關鍵修改：獲取競技場世界，如果世界不存在則不載入位置**
        World arenaWorld = Bukkit.getWorld(arena.world);
        if (arenaWorld == null) {
            Bukkit.getLogger().warning("§c競技場 " + arena.name + " 的世界 " + arena.world + " 不存在!");
            Bukkit.getLogger().warning("§c請先載入世界或使用 /arena reload 重新載入競技場");
            return arena;
        }

        // 載入 spawn 點（使用競技場世界）
        List<String> spawnStrings = config.getStringList("spawns");
        for (String spawnStr : spawnStrings) {
            String[] parts = spawnStr.split(",");
            if (parts.length >= 3) {
                double x = Double.parseDouble(parts[0]);
                double y = Double.parseDouble(parts[1]);
                double z = Double.parseDouble(parts[2]);
                float yaw = parts.length > 3 ? Float.parseFloat(parts[3]) : 0;
                float pitch = parts.length > 4 ? Float.parseFloat(parts[4]) : 0;

                // **使用競技場世界創建 Location**
                arena.spawns.add(new Location(arenaWorld, x, y, z, yaw, pitch));
            }
        }

        // 載入普通箱子（使用競技場世界）
        List<String> normalChestStrings = config.getStringList("chests.normal");
        for (String chestStr : normalChestStrings) {
            String[] parts = chestStr.split(",");
            if (parts.length >= 3) {
                double x = Double.parseDouble(parts[0]);
                double y = Double.parseDouble(parts[1]);
                double z = Double.parseDouble(parts[2]);

                // **使用競技場世界創建 Location**
                arena.normalChests.add(new Location(arenaWorld, x, y, z));
            }
        }

        // 載入稀有箱子（使用競技場世界）
        List<String> rareChestStrings = config.getStringList("chests.rare");
        for (String chestStr : rareChestStrings) {
            String[] parts = chestStr.split(",");
            if (parts.length >= 3) {
                double x = Double.parseDouble(parts[0]);
                double y = Double.parseDouble(parts[1]);
                double z = Double.parseDouble(parts[2]);

                // **使用競技場世界創建 Location**
                arena.rareChests.add(new Location(arenaWorld, x, y, z));
            }
        }

        Bukkit.getLogger().info("§a已載入競技場: " + arena.name + " (世界: " + arena.world + ")");
        Bukkit.getLogger().info("§a  生成點: " + arena.spawns.size() + " | 普通箱: " + arena.normalChests.size() + " | 稀有箱: " + arena.rareChests.size());

        return arena;
    }

    // Getters and Setters
    public String getName() { return name; }
    public String getWorld() { return world; }
    public void setWorld(String world) { this.world = world; }
    public int getMinPlayers() { return minPlayers; }
    public void setMinPlayers(int minPlayers) { this.minPlayers = minPlayers; }
    public int getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(int maxPlayers) { this.maxPlayers = maxPlayers; }
    public int getTeamSize() { return teamSize; }
    public void setTeamSize(int teamSize) { this.teamSize = teamSize; }
    public int getVoidKillY() { return voidKillY; }
    public void setVoidKillY(int voidKillY) { this.voidKillY = voidKillY; }
    public List<Location> getSpawns() { return spawns; }
    public List<Location> getNormalChests() { return normalChests; }
    public List<Location> getRareChests() { return rareChests; }
    public ArenaState getState() { return state; }
    public void setState(ArenaState state) { this.state = state; }
}
