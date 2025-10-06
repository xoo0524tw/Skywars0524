package top.allenme.skywars0524.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import top.allenme.skywars0524.arena.Arena;
import top.allenme.skywars0524.game.Game;

public class GameEndEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Arena arena;
    private final Game game;
    private final Player winner;

    public GameEndEvent(Arena arena, Game game, Player winner) {
        this.arena = arena;
        this.game = game;
        this.winner = winner;
    }

    public Arena getArena() { return arena; }
    public Game getGame() { return game; }
    public Player getWinner() { return winner; }

    @Override
    public HandlerList getHandlers() { return handlers; }
    public static HandlerList getHandlerList() { return handlers; }
}
