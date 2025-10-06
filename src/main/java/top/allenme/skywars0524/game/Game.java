package top.allenme.skywars0524.game;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import top.allenme.skywars0524.Main;
import top.allenme.skywars0524.arena.Arena;
import top.allenme.skywars0524.arena.ArenaState;
import top.allenme.skywars0524.event.GamePreStartEvent;
import top.allenme.skywars0524.event.GameStartEvent;
import top.allenme.skywars0524.event.GameEndEvent;

import java.io.File;
import java.util.*;

public class Game {
    private final Main plugin;
    private final Arena arena;
    private final List<Player> players;
    private final List<Player> alivePlayers;
    private final Map<Player, Integer> playerSpawnIndex;
    private final boolean[] spawnOccupied;
    private int countdown;
    private BukkitRunnable countdownTask;
    private final Random random;
    private BukkitRunnable voidCheckTask;

    public Game(Main plugin, Arena arena) {
        this.plugin = plugin;
        this.arena = arena;
        this.players = new ArrayList<>();
        this.alivePlayers = new ArrayList<>();
        this.playerSpawnIndex = new HashMap<>();

        int arraySize = Math.max(arena.getMaxPlayers(), arena.getSpawns().size());
        this.spawnOccupied = new boolean[arraySize];

        this.countdown = 30;
        this.random = new Random();
    }

    public void addPlayer(Player player) {
        if (players.contains(player)) {
            plugin.getLogger().warning("§c玩家 " + player.getName() + " 已在競技場 " + arena.getName() + " 中!");
            return;
        }

        // 檢查世界是否已載入
        World arenaWorld = Bukkit.getWorld(arena.getWorld());
        if (arenaWorld == null) {
            player.sendMessage("§c競技場世界未載入! 請聯繫管理員");
            plugin.getLogger().severe("§c競技場 " + arena.getName() + " 的世界 " + arena.getWorld() + " 未載入!");
            return;
        }

        // 檢查是否有 spawn 點
        if (arena.getSpawns().isEmpty()) {
            player.sendMessage("§c競技場未設定生成點! 請聯繫管理員");
            plugin.getLogger().severe("§c競技場 " + arena.getName() + " 沒有設定生成點!");
            return;
        }

        // 尋找未占用的 spawn 點
        int spawnIndex = -1;
        for (int i = 0; i < spawnOccupied.length && i < arena.getSpawns().size(); i++) {
            if (!spawnOccupied[i]) {
                spawnIndex = i;
                spawnOccupied[i] = true;
                break;
            }
        }

        if (spawnIndex == -1) {
            player.sendMessage("§c競技場已滿或無可用生成點!");
            plugin.getLogger().severe("§c競技場 " + arena.getName() + " 無可用 spawn 點!");
            plugin.getLogger().severe("§c當前玩家數: " + players.size() + " / spawn 數: " + arena.getSpawns().size());
            return;
        }

        if (spawnIndex >= arena.getSpawns().size()) {
            player.sendMessage("§c生成點索引超出範圍!");
            plugin.getLogger().severe("§c生成點索引 " + spawnIndex + " 超出範圍 (總數: " + arena.getSpawns().size() + ")");
            return;
        }

        players.add(player);
        alivePlayers.add(player);
        playerSpawnIndex.put(player, spawnIndex);

        Location spawn = arena.getSpawns().get(spawnIndex);

        // **調試：檢查 spawn 點的世界**
        if (spawn.getWorld() == null) {
            plugin.getLogger().severe("§c生成點 #" + spawnIndex + " 的世界為 null!");
            player.sendMessage("§c生成點配置錯誤! 請聯繫管理員");
            players.remove(player);
            alivePlayers.remove(player);
            playerSpawnIndex.remove(player);
            spawnOccupied[spawnIndex] = false;
            return;
        }

        plugin.getLogger().info("§a傳送玩家 " + player.getName() + " 到:");
        plugin.getLogger().info("§a  世界: " + spawn.getWorld().getName());
        plugin.getLogger().info("§a  座標: " + String.format("%.2f, %.2f, %.2f", spawn.getX(), spawn.getY(), spawn.getZ()));

        // 傳送玩家
        boolean teleported = player.teleport(spawn);
        if (!teleported) {
            plugin.getLogger().severe("§c傳送失敗!");
            player.sendMessage("§c傳送失敗! 請重試");
            players.remove(player);
            alivePlayers.remove(player);
            playerSpawnIndex.remove(player);
            spawnOccupied[spawnIndex] = false;
            return;
        }

        buildCage(spawn);

        plugin.getProtectionManager().setProtected(player, true);
        plugin.getProtectionManager().setInvincible(player, true);

        plugin.getLogger().info("§a玩家 " + player.getName() + " 成功加入競技場 " + arena.getName() + " (spawn #" + spawnIndex + ")");

        for (Player p : players) {
            p.sendMessage("§e" + player.getName() + " §a已加入遊戲! §7[" + players.size() + "/" + arena.getMaxPlayers() + "]");
        }

        if (players.size() >= arena.getMinPlayers() && arena.getState() == ArenaState.WAITING) {
            startCountdown();
        }

        if (players.size() >= arena.getMaxPlayers()) {
            forceStart();
        }
    }

