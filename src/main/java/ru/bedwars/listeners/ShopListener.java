package ru.bedwars.listeners;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import ru.bedwars.BedWarsPlugin;
import ru.bedwars.arena.Arena;
import ru.bedwars.shop.ShopItem;

/**
 * Обработчик событий магазина
 */
public class ShopListener implements Listener {

    private final BedWarsPlugin plugin;

    public ShopListener(BedWarsPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Открытие магазина при клике на жителя
     * HIGHEST приоритет чтобы отменить событие раньше других плагинов
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onVillagerClick(PlayerInteractEntityEvent event) {
        // Проверяем что это житель
        if (event.getRightClicked().getType() != EntityType.VILLAGER) {
            return;
        }

        Villager villager = (Villager) event.getRightClicked();

        // Проверяем что у жителя есть кастомное имя "Торговец"
        if (villager.getCustomName() == null) {
            return;
        }

        if (!villager.getCustomName().contains("Торговец")) {
            return;
        }

        // Отменяем событие чтобы не открылось стандартное меню торговли
        event.setCancelled(true);

        Player player = event.getPlayer();

        // Проверяем что игрок в арене
        Arena arena = plugin.getArenaManager().getPlayerArena(player);
        if (arena == null) {
            player.sendMessage("§cМагазин доступен только в игре!");
            return;
        }

        // Открываем наш магазин
        plugin.getShopManager().openShop(player);
    }

    /**
     * Обработка кликов в инвентаре магазина
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        String title = event.getInventory().getName();

        // Главное меню магазина
        if (title.equals("§6§lМагазин BedWars")) {
            event.setCancelled(true);

            if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                return;
            }

            int slot = event.getSlot();
            String category = plugin.getShopManager().getCategoryBySlot(slot);

            if (category != null) {
                plugin.getShopManager().openCategory(player, category);
            }
            return;
        }

        // Категории магазина
        if (title.startsWith("§6§l") && !title.equals("§6§lМагазин BedWars")) {
            event.setCancelled(true);

            if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                return;
            }

            int slot = event.getSlot();

            // Кнопка "Назад"
            if (slot == 49 && event.getCurrentItem().getType() == Material.ARROW) {
                plugin.getShopManager().openShop(player);
                return;
            }

            // Покупка предмета
            String category = plugin.getShopManager().getCurrentCategory(player);
            if (category != null) {
                ShopItem item = plugin.getShopManager().getItemBySlot(category, slot);
                if (item != null) {
                    plugin.getShopManager().buyItem(player, item);
                }
            }
        }
    }
}