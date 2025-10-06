package top.allenme.skywars0524.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import top.allenme.skywars0524.Main;
import top.allenme.skywars0524.arena.Arena;
import top.allenme.skywars0524.arena.ArenaState;
import top.allenme.skywars0524.game.Game;

public class SwCommand implements CommandExecutor {
    private final Main plugin;

    public SwCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c此指令只能由玩家執行!");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "join":
                handleJoin(player, args);
                break;
            case "leave":
                handleLeave(player);
                break;
            case "list":
                handleList(player);
                break;
            case "setlobby":
                handleSetLobby(player);
                break;
            case "debug":
                if (!player.hasPermission("skywars.admin")) {
                    player.sendMessage("§c你沒有權限!");
                    return true;
                }
                handleDebug(player);
                break;
            default:
                sendHelp(player);
        }

        return true;
    }

    private void handleJoin(Player player, String[] args) {
        if (plugin.getGameManager().isPlayerInGame(player)) {
            player.sendMessage("§c你已經在遊戲中了!");
            return;
        }

        Arena arena;
        if (args.length >= 2) {
            arena = plugin.getArenaManager().getArena(args[1]);
            if (arena == null) {
                player.sendMessage("§c競技場不存在!");
                return;
            }
        } else {
            arena = plugin.getArenaManager().getRandomAvailableArena();
            if (arena == null) {
                player.sendMessage("§c目前沒有可用的競技場!");
                return;
            }
        }

        if (arena.getState() != ArenaState.WAITING && arena.getState() != ArenaState.STARTING) {
            player.sendMessage("§c此競技場已開始遊戲或不可用!");
            return;
        }

        // 為每個競技場獲取或創建獨立的 Game 實例
        Game game = plugin.getGameManager().getGame(arena.getName());
        if (game == null) {
            game = plugin.getGameManager().createGame(arena);
            plugin.getLogger().info("§a為競技場 " + arena.getName() + " 創建新的遊戲實例");
        }

        // 檢查遊戲是否已滿
        if (game.getPlayers().size() >= arena.getMaxPlayers()) {
            player.sendMessage("§c此競技場已滿!");
            return;
        }

        plugin.getGameManager().addPlayerToGame(player, game);
        player.sendMessage("§a已加入競技場: " + arena.getName());
    }

    private void handleLeave(Player player) {
        if (!plugin.getGameManager().isPlayerInGame(player)) {
            player.sendMessage("§c你不在任何遊戲中!");
            return;
        }

        plugin.getGameManager().removePlayerFromGame(player);
        player.sendMessage("§a已離開競技場!");
    }

    private void handleList(Player player) {
        player.sendMessage("§6===== 可用競技場列表 =====");

        for (Arena arena : plugin.getArenaManager().getAllArenas().values()) {
            Game game = plugin.getGameManager().getGame(arena.getName());
            int currentPlayers = game != null ? game.getPlayers().size() : 0;

            player.sendMessage(String.format("§e%s §7- §a%s §7[%d/%d]",
                    arena.getName(),
                    arena.getState().name(),
                    currentPlayers,
                    arena.getMaxPlayers()));
        }
    }

    private void handleSetLobby(Player player) {
        if (!player.hasPermission("skywars.admin")) {
            player.sendMessage("§c你沒有權限執行此指令!");
            return;
        }

        plugin.getLobbyManager().setLobbyLocation(player.getLocation());
        player.sendMessage("§a大廳位置已設定!");
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6===== Skywars 指令幫助 =====");
        player.sendMessage("§e/sw join [arena] §7- 加入競技場");
        player.sendMessage("§e/sw leave §7- 離開競技場");
        player.sendMessage("§e/sw list §7- 列出所有競技場");
    }

    private void handleDebug(Player player) {
        player.sendMessage("§6===== 玩家狀態調試 =====");
        player.sendMessage("§e玩家: " + player.getName());
        player.sendMessage("§e世界: " + player.getWorld().getName());
        player.sendMessage("§e座標: " + String.format("%.2f, %.2f, %.2f",
                player.getLocation().getX(),
                player.getLocation().getY(),
                player.getLocation().getZ()));

        // 檢查保護狀態
        boolean isProtected = plugin.getProtectionManager().isProtected(player);
        boolean isInvincible = plugin.getProtectionManager().isInvincible(player);
        player.sendMessage("§eProtectionManager:");
        player.sendMessage("  §7Protected: " + (isProtected ? "§cYES" : "§aNO"));
        player.sendMessage("  §7Invincible: " + (isInvincible ? "§cYES" : "§aNO"));

        // 檢查遊戲狀態
        Game game = plugin.getGameManager().getPlayerGame(player);
        if (game != null) {
            player.sendMessage("§e遊戲狀態:");
            player.sendMessage("  §7競技場: " + game.getArena().getName());
            player.sendMessage("  §7狀態: " + game.getArena().getState().name());
            player.sendMessage("  §7存活: " + (game.getAlivePlayers().contains(player) ? "§aYES" : "§cNO"));
        } else {
            player.sendMessage("§e遊戲狀態: §7不在遊戲中");
        }

        // 檢查大廳
        if (plugin.getLobbyManager().getLobbyLocation() != null) {
            String lobbyWorld = plugin.getLobbyManager().getLobbyLocation().getWorld().getName();
            boolean inLobby = player.getWorld().getName().equals(lobbyWorld);
            player.sendMessage("§e大廳世界: " + lobbyWorld + " " + (inLobby ? "§a(當前)" : ""));
        }
    }
}
