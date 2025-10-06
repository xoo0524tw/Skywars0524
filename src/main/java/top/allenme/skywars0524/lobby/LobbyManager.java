package top.allenme.skywars0524.lobby;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import top.allenme.skywars0524.Main;

public class LobbyManager {
    private final Main plugin;
    private Location lobbyLocation;

    public LobbyManager(Main plugin) {
        this.plugin = plugin;
        loadLobbyLocation();
    }

    private void loadLobbyLocation() {
        FileConfiguration config = plugin.getConfig();
        String worldName = config.getString("lobby.world", "world");
        World world = Bukkit.getWorld(worldName);

        if (world != null) {
            double x = config.getDouble("lobby.x");
            double y = config.getDouble("lobby.y");
            double z = config.getDouble("lobby.z");
            float pitch = (float) config.getDouble("lobby.pitch");
            float yaw = (float) config.getDouble("lobby.yaw");

            lobbyLocation = new Location(world, x, y, z, yaw, pitch);
        }
    }

    public void setLobbyLocation(Location location) {
        this.lobbyLocation = location;

        FileConfiguration config = plugin.getConfig();
        config.set("lobby.world", location.getWorld().getName());
        config.set("lobby.x", location.getX());
        config.set("lobby.y", location.getY());
        config.set("lobby.z", location.getZ());
        config.set("lobby.pitch", location.getPitch());
        config.set("lobby.yaw", location.getYaw());
        plugin.saveConfig();
    }

    public Location getLobbyLocation() {
        return lobbyLocation;
    }

    public void teleportToLobby(Player player) {
        if (lobbyLocation != null) {
            player.teleport(lobbyLocation);

            plugin.getProtectionManager().setProtected(player, true);
            plugin.getProtectionManager().setInvincible(player, true);
        }
    }
}
