package ru.bedwars.arena;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.bedwars.BedWarsPlugin;
import ru.bedwars.game.GameTeam;
import ru.bedwars.game.TeamColor;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Collection;

/**
 * Класс арены BedWars
 */
public class Arena {

    private final BedWarsPlugin plugin;
    private final String name;
    private final World world;
    private final int minPlayers;
    private final int maxPlayers;
    private final int waitingTime;
    private final int gameTime;

    private ArenaState state;
    private final Map<TeamColor, GameTeam> teams;
    private final Map<Player, GameTeam> playerTeams;
    private final List<Location> ironGenerators;
    private final List<Location> goldGenerators;
    private final List<Location> diamondGenerators;

    private int countdown;
    private int gameTimer;
    private Integer taskId;
    private Integer generatorTaskId;

    public Arena(BedWarsPlugin plugin, String name, World world, int minPlayers, int maxPlayers,
                 int waitingTime, int gameTime) {
        this.plugin = plugin;
        this.name = name;
        this.world = world;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.waitingTime = waitingTime;
        this.gameTime = gameTime;

        this.state = ArenaState.WAITING;
        this.teams = new HashMap<TeamColor, GameTeam>();
        this.playerTeams = new HashMap<Player, GameTeam>();
        this.ironGenerators = new ArrayList<Location>();
        this.goldGenerators = new ArrayList<Location>();
        this.diamondGenerators = new ArrayList<Location>();

        this.countdown = waitingTime;
        this.gameTimer = gameTime;
    }

    public String getName() {
        return name;
    }

    public World getWorld() {
        return world;
    }

    public ArenaState getState() {
        return state;
    }

    public void setState(ArenaState state) {
        this.state = state;
    }

    public void addTeam(TeamColor color, Location spawn, Location bed) {
        teams.put(color, new GameTeam(color, spawn, bed));
    }

    public GameTeam getTeam(TeamColor color) {
        return teams.get(color);
    }

    public GameTeam getPlayerTeam(Player player) {
        return playerTeams.get(player);
    }

    public Collection<GameTeam> getTeams() {
        return teams.values();
    }

    public int getPlayersCount() {
        return playerTeams.size();
    }

    public boolean isFull() {
        return getPlayersCount() >= maxPlayers;
    }

    public void addIronGenerator(Location loc) {
        ironGenerators.add(loc);
    }

    public void addGoldGenerator(Location loc) {
        goldGenerators.add(loc);
    }

    public void addDiamondGenerator(Location loc) {
        diamondGenerators.add(loc);
    }

    /**
     * Добавить игрока в арену
     */
    public boolean joinPlayer(Player player) {
        if (state != ArenaState.WAITING && state != ArenaState.STARTING) {
            return false;
        }

        if (isFull()) {
            return false;
        }

        // Найти команду с наименьшим количеством игроков
        GameTeam selectedTeam = null;
        int minSize = Integer.MAX_VALUE;

        for (GameTeam team : teams.values()) {
            if (team.getPlayers().size() < minSize) {
                minSize = team.getPlayers().size();
                selectedTeam = team;
            }
        }

        if (selectedTeam == null) {
            return false;
        }

        selectedTeam.addPlayer(player);
        playerTeams.put(player, selectedTeam);

        // Сохранение инвентаря (ИСПРАВЛЕНИЕ БАГА 2)
        plugin.getInventoryManager().saveInventory(player);

        // Очистка инвентаря перед игрой
        player.getInventory().clear();
        player.getInventory().setHelmet(null);
        player.getInventory().setChestplate(null);
        player.getInventory().setLeggings(null);
        player.getInventory().setBoots(null);

        // Телепортация на спавн команды
        player.teleport(selectedTeam.getSpawnLocation());

        // Выдача цветной шерсти команды (ИСПРАВЛЕНО для 1.5.2)
        ItemStack wool = new ItemStack(Material.WOOL, 1, (short) selectedTeam.getColor().getWoolData());
        player.getInventory().setHelmet(wool);

        // Оповещение
        broadcastMessage(plugin.getMessage("player_joined")
                .replace("%player%", player.getName())
                .replace("%current%", String.valueOf(getPlayersCount()))
                .replace("%max%", String.valueOf(maxPlayers)));

        // Проверка начала игры
        checkStart();

        return true;
    }

