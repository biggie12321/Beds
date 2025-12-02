package ru.bedwars.stats;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ru.bedwars.BedWarsPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Менеджер статистики игроков
 */
public class StatsManager {

    private final BedWarsPlugin plugin;
    private final File statsFile;
    private FileConfiguration statsConfig;
    private final Map<UUID, PlayerStats> statsCache;

    public StatsManager(BedWarsPlugin plugin) {
        this.plugin = plugin;
        this.statsFile = new File(plugin.getDataFolder(), "stats.yml");
        this.statsCache = new HashMap<UUID, PlayerStats>();

        loadStats();
    }

    /**
     * Загрузить статистику из файла
     */
    private void loadStats() {
        if (!statsFile.exists()) {
            try {
                statsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Не удалось создать файл stats.yml: " + e.getMessage());
            }
        }

        statsConfig = YamlConfiguration.loadConfiguration(statsFile);
    }

    /**
     * Получить статистику игрока
     */
    public PlayerStats getStats(Player player) {
        UUID uuid = player.getUniqueId();

        if (statsCache.containsKey(uuid)) {
            return statsCache.get(uuid);
        }

        String path = "players." + uuid.toString();
        int kills = statsConfig.getInt(path + ".kills", 0);
        int deaths = statsConfig.getInt(path + ".deaths", 0);
        int wins = statsConfig.getInt(path + ".wins", 0);
        int losses = statsConfig.getInt(path + ".losses", 0);
        int bedsDestroyed = statsConfig.getInt(path + ".beds_destroyed", 0);

        PlayerStats stats = new PlayerStats(kills, deaths, wins, losses, bedsDestroyed);
        statsCache.put(uuid, stats);

        return stats;
    }

    /**
     * Добавить убийство
     */
    public void addKill(Player player) {
        PlayerStats stats = getStats(player);
        stats.addKill();
        savePlayerStats(player, stats);
    }

    /**
     * Добавить смерть
     */
    public void addDeath(Player player) {
        PlayerStats stats = getStats(player);
        stats.addDeath();
        savePlayerStats(player, stats);
    }

    /**
     * Добавить победу
     */
    public void addWin(Player player) {
        PlayerStats stats = getStats(player);
        stats.addWin();
        savePlayerStats(player, stats);
    }

    /**
     * Добавить поражение
     */
    public void addLoss(Player player) {
        PlayerStats stats = getStats(player);
        stats.addLoss();
        savePlayerStats(player, stats);
    }

    /**
     * Добавить уничтоженную кровать
     */
    public void addBedDestroyed(Player player) {
        PlayerStats stats = getStats(player);
        stats.addBedDestroyed();
        savePlayerStats(player, stats);
    }

    /**
     * Сохранить статистику игрока
     */
    private void savePlayerStats(Player player, PlayerStats stats) {
        String path = "players." + player.getUniqueId().toString();
        statsConfig.set(path + ".kills", stats.getKills());
        statsConfig.set(path + ".deaths", stats.getDeaths());
        statsConfig.set(path + ".wins", stats.getWins());
        statsConfig.set(path + ".losses", stats.getLosses());
        statsConfig.set(path + ".beds_destroyed", stats.getBedsDestroyed());

        try {
            statsConfig.save(statsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Ошибка сохранения статистики: " + e.getMessage());
        }
    }

    /**
     * Сохранить всю статистику
     */
    public void saveAll() {
        try {
            statsConfig.save(statsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Ошибка сохранения статистики: " + e.getMessage());
        }
    }
}