package ru.bedwars.listeners;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import ru.bedwars.BedWarsPlugin;
import ru.bedwars.arena.Arena;
import ru.bedwars.arena.ArenaState;

/**
 * Обработчик игровых событий
 */
public class GameListener implements Listener {

    private final BedWarsPlugin plugin;

    public GameListener(BedWarsPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Обработка ломания блоков
     */
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Arena arena = plugin.getArenaManager().getPlayerArena(player);

        if (arena == null) {
            return;
        }

        if (arena.getState() != ArenaState.ACTIVE) {
            event.setCancelled(true);
            return;
        }

        Block block = event.getBlock();

        // Проверка на кровать (BED_BLOCK для версии 1.5.2)
        if (block.getType() == Material.BED_BLOCK) {
            // ВАЖНО: сначала проверяем можно ли сломать, потом вызываем onBedDestroy
            boolean canBreak = arena.canBreakBed(block.getLocation(), player);

            if (!canBreak) {
                event.setCancelled(true);
                player.sendMessage("§cВы не можете сломать свою кровать!");
                return;
            }

            // Если можно - ломаем
            arena.onBedDestroy(block.getLocation(), player);
            plugin.getStatsManager().addBedDestroyed(player);
        }
    }

    /**
     * Обработка смерти игрока
     */
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        Arena arena = plugin.getArenaManager().getPlayerArena(player);

        if (arena == null) {
            return;
        }

        if (arena.getState() != ArenaState.ACTIVE) {
            return;
        }

        // Очистка дропа
        event.getDrops().clear();

        // Обработка смерти
        arena.onPlayerDeath(player);
        plugin.getStatsManager().addDeath(player);

        // Добавление убийства убийце
        Player killer = player.getKiller();
        if (killer != null && killer instanceof Player) {
            plugin.getStatsManager().addKill(killer);
        }
    }

    /**
     * Обработка взаимодействия с блоками (для магазина в будущем)
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Arena arena = plugin.getArenaManager().getPlayerArena(player);

        if (arena == null) {
            return;
        }

        // Здесь можно добавить обработку открытия магазина через NPC или сундук
    }
}