package top.allenme.skywars0524.game;

import org.bukkit.entity.Player;
import top.allenme.skywars0524.Main;
import top.allenme.skywars0524.arena.Arena;

import java.util.HashMap;
import java.util.Map;

public class GameManager {
    private final Main plugin;
    private final Map<String, Game> games; // Arena名稱 -> Game實例
    private final Map<Player, Game> playerGames; // 玩家 -> Game實例

    public GameManager(Main plugin) {
        this.plugin = plugin;
        this.games = new HashMap<>();
        this.playerGames = new HashMap<>();
    }

    /**
     * 為競技場創建遊戲實例
     */
    public Game createGame(Arena arena) {
        String arenaName = arena.getName();

        // 檢查是否已存在遊戲實例
        if (games.containsKey(arenaName)) {
            plugin.getLogger().warning("§c競技場 " + arenaName + " 已有遊戲實例!");
            return games.get(arenaName);
        }

        Game game = new Game(plugin, arena);
        games.put(arenaName, game);
        plugin.getLogger().info("§a為競技場 " + arenaName + " 創建遊戲實例");
        return game;
    }

    /**
     * 獲取競技場的遊戲實例
     */
    public Game getGame(String arenaName) {
        return games.get(arenaName);
    }

    /**
     * 獲取玩家所在的遊戲
     */
    public Game getPlayerGame(Player player) {
        return playerGames.get(player);
    }

    /**
     * 將玩家加入遊戲
     */
    public void addPlayerToGame(Player player, Game game) {
        // 如果玩家已在其他遊戲中，先移除
        if (playerGames.containsKey(player)) {
            Game oldGame = playerGames.get(player);
            if (oldGame != game) {
                plugin.getLogger().warning("§c玩家 " + player.getName() + " 已在遊戲中，從舊遊戲移除");
                oldGame.removePlayer(player);
            }
        }

        playerGames.put(player, game);
        game.addPlayer(player);

        plugin.getLogger().info("§a玩家 " + player.getName() + " 加入競技場: " + game.getArena().getName());
    }

    /**
     * 從遊戲中移除玩家
     */
    public void removePlayerFromGame(Player player) {
        Game game = playerGames.remove(player);
        if (game != null) {
            // 傳送玩家回大廳
            plugin.getLobbyManager().teleportToLobby(player);

            // 只有當玩家還在遊戲玩家列表中時才調用 removePlayer
            // 避免重複調用（playerDeath 可能已經處理）
            if (game.getPlayers().contains(player)) {
                game.removePlayer(player);
            }

            plugin.getLogger().info("§a玩家 " + player.getName() + " 已從競技場 " + game.getArena().getName() + " 移除");
        }
    }

    /**
     * 檢查玩家是否在遊戲中
     */
    public boolean isPlayerInGame(Player player) {
        return playerGames.containsKey(player);
    }

    /**
     * 移除遊戲實例
     */
    public void removeGame(String arenaName) {
        Game game = games.remove(arenaName);
        if (game != null) {
            plugin.getLogger().info("§a移除競技場 " + arenaName + " 的遊戲實例");
        }
    }

    /**
     * 獲取所有遊戲實例
     */
    public Map<String, Game> getAllGames() {
        return games;
    }
}