    public void removePlayer(Player player) {
        if (!players.contains(player)) {
            return; // 玩家不在遊戲中
        }

        plugin.getLogger().info("§e從遊戲中移除玩家: " + player.getName());

        // 獲取並釋放 spawn 點
        Integer spawnIndex = playerSpawnIndex.remove(player);
        if (spawnIndex != null && spawnIndex < arena.getSpawns().size()) {
            spawnOccupied[spawnIndex] = false;
            Location spawn = arena.getSpawns().get(spawnIndex);
            removeCage(spawn);
        }

        // 從玩家列表移除
        players.remove(player);
        alivePlayers.remove(player);

        // 清除保護狀態
        plugin.getProtectionManager().clearProtection(player);

        // 清空背包和恢復狀態
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.setFallDistance(0);

        // **不在這裡傳送玩家** - 由 GameManager 或 playerDeath 處理

        // 檢查遊戲狀態
        if (arena.getState() == ArenaState.RUNNING) {
            for (Player p : players) {
                p.sendMessage("§e" + player.getName() + " §c已離開遊戲! §7剩餘 §e" + alivePlayers.size() + " §7名玩家");
            }
            checkWinCondition();
        }

        // 如果人數不足且在 STARTING 狀態，取消倒數
        if (players.size() < arena.getMinPlayers() && arena.getState() == ArenaState.STARTING) {
            cancelCountdown();
        }
    }

