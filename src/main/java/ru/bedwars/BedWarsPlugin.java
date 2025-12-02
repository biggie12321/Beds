package ru.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import ru.bedwars.arena.ArenaManager;
import ru.bedwars.commands.BedWarsCommand;
import ru.bedwars.listeners.GameListener;
import ru.bedwars.listeners.PlayerListener;
import ru.bedwars.listeners.ShopListener;
import ru.bedwars.setup.SetupManager;
import ru.bedwars.shop.ShopManager;
import ru.bedwars.stats.StatsManager;
import ru.bedwars.utils.InventoryManager;

/**
 * Главный класс плагина BedWars для Minecraft 1.5.2
 */
public class BedWarsPlugin extends JavaPlugin {

    private static BedWarsPlugin instance;
    private ArenaManager arenaManager;
    private StatsManager statsManager;
    private SetupManager setupManager;
    private ShopManager shopManager;
    private InventoryManager inventoryManager;

    public void onEnable() {
        instance = this;

        // Создаем config.yml если его нет
        saveDefaultConfig();

        // Инициализация менеджеров
        this.arenaManager = new ArenaManager(this);
        this.statsManager = new StatsManager(this);
        this.setupManager = new SetupManager(this);
        this.shopManager = new ShopManager(this);
        this.inventoryManager = new InventoryManager(this);

        // Создаем shop.yml если его нет
        if (!new java.io.File(getDataFolder(), "shop.yml").exists()) {
            saveResource("shop.yml", false);
        }

        // Регистрация команд
        getCommand("bw").setExecutor(new BedWarsCommand(this));

        // Регистрация слушателей событий
        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GameListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ShopListener(this), this);

        // Загрузка арен
        arenaManager.loadArenas();

        getLogger().info("BedWars плагин успешно загружен!");
    }

    public void onDisable() {
        // Сохранение статистики
        if (statsManager != null) {
            statsManager.saveAll();
        }

        // Завершение всех игр
        if (arenaManager != null) {
            arenaManager.shutdownAll();
        }

        getLogger().info("BedWars плагин выгружен!");
    }

    public static BedWarsPlugin getInstance() {
        return instance;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

    public SetupManager getSetupManager() {
        return setupManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public InventoryManager getInventoryManager() {
        return inventoryManager;
    }

    public String getMessage(String key) {
        String message = getConfig().getString("messages." + key);
        if (message == null) {
            return "§cСообщение не найдено: " + key;
        }
        String prefix = getConfig().getString("messages.prefix", "§6[BedWars] §r");
        return prefix + message;
    }

    public String getMessageRaw(String key) {
        String message = getConfig().getString("messages." + key);
        if (message == null) {
            return "Сообщение не найдено: " + key;
        }
        return message;
    }
}