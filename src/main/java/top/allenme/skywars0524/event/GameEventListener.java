package top.allenme.skywars0524.event;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scheduler.BukkitRunnable;
import top.allenme.skywars0524.Main;
import top.allenme.skywars0524.arena.ArenaState;
import top.allenme.skywars0524.game.Game;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class GameEventListener implements Listener {
    private final Main plugin;
    private final Set<UUID> processingDeath;

    public GameEventListener(Main plugin) {
        this.plugin = plugin;
        this.processingDeath = new HashSet<>();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        plugin.getLobbyManager().teleportToLobby(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        processingDeath.remove(event.getPlayer().getUniqueId());

        if (plugin.getGameManager().isPlayerInGame(event.getPlayer())) {
            plugin.getGameManager().removePlayerFromGame(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGameDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        if (processingDeath.contains(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        Game game = plugin.getGameManager().getPlayerGame(player);
        if (game == null || game.getArena().getState() != ArenaState.RUNNING) {
            return;
        }

        double damageAmount = event.getFinalDamage();
        double healthAfterDamage = player.getHealth() - damageAmount;

        if (healthAfterDamage <= 0) {
            processingDeath.add(player.getUniqueId());
            event.setCancelled(true);

            player.setHealth(20.0);
            player.setFoodLevel(20);
            player.setFireTicks(0);

            new BukkitRunnable() {
                @Override
                public void run() {
                    game.playerDeath(player);
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            processingDeath.remove(player.getUniqueId());
                        }
                    }.runTaskLater(plugin, 20L);
                }
            }.runTask(plugin);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (plugin.getLobbyManager().getLobbyLocation() != null) {
            event.setRespawnLocation(plugin.getLobbyManager().getLobbyLocation());
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (player.isOnline()) {
                        plugin.getLobbyManager().teleportToLobby(player);
                        player.setHealth(20.0);
                        player.setFoodLevel(20);
                    }
                }
            }.runTaskLater(plugin, 1L);
        }
    }
}
