package top.allenme.skywars0524.event;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import top.allenme.skywars0524.Main;
import top.allenme.skywars0524.arena.ArenaState;
import top.allenme.skywars0524.game.Game;

public class ProtectionListener implements Listener {
    private final Main plugin;

    public ProtectionListener(Main plugin) {
        this.plugin = plugin;
    }

    private boolean shouldProtect(Player player) {
        if (plugin.getProtectionManager().isProtected(player)) {
            return true;
        }

        Game game = plugin.getGameManager().getPlayerGame(player);
        if (game == null) {
            if (plugin.getLobbyManager().getLobbyLocation() != null) {
                String lobbyWorld = plugin.getLobbyManager().getLobbyLocation().getWorld().getName();
                if (player.getWorld().getName().equals(lobbyWorld)) {
                    return true;
                }
            }
            return false;
        }
        ArenaState state = game.getArena().getState();
        return state != ArenaState.RUNNING;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        if (shouldProtect(player)) {
            if (!player.hasPermission("skywars.admin")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();

        if (shouldProtect(player)) {
            if (!player.hasPermission("skywars.admin")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (event.getClickedBlock() == null) {
            return;
        }

        if (shouldProtect(player)) {
            if (!player.hasPermission("skywars.admin")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();

        if (plugin.getProtectionManager().isInvincible(player)) {
            event.setCancelled(true);
            return;
        }

        if (shouldProtect(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();

        if (shouldProtect(player)) {
            event.setCancelled(true);
        }
    }
}
