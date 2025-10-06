package top.allenme.skywars0524.command;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import top.allenme.skywars0524.Main;
import top.allenme.skywars0524.arena.Arena;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ArenaCommand implements CommandExecutor, Listener {
    private final Main plugin;
    private final Map<Player, SetupSession> setupSessions;

    public ArenaCommand(Main plugin) {
        this.plugin = plugin;
        this.setupSessions = new HashMap<>();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c此指令只能由玩家執行!");
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("skywars.admin")) {
            player.sendMessage("§c你沒有權限執行此指令!");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
                if (args.length < 2) {
                    player.sendMessage("§c用法: /arena create <名稱>");
                    return true;
                }
                handleCreate(player, args[1]);
                break;
            case "delete":
                if (args.length < 2) {
                    player.sendMessage("§c用法: /arena delete <名稱>");
                    return true;
                }
                handleDelete(player, args[1]);
                break;
            case "list":
                handleList(player);
                break;
            case "setpos":
                if (args.length < 2) {
                    player.sendMessage("§c用法: /arena setpos <競技場>");
                    return true;
                }
                handleSetPos(player, args[1]);
                break;
            case "addpos":
                handleAddPos(player);
                break;
            case "setchest":
                if (args.length < 3) {
                    player.sendMessage("§c用法: /arena setchest <競技場> <normal|rare>");
                    return true;
                }
                handleSetChest(player, args[1], args[2]);
                break;
            case "done":
                handleDone(player);
                break;
            case "reload":
                handleReload(player, args);
                break;
            case "setmin":
                if (args.length < 3) {
                    player.sendMessage("§c用法: /arena setmin <競技場> <最小玩家數>");
                    return true;
                }
                handleSetMin(player, args[1], args[2]);
                break;
            case "setmax":
                if (args.length < 3) {
                    player.sendMessage("§c用法: /arena setmax <競技場> <最大玩家數>");
                    return true;
                }
                handleSetMax(player, args[1], args[2]);
                break;
            case "setvoidy":
                if (args.length < 3) {
                    player.sendMessage("§c用法: /arena setvoidy <競技場> <Y座標>");
                    return true;
                }
                handleSetVoidY(player, args[1], args[2]);
                break;
            default:
                sendHelp(player);
        }

        return true;
    }

    private void handleCreate(Player player, String name) {
        if (plugin.getArenaManager().getArena(name) != null) {
            player.sendMessage("§c競技場已存在!");
            return;
        }

        String worldName = player.getWorld().getName();

        File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
        if (!worldFolder.exists()) {
            player.sendMessage("§c世界資料夾不存在!");
            return;
        }

        player.sendMessage("§e正在創建競技場並保存地圖...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + name);
            if (!arenaFolder.exists()) {
                arenaFolder.mkdirs();
            }

            File zipFile = new File(arenaFolder, name + ".zip");
            boolean success = plugin.getWorldManager().saveWorldAsZip(worldName, zipFile);

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (success) {
                    plugin.getArenaManager().createArena(name, worldName);
                    player.sendMessage("§a已創建競技場: " + name);
                    player.sendMessage("§a地圖已保存為: " + name + ".zip");
                    player.sendMessage("§e請使用以下指令設定競技場:");
                    player.sendMessage("§e1. /arena setmin " + name + " <數量> §7- 設定最小玩家數");
                    player.sendMessage("§e2. /arena setmax " + name + " <數量> §7- 設定最大玩家數");
                    player.sendMessage("§e3. /arena setvoidy " + name + " <Y> §7- 設定虛空死亡高度");
                    player.sendMessage("§e4. /arena setpos " + name + " §7- 設定生成點");
                    player.sendMessage("§e5. /arena setchest " + name + " normal §7- 設定普通箱子");
                    player.sendMessage("§e6. /arena setchest " + name + " rare §7- 設定稀有箱子");
                } else {
                    player.sendMessage("§c創建競技場失敗! 無法保存地圖!");
                }
            });
        });
    }

    private void handleDelete(Player player, String name) {
        if (plugin.getArenaManager().getArena(name) == null) {
            player.sendMessage("§c競技場不存在!");
            return;
        }

        plugin.getArenaManager().deleteArena(name);
        player.sendMessage("§a已刪除競技場: " + name);
    }

    private void handleList(Player player) {
        player.sendMessage("§6===== 競技場列表 =====");

        for (Arena arena : plugin.getArenaManager().getAllArenas().values()) {
            int spawnCount = arena.getSpawns().size();
            int normalChestCount = arena.getNormalChests().size();
            int rareChestCount = arena.getRareChests().size();

            player.sendMessage(String.format("§e%s §7- 世界: %s", arena.getName(), arena.getWorld()));
            player.sendMessage(String.format("  §7玩家: %d-%d | 隊伍: %d人 | 狀態: §a%s",
                    arena.getMinPlayers(), arena.getMaxPlayers(), arena.getTeamSize(), arena.getState().name()));
            player.sendMessage(String.format("  §7生成點: %d | 普通箱: %d | 稀有箱: %d | 虛空Y: %d",
                    spawnCount, normalChestCount, rareChestCount, arena.getVoidKillY()));
        }
    }

    private void handleSetPos(Player player, String arenaName) {
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) {
            player.sendMessage("§c競技場不存在!");
            return;
        }

        arena.getSpawns().clear();
        setupSessions.put(player, new SetupSession(arena, SetupType.SPAWN));
        player.sendMessage("§a已進入生成點設定模式!");
        player.sendMessage("§e請走到每個生成點的位置並輸入 §a/arena addpos");
        player.sendMessage("§e完成後輸入 §a/arena done");
    }

    private void handleAddPos(Player player) {
        SetupSession session = setupSessions.get(player);
        if (session == null) {
            player.sendMessage("§c你不在任何設定模式中!");
            return;
        }

        if (session.type == SetupType.SPAWN) {
            session.arena.getSpawns().add(player.getLocation());
            player.sendMessage("§a已添加生成點 #" + session.arena.getSpawns().size());
            player.sendMessage("§e繼續添加或輸入 §a/arena done §e完成");
        }
    }

    private void handleSetChest(Player player, String arenaName, String type) {
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) {
            player.sendMessage("§c競技場不存在!");
            return;
        }

        if (!type.equalsIgnoreCase("normal") && !type.equalsIgnoreCase("rare")) {
            player.sendMessage("§c箱子類型必須是 normal 或 rare!");
            return;
        }

        SetupType setupType = type.equalsIgnoreCase("normal") ?
                SetupType.CHEST_NORMAL : SetupType.CHEST_RARE;

        if (setupType == SetupType.CHEST_NORMAL) {
            arena.getNormalChests().clear();
        } else {
            arena.getRareChests().clear();
        }

        setupSessions.put(player, new SetupSession(arena, setupType));
        player.getInventory().addItem(new org.bukkit.inventory.ItemStack(Material.CHEST, 64));
        player.sendMessage("§a已進入箱子設定模式!");
        player.sendMessage("§e請在地圖上 §c放置箱子§e，每個箱子位置都會被記錄");
        player.sendMessage("§e完成後輸入 §a/arena done");
    }

    private void handleDone(Player player) {
        SetupSession session = setupSessions.remove(player);
        if (session == null) {
            player.sendMessage("§c你不在任何設定模式中!");
            return;
        }

        File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + session.arena.getName());
        File configFile = new File(arenaFolder, session.arena.getName() + ".yml");
        session.arena.save(configFile);

        player.sendMessage("§a設定完成並已保存!");

        if (session.type == SetupType.SPAWN) {
            player.sendMessage("§e共設定了 §a" + session.arena.getSpawns().size() + " §e個生成點");
        } else if (session.type == SetupType.CHEST_NORMAL) {
            player.sendMessage("§e共設定了 §a" + session.arena.getNormalChests().size() + " §e個普通箱子");
        } else if (session.type == SetupType.CHEST_RARE) {
            player.sendMessage("§e共設定了 §a" + session.arena.getRareChests().size() + " §e個稀有箱子");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onChestPlace(BlockPlaceEvent event) {
        if (event.getBlock().getType() != Material.CHEST) return;

        Player player = event.getPlayer();
        SetupSession session = setupSessions.get(player);

        if (session != null) {
            event.setCancelled(false);

            if (session.type == SetupType.CHEST_NORMAL) {
                session.arena.getNormalChests().add(event.getBlock().getLocation());
                player.sendMessage("§a已添加普通箱子點 #" + session.arena.getNormalChests().size());
            } else if (session.type == SetupType.CHEST_RARE) {
                session.arena.getRareChests().add(event.getBlock().getLocation());
                player.sendMessage("§a已添加稀有箱子點 #" + session.arena.getRareChests().size());
            }
        }
    }

    private void handleSetMin(Player player, String arenaName, String minStr) {
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) {
            player.sendMessage("§c競技場不存在!");
            return;
        }

        try {
            int min = Integer.parseInt(minStr);
            if (min < 1) {
                player.sendMessage("§c最小玩家數必須大於 0!");
                return;
            }
            if (min > arena.getMaxPlayers()) {
                player.sendMessage("§c最小玩家數不能大於最大玩家數!");
                return;
            }

            arena.setMinPlayers(min);

            File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + arenaName);
            File configFile = new File(arenaFolder, arenaName + ".yml");
            arena.save(configFile);

            player.sendMessage("§a已設定最小玩家數為: " + min);
        } catch (NumberFormatException e) {
            player.sendMessage("§c請輸入有效的數字!");
        }
    }

    private void handleSetMax(Player player, String arenaName, String maxStr) {
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) {
            player.sendMessage("§c競技場不存在!");
            return;
        }

        try {
            int max = Integer.parseInt(maxStr);
            if (max < 1) {
                player.sendMessage("§c最大玩家數必須大於 0!");
                return;
            }
            if (max < arena.getMinPlayers()) {
                player.sendMessage("§c最大玩家數不能小於最小玩家數!");
                return;
            }

            arena.setMaxPlayers(max);

            File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + arenaName);
            File configFile = new File(arenaFolder, arenaName + ".yml");
            arena.save(configFile);

            player.sendMessage("§a已設定最大玩家數為: " + max);
        } catch (NumberFormatException e) {
            player.sendMessage("§c請輸入有效的數字!");
        }
    }

    private void handleSetVoidY(Player player, String arenaName, String yStr) {
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) {
            player.sendMessage("§c競技場不存在!");
            return;
        }

        try {
            int y = Integer.parseInt(yStr);
            arena.setVoidKillY(y);

            File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + arenaName);
            File configFile = new File(arenaFolder, arenaName + ".yml");
            arena.save(configFile);

            player.sendMessage("§a已設定虛空死亡高度為: Y=" + y);
            player.sendMessage("§e玩家掉落到 Y<=" + y + " 時將立即死亡");
        } catch (NumberFormatException e) {
            player.sendMessage("§c請輸入有效的數字!");
        }
    }

    private void handleReload(Player player, String[] args) {
        if (args.length >= 2) {
            String arenaName = args[1];
            Arena arena = plugin.getArenaManager().getArena(arenaName);
            if (arena == null) {
                player.sendMessage("§c競技場不存在!");
                return;
            }

            File arenaFolder = new File(plugin.getDataFolder(), "arenas/" + arenaName);
            File configFile = new File(arenaFolder, arenaName + ".yml");

            if (configFile.exists()) {
                Arena reloadedArena = Arena.load(configFile);
                plugin.getArenaManager().getAllArenas().put(arenaName, reloadedArena);
                player.sendMessage("§a已重新載入競技場: " + arenaName);
            } else {
                player.sendMessage("§c找不到競技場配置文件!");
            }
        } else {
            plugin.getArenaManager().saveAll();
            plugin.getArenaManager().getAllArenas().clear();

            File arenasFolder = new File(plugin.getDataFolder(), "arenas");
            File[] arenaFolders = arenasFolder.listFiles(File::isDirectory);

            if (arenaFolders != null) {
                for (File folder : arenaFolders) {
                    File configFile = new File(folder, folder.getName() + ".yml");
                    if (configFile.exists()) {
                        Arena arena = Arena.load(configFile);
                        plugin.getArenaManager().getAllArenas().put(arena.getName(), arena);
                    }
                }
            }

            player.sendMessage("§a已重新載入所有競技場!");
        }
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6===== 競技場管理指令 =====");
        player.sendMessage("§e/arena create <名稱> §7- 創建競技場");
        player.sendMessage("§e/arena delete <名稱> §7- 刪除競技場");
        player.sendMessage("§e/arena list §7- 列出所有競技場");
        player.sendMessage("§e/arena setmin <競技場> <數量> §7- 設定最小玩家數");
        player.sendMessage("§e/arena setmax <競技場> <數量> §7- 設定最大玩家數");
        player.sendMessage("§e/arena setvoidy <競技場> <Y座標> §7- 設定虛空死亡高度");
        player.sendMessage("§e/arena setpos <競技場> §7- 設定生成點");
        player.sendMessage("§e/arena addpos §7- 添加當前位置為生成點");
        player.sendMessage("§e/arena setchest <競技場> <normal|rare> §7- 設定箱子點");
        player.sendMessage("§e/arena done §7- 完成當前設定");
        player.sendMessage("§e/arena reload [競技場] §7- 重新載入");
    }

    private static class SetupSession {
        Arena arena;
        SetupType type;

        SetupSession(Arena arena, SetupType type) {
            this.arena = arena;
            this.type = type;
        }
    }

    private enum SetupType {
        SPAWN, CHEST_NORMAL, CHEST_RARE
    }
}