    private void buildCage(Location center) {
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                for (int z = -2; z <= 2; z++) {
                    Location blockLoc = center.clone().add(x, y, z);

                    if (y == -1) {
                        blockLoc.getBlock().setType(Material.GLASS);
                    }
                    else if (y == 3) {
                        blockLoc.getBlock().setType(Material.GLASS);
                    }
                    else {
                        if (x == -2 || x == 2 || z == -2 || z == 2) {
                            blockLoc.getBlock().setType(Material.GLASS);
                        }
                    }
                }
            }
        }
    }

    private void removeCage(Location center) {
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                for (int z = -2; z <= 2; z++) {
                    Location blockLoc = center.clone().add(x, y, z);
                    if (blockLoc.getBlock().getType() == Material.GLASS) {
                        blockLoc.getBlock().setType(Material.AIR);
                    }
                }
            }
        }
    }

    private void startCountdown() {
        arena.setState(ArenaState.STARTING);
        countdown = 40;

        Bukkit.getPluginManager().callEvent(new GamePreStartEvent(arena, this));

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                countdown--;

                if (countdown <= 0) {
                    start();
                    cancel();
                } else if (countdown <= 10 || countdown % 10 == 0) {
                    for (Player p : players) {
                        p.sendMessage("§a遊戲將在 §e" + countdown + " §a秒後開始!");
                    }
                }
            }
        };
        countdownTask.runTaskTimer(plugin, 0L, 20L);
    }

    private void forceStart() {
        if (countdownTask != null) {
            countdownTask.cancel();
        }

        countdown = 10;
        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                countdown--;

                if (countdown <= 0) {
                    start();
                    cancel();
                } else {
                    for (Player p : players) {
                        p.sendMessage("§c人數已滿! 遊戲將在 §e" + countdown + " §c秒後強制開始!");
                    }
                }
            }
        };
        countdownTask.runTaskTimer(plugin, 0L, 20L);
    }

    private void cancelCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
        arena.setState(ArenaState.WAITING);

        for (Player p : players) {
            p.sendMessage("§c人數不足，遊戲倒數已取消!");
        }
    }

    private void start() {
        arena.setState(ArenaState.RUNNING);

        Bukkit.getPluginManager().callEvent(new GameStartEvent(arena, this));

        World world = Bukkit.getWorld(arena.getWorld());
        if (world != null) {
            world.setGameRuleValue("keepInventory", "false");
            world.setGameRuleValue("doMobSpawning", "false");
            world.setGameRuleValue("doDaylightCycle", "false");
            world.setGameRuleValue("doWeatherCycle", "false");
            world.setTime(6000);
        }

        for (Map.Entry<Player, Integer> entry : playerSpawnIndex.entrySet()) {
            int spawnIndex = entry.getValue();
            if (spawnIndex < arena.getSpawns().size()) {
                removeCage(arena.getSpawns().get(spawnIndex));
            }
        }

        fillChests();

        for (Player p : players) {
            p.setHealth(20.0);
            p.setFoodLevel(20);
            p.setFireTicks(0);
            p.setFallDistance(0);

            plugin.getProtectionManager().setProtected(p, false);
            plugin.getProtectionManager().setInvincible(p, true);

            p.sendMessage("§6§l遊戲開始!");
            p.sendMessage("§a祝你好運!");
            p.sendMessage("§e你有 3 秒的無敵時間!");

            plugin.getLogger().info("§a玩家 " + p.getName() + " 保護狀態已清除");
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player p : players) {
                    if (p.isOnline() && alivePlayers.contains(p)) {
                        plugin.getProtectionManager().setInvincible(p, false);
                        p.sendMessage("§c無敵時間結束!");
                        plugin.getLogger().info("§a玩家 " + p.getName() + " 無敵狀態已解除");
                    }
                }
            }
        }.runTaskLater(plugin, 60L);

        startVoidCheckTask();
    }

    private void startVoidCheckTask() {
        voidCheckTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (arena.getState() != ArenaState.RUNNING) {
                    cancel();
                    return;
                }

                for (Player player : new ArrayList<>(alivePlayers)) {
                    if (player.isOnline() && player.getLocation().getY() <= arena.getVoidKillY()) {
                        plugin.getLogger().info("§c玩家 " + player.getName() + " 掉入虛空 (Y=" + player.getLocation().getY() + ")");
                        playerDeath(player);
                    }
                }
            }
        };
        voidCheckTask.runTaskTimer(plugin, 0L, 5L);
    }

    private void fillChests() {
        plugin.getLogger().info("§6開始填充競技場 " + arena.getName() + " 的箱子");

        int normalCount = 0;
        for (Location loc : arena.getNormalChests()) {
            fillChest(loc, false);
            normalCount++;
        }
        plugin.getLogger().info("§a已填充 " + normalCount + " 個普通箱子");

        int rareCount = 0;
        for (Location loc : arena.getRareChests()) {
            fillChest(loc, true);
            rareCount++;
        }
        plugin.getLogger().info("§a已填充 " + rareCount + " 個稀有箱子");
    }


    private void fillChest(Location loc, boolean rare) {
        Block block = loc.getBlock();
        if (block.getType() != Material.CHEST) {
            block.setType(Material.CHEST);
        }

        Chest chest = (Chest) block.getState();
        Inventory inv = chest.getInventory();
        inv.clear();

        int itemCount = rare ? random.nextInt(5) + 4 : random.nextInt(4) + 2;

        for (int i = 0; i < itemCount; i++) {
            int slot = random.nextInt(27);
            ItemStack item = getRandomLoot(rare);
            if (item != null) {
                inv.setItem(slot, item);
            }
        }
    }

    private ItemStack getRandomLoot(boolean rare) {
        if (rare) {
            Material[] rareMaterials = {
                    Material.DIAMOND_SWORD, Material.IRON_SWORD, Material.DIAMOND_CHESTPLATE,
                    Material.IRON_CHESTPLATE, Material.DIAMOND_HELMET, Material.BOW,
                    Material.GOLDEN_APPLE, Material.ENDER_PEARL
            };
            Material mat = rareMaterials[random.nextInt(rareMaterials.length)];
            int amount = (mat == Material.ENDER_PEARL || mat == Material.GOLDEN_APPLE) ?
                    random.nextInt(3) + 1 : 1;
            return new ItemStack(mat, amount);
        } else {
            Material[] normalMaterials = {
                    Material.WOOD_SWORD, Material.STONE_SWORD, Material.LEATHER_CHESTPLATE,
                    Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE, Material.LEATHER_HELMET,
                    Material.IRON_HELMET, Material.BOW, Material.ARROW, Material.BREAD,
                    Material.COOKED_BEEF, Material.STONE_PICKAXE, Material.IRON_PICKAXE,
                    Material.COBBLESTONE, Material.WOOD
            };
            Material mat = normalMaterials[random.nextInt(normalMaterials.length)];
            int amount;
            if (mat == Material.ARROW) {
                amount = random.nextInt(16) + 8;
            } else if (mat == Material.COBBLESTONE || mat == Material.WOOD) {
                amount = random.nextInt(32) + 16;
            } else if (mat == Material.BREAD || mat == Material.COOKED_BEEF) {
                amount = random.nextInt(8) + 4;
            } else {
                amount = 1;
            }
            return new ItemStack(mat, amount);
        }
    }

    public void playerDeath(Player player) {
        if (!alivePlayers.contains(player)) {
            plugin.getLogger().warning("§c玩家 " + player.getName() + " 已經死亡，忽略重複處理");
            return;
        }

        // 從存活列表移除
        alivePlayers.remove(player);

        plugin.getLogger().info("§e處理玩家死亡: " + player.getName() + " (剩餘: " + alivePlayers.size() + ")");

        // 清除保護狀態
        plugin.getProtectionManager().clearProtection(player);

        // 廣播死亡訊息
        for (Player p : players) {
            p.sendMessage("§c" + player.getName() + " 已死亡! §7剩餘 §e" + alivePlayers.size() + " §7名玩家");
        }

        player.sendMessage("§c你已死亡!");

        // 清空背包和恢復狀態
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.setFallDistance(0);

        // **關鍵：從 GameManager 移除玩家（會傳送回大廳）**
        plugin.getGameManager().removePlayerFromGame(player);

        plugin.getLogger().info("§a玩家 " + player.getName() + " 已退出遊戲並傳送回大廳");

        // 檢查勝利條件
        checkWinCondition();
    }

    private void checkWinCondition() {
        if (alivePlayers.size() <= 1) {
            end();
        }
    }

    private void end() {
        arena.setState(ArenaState.ENDING);

        Player winner = alivePlayers.isEmpty() ? null : alivePlayers.get(0);

        Bukkit.getPluginManager().callEvent(new GameEndEvent(arena, this, winner));

        if (winner != null) {
            for (Player p : players) {
                p.sendMessage("§6§l===================");
                p.sendMessage("§e§l   遊戲結束!");
                p.sendMessage("§a§l   勝利者: " + winner.getName());
                p.sendMessage("§6§l===================");
            }
        } else {
            for (Player p : players) {
                p.sendMessage("§c遊戲結束! 沒有勝利者!");
            }
        }

        plugin.getLogger().info("§e遊戲結束，準備傳送玩家回大廳...");

        List<Player> allPlayers = new ArrayList<>(players);

        for (Player p : allPlayers) {
            Integer spawnIndex = playerSpawnIndex.get(p);
            if (spawnIndex != null && spawnIndex < arena.getSpawns().size()) {
                removeCage(arena.getSpawns().get(spawnIndex));
            }

            plugin.getProtectionManager().clearProtection(p);

            p.getInventory().clear();
            p.getInventory().setArmorContents(null);
            p.setHealth(20.0);
            p.setFoodLevel(20);
            p.setFireTicks(0);

            plugin.getGameManager().removePlayerFromGame(p);

            plugin.getLobbyManager().teleportToLobby(p);

            plugin.getLogger().info("§a已傳送玩家回大廳: " + p.getName());
        }

        playerSpawnIndex.clear();
        Arrays.fill(spawnOccupied, false);

        plugin.getLogger().info("§a所有玩家已退出遊戲並傳送回大廳，等待3秒後開始地圖重置...");

        new BukkitRunnable() {
            @Override
            public void run() {
                World world = Bukkit.getWorld(arena.getWorld());
                if (world != null && !world.getPlayers().isEmpty()) {
                    plugin.getLogger().warning("§c警告: 世界中仍有 " + world.getPlayers().size() + " 名玩家!");
                    for (Player p : new ArrayList<>(world.getPlayers())) {
                        plugin.getLogger().warning("§c玩家: " + p.getName() + " 仍在世界中");
                    }
                }

                resetArenaWorld();
            }
        }.runTaskLater(plugin, 60L);
    }

    private void resetArenaWorld() {
        String worldName = arena.getWorld();
        String arenaName = arena.getName();

        plugin.getLogger().info("§e========================================");
        plugin.getLogger().info("§e開始重置競技場: " + arenaName + " (世界: " + worldName + ")");
        plugin.getLogger().info("§e========================================");

        File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + arenaName);
        File zipFile = new File(arenaFolder, arenaName + ".zip");

        if (!zipFile.exists()) {
            plugin.getLogger().severe("§c找不到地圖備份文件: " + zipFile.getAbsolutePath());
            plugin.getGameManager().removeGame(arenaName);
            arena.setState(ArenaState.DISABLED);
            return;
        }

        World world = Bukkit.getWorld(worldName);
        if (world != null && !world.getPlayers().isEmpty()) {
            plugin.getLogger().severe("§c錯誤: 世界中仍有玩家，無法重置!");
            plugin.getLogger().severe("§c玩家列表:");
            for (Player p : world.getPlayers()) {
                plugin.getLogger().severe("§c  - " + p.getName());
            }
            arena.setState(ArenaState.DISABLED);
            plugin.getGameManager().removeGame(arenaName);
            return;
        }

        plugin.getLogger().info("§6[1/5] 正在卸載世界: " + worldName);
        boolean unloadSuccess = plugin.getWorldManager().unloadWorld(worldName);

        if (!unloadSuccess) {
            plugin.getLogger().severe("§c[1/5] 卸載世界失敗!");
            plugin.getLogger().severe("§c地圖重置中止!");
            arena.setState(ArenaState.DISABLED);
            plugin.getGameManager().removeGame(arenaName);
            return;
        }

        plugin.getLogger().info("§a[1/5] 世界卸載完成");

        Bukkit.getScheduler().runTaskLater(plugin, () -> {

            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    plugin.getLogger().info("§6[2/5] 正在刪除舊地圖資料夾...");

                    plugin.getWorldManager().forceCleanSessionLock(worldName);
                    Thread.sleep(500);

                    boolean deleteSuccess = plugin.getWorldManager().deleteWorld(worldName);
                    if (!deleteSuccess) {
                        plugin.getLogger().severe("§c[2/5] 刪除世界失敗!");
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            arena.setState(ArenaState.DISABLED);
                            plugin.getGameManager().removeGame(arenaName);
                        });
                        return;
                    }
                    plugin.getLogger().info("§a[2/5] 舊地圖刪除完成");

                    Thread.sleep(1500);

                    plugin.getLogger().info("§6[3/5] 正在從 ZIP 解壓縮地圖...");
                    plugin.getLogger().info("§6ZIP 文件: " + zipFile.getAbsolutePath());

                    boolean unzipSuccess = plugin.getWorldManager().unzipWorld(zipFile, worldName);

                    if (!unzipSuccess) {
                        plugin.getLogger().severe("§c[3/5] 解壓縮失敗!");
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            arena.setState(ArenaState.DISABLED);
                            plugin.getGameManager().removeGame(arenaName);
                        });
                        return;
                    }
                    plugin.getLogger().info("§a[3/5] 地圖解壓縮完成");

                    Thread.sleep(1500);

                    Bukkit.getScheduler().runTask(plugin, () -> {

                        plugin.getLogger().info("§6[4/5] 正在載入世界...");
                        World newWorld = plugin.getWorldManager().loadWorld(worldName);

                        if (newWorld == null) {
                            plugin.getLogger().severe("§c[4/5] 載入世界失敗!");
                            arena.setState(ArenaState.DISABLED);
                            plugin.getGameManager().removeGame(arenaName);
                            return;
                        }
                        plugin.getLogger().info("§a[4/5] 世界載入完成");

                        plugin.getLogger().info("§6[5/5] 正在重新載入競技場配置...");
                        File configFile = new File(arenaFolder, arenaName + ".yml");
                        Arena reloadedArena = Arena.load(configFile);

                        reloadedArena.setState(ArenaState.WAITING);

                        plugin.getArenaManager().getAllArenas().put(arenaName, reloadedArena);

                        plugin.getLogger().info("§a[5/5] 競技場配置重新載入完成");

                        plugin.getGameManager().removeGame(arenaName);

                        plugin.getLogger().info("§a========================================");
                        plugin.getLogger().info("§a競技場 " + arenaName + " 重置完成並已重新開放!");
                        plugin.getLogger().info("§a========================================");
                    });

                } catch (InterruptedException e) {
                    plugin.getLogger().severe("§c地圖重置被中斷!");
                    e.printStackTrace();
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        arena.setState(ArenaState.DISABLED);
                        plugin.getGameManager().removeGame(arenaName);
                    });
                } catch (Exception e) {
                    plugin.getLogger().severe("§c地圖重置過程中發生錯誤!");
                    e.printStackTrace();
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        arena.setState(ArenaState.DISABLED);
                        plugin.getGameManager().removeGame(arenaName);
                    });
                }
            });

        }, 60L);
    }

    public Arena getArena() { return arena; }
    public List<Player> getPlayers() { return players; }
    public List<Player> getAlivePlayers() { return alivePlayers; }
}