    /**
     * Удалить игрока из арены
     */
    public void leavePlayer(Player player) {
        GameTeam team = playerTeams.remove(player);
        if (team != null) {
            team.removePlayer(player);
        }

        // Восстановление инвентаря (ИСПРАВЛЕНИЕ БАГА 2)
        plugin.getInventoryManager().restoreInventory(player);

        // Телепортация на спавн мира
        player.teleport(world.getSpawnLocation());

        player.sendMessage(plugin.getMessage("left_arena"));

        // Проверка окончания игры
        if (state == ArenaState.ACTIVE) {
            checkWin();
        }
    }

    /**
     * Проверка возможности старта игры
     */
    private void checkStart() {
        if (state != ArenaState.WAITING && state != ArenaState.STARTING) {
            return;
        }

        if (getPlayersCount() >= minPlayers) {
            if (state == ArenaState.WAITING) {
                startCountdown();
            }
        } else {
            if (state == ArenaState.STARTING) {
                stopCountdown();
            }
        }
    }

    /**
     * Запустить обратный отсчет
     */
    private void startCountdown() {
        state = ArenaState.STARTING;
        countdown = waitingTime;

        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, new Runnable() {
            public void run() {
                countdown--;

                if (countdown <= 0) {
                    startGame();
                } else if (countdown <= 10 || countdown % 10 == 0) {
                    broadcastMessage(plugin.getMessage("game_starting")
                            .replace("%seconds%", String.valueOf(countdown)));
                }
            }
        }, 0L, 20L);
    }

    /**
     * Остановить обратный отсчет
     */
    private void stopCountdown() {
        state = ArenaState.WAITING;
        countdown = waitingTime;

        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = null;
        }

        broadcastMessage(plugin.getMessage("countdown_stopped"));
    }

    /**
     * Начать игру
     */
    private void startGame() {
        state = ArenaState.ACTIVE;
        gameTimer = gameTime;

        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
        }

        broadcastMessage(plugin.getMessage("game_started"));

        // Размещение кроватей
        placeBeds();

        // Запуск генераторов
        startGenerators();

        // Запуск игрового таймера
        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, new Runnable() {
            public void run() {
                gameTimer--;

                if (gameTimer <= 0) {
                    endGame(null); // Ничья
                }
            }
        }, 0L, 20L);
    }

    /**
     * Разместить кровати команд
     */
    private void placeBeds() {
        for (GameTeam team : teams.values()) {
            Location bedLoc = team.getBedLocation();
            if (bedLoc != null) {
                bedLoc.getBlock().setType(Material.BED_BLOCK);
            }
        }
    }

    /**
     * Запустить генераторы ресурсов
     */
    private void startGenerators() {
        final int ironDelay = plugin.getConfig().getInt("generators.iron_delay", 40);
        final int goldDelay = plugin.getConfig().getInt("generators.gold_delay", 200);
        final int diamondDelay = plugin.getConfig().getInt("generators.diamond_delay", 600);

        generatorTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, new Runnable() {
            private int ticks = 0;

            public void run() {
                ticks++;

                // Генерация железа
                if (ticks % ironDelay == 0) {
                    for (Location loc : ironGenerators) {
                        loc.getWorld().dropItem(loc, new ItemStack(Material.IRON_INGOT, 1));
                    }
                }

                // Генерация золота
                if (ticks % goldDelay == 0) {
                    for (Location loc : goldGenerators) {
                        loc.getWorld().dropItem(loc, new ItemStack(Material.GOLD_INGOT, 1));
                    }
                }

                // Генерация алмазов
                if (ticks % diamondDelay == 0) {
                    for (Location loc : diamondGenerators) {
                        loc.getWorld().dropItem(loc, new ItemStack(Material.DIAMOND, 1));
                    }
                }
            }
        }, 0L, 1L);
    }

    /**
     * Проверить можно ли сломать кровать
     */
    public boolean canBreakBed(Location bedLocation, Player breaker) {
        // Найти команду по локации кровати
        GameTeam targetTeam = null;

        for (GameTeam team : teams.values()) {
            Location teamBed = team.getBedLocation();
            if (teamBed != null && teamBed.distance(bedLocation) < 2.0) {
                targetTeam = team;
                break;
            }
        }

        if (targetTeam == null) {
            return true; // Это не кровать команды, можно ломать
        }

        // Проверка: игрок не может сломать свою кровать
        GameTeam breakerTeam = playerTeams.get(breaker);
        if (breakerTeam != null && breakerTeam.equals(targetTeam)) {
            return false; // Это своя кровать, нельзя ломать
        }

        return true; // Это кровать врага, можно ломать
    }

    /**
     * Обработка уничтожения кровати
     */
    public void onBedDestroy(Location bedLocation, Player breaker) {
        // Найти команду по локации кровати
        GameTeam targetTeam = null;

        for (GameTeam team : teams.values()) {
            Location teamBed = team.getBedLocation();
            if (teamBed != null && teamBed.distance(bedLocation) < 2.0) {
                targetTeam = team;
                break;
            }
        }

        if (targetTeam == null) {
            return;
        }

        targetTeam.destroyBed();
        broadcastMessage(plugin.getMessage("bed_destroyed")
                .replace("%team%", targetTeam.getColor().getDisplayName())
                .replace("%player%", breaker.getName()));

        checkWin();
    }

    /**
     * Обработка смерти игрока
     */
    public void onPlayerDeath(final Player player) {
        final GameTeam team = playerTeams.get(player);
        if (team == null) {
            return;
        }

        if (team.isBedAlive()) {
            // Возрождение через 5 секунд
            player.sendMessage(plugin.getMessage("respawn_in").replace("%seconds%", "5"));

            Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, new Runnable() {
                public void run() {
                    if (player.isOnline() && playerTeams.containsKey(player)) {
                        player.teleport(team.getSpawnLocation());
                        player.sendMessage(plugin.getMessage("respawned"));
                    }
                }
            }, 100L); // 5 секунд
        } else {
            // Игрок выбывает
            broadcastMessage(plugin.getMessage("player_eliminated")
                    .replace("%player%", player.getName()));
            leavePlayer(player);

            if (team.isEliminated()) {
                broadcastMessage(plugin.getMessage("team_eliminated")
                        .replace("%team%", team.getColor().getDisplayName()));
            }

            checkWin();
        }
    }

    /**
     * Проверка условий победы
     */
    private void checkWin() {
        if (state != ArenaState.ACTIVE) {
            return;
        }

        List<GameTeam> aliveTeams = new ArrayList<GameTeam>();

        for (GameTeam team : teams.values()) {
            if (!team.isEliminated()) {
                aliveTeams.add(team);
            }
        }

        if (aliveTeams.size() == 1) {
            endGame(aliveTeams.get(0));
        } else if (aliveTeams.size() == 0) {
            endGame(null);
        }
    }

    /**
     * Завершить игру
     */
    private void endGame(final GameTeam winner) {
        state = ArenaState.RESTARTING;

        // Остановка таймеров
        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = null;
        }

        if (generatorTaskId != null) {
            Bukkit.getScheduler().cancelTask(generatorTaskId);
            generatorTaskId = null;
        }

        // Оповещение о победе
        if (winner != null) {
            broadcastMessage(plugin.getMessage("victory")
                    .replace("%team%", winner.getColor().getDisplayName()));

            // Добавление статистики
            for (Player player : winner.getPlayers()) {
                plugin.getStatsManager().addWin(player);
            }
        } else {
            broadcastMessage(plugin.getMessage("draw"));
        }

        // Перезапуск арены через 10 секунд
        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, new Runnable() {
            public void run() {
                restart();
            }
        }, 200L);
    }

    /**
     * Перезапустить арену
     */
    private void restart() {
        // Выгрузка всех игроков
        List<Player> playersToRemove = new ArrayList<Player>(playerTeams.keySet());
        for (Player player : playersToRemove) {
            leavePlayer(player);
        }

        // Очистка команд (ИСПРАВЛЕНО - используем цикл вместо reset())
        for (GameTeam team : teams.values()) {
            team.getPlayers().clear();
            team.setBedAlive(true);
        }
        playerTeams.clear();

        // Сброс состояния
        state = ArenaState.WAITING;
        countdown = waitingTime;
        gameTimer = gameTime;

        // Восстановление кроватей
        for (GameTeam team : teams.values()) {
            if (team.getBedLocation() != null) {
                team.getBedLocation().getBlock().setType(Material.BED_BLOCK);
            }
        }
    }

    /**
     * Остановить арену при выключении плагина
     */
    public void shutdown() {
        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
        if (generatorTaskId != null) {
            Bukkit.getScheduler().cancelTask(generatorTaskId);
        }

        List<Player> playersToRemove = new ArrayList<Player>(playerTeams.keySet());
        for (Player player : playersToRemove) {
            leavePlayer(player);
        }
    }

    /**
     * Отправить сообщение всем игрокам арены
     */
    private void broadcastMessage(String message) {
        for (Player player : playerTeams.keySet()) {
            player.sendMessage(message);
        }
    }
}