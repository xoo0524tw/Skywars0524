package top.allenme.skywars0524.utils;

import org.bukkit.entity.Player;
import top.allenme.skywars0524.Main;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ProtectionManager {
    private final Main plugin;
    private final Set<UUID> protectedPlayers;
    private final Set<UUID> invinciblePlayers;

    public ProtectionManager(Main plugin) {
        this.plugin = plugin;
        this.protectedPlayers = new HashSet<>();
        this.invinciblePlayers = new HashSet<>();
    }

    public void setProtected(Player player, boolean isProtected) {
        if (isProtected) {
            protectedPlayers.add(player.getUniqueId());
        } else {
            protectedPlayers.remove(player.getUniqueId());
        }
    }

    public boolean isProtected(Player player) {
        return protectedPlayers.contains(player.getUniqueId());
    }

    public void setInvincible(Player player, boolean isInvincible) {
        if (isInvincible) {
            invinciblePlayers.add(player.getUniqueId());
        } else {
            invinciblePlayers.remove(player.getUniqueId());
        }
    }

    public boolean isInvincible(Player player) {
        return invinciblePlayers.contains(player.getUniqueId());
    }

    public void clearProtection(Player player) {
        protectedPlayers.remove(player.getUniqueId());
        invinciblePlayers.remove(player.getUniqueId());
    }

    public void clearAll() {
        protectedPlayers.clear();
        invinciblePlayers.clear();
    }
}
