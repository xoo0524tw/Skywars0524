package top.allenme.skywars0524.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import top.allenme.skywars0524.arena.Arena;
import top.allenme.skywars0524.game.Game;

public class GamePreStartEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Arena arena;
    private final Game game;

    public GamePreStartEvent(Arena arena, Game game) {
        this.arena = arena;
        this.game = game;
    }

    public Arena getArena() { return arena; }
    public Game getGame() { return game; }

    @Override
    public HandlerList getHandlers() { return handlers; }
    public static HandlerList getHandlerList() { return handlers; }
}
