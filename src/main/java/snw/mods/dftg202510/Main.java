package snw.mods.dftg202510;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import snw.rfm.api.RFMPluginSingleton;
import snw.rfm.api.game.IBukkitGamePlayer;
import snw.rfm.api.game.IGame;
import snw.rfm.api.game.IGamePlayer;
import snw.rfm.api.game.IGameTeam;
import snw.rfm.api.game.hook.global.GlobalGameHooks;
import snw.rfm.api.game.launch.GameLauncher;
import snw.rfm.api.task.IBukkitTaskManager;
import snw.rfm.api.util.hook.HookManager;

import java.security.SecureRandom;
import java.util.*;
import java.util.function.BiConsumer;

/**
 * DFTG (in October, 2025) mission code <br>
 * Created on September 1, 2025
 * @author SNWCreations
 */
public final class Main extends JavaPlugin implements Listener {

    @Override
    public void onEnable() {
        // Plugin startup logic
        Objects.requireNonNull(getCommand("rng")).setExecutor(this::rng);
        Objects.requireNonNull(getCommand("rngmax")).setExecutor(this::rngMax);
        Objects.requireNonNull(getCommand("rngreset")).setExecutor(this::rngReset);
        Objects.requireNonNull(getCommand("rngsum")).setExecutor(this::rngSum);
        Objects.requireNonNull(getCommand("rngsumlvl")).setExecutor(this::rngSumLevel);
        Objects.requireNonNull(getCommand("hbdelay")).setExecutor(this::delay);
        GlobalGameHooks.GAME_STARTING.hook(PlaceholderGamePack.INSTANCE, this::onGameStart);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        HookManager.disposeHandlersFrom(PlaceholderGamePack.INSTANCE);
    }

    private void onGameStart(IGame game) {
        BukkitTask heartbeatTask = getServer().getScheduler().runTaskTimer(this, () -> heartbeat(game), 1L, 1L);

        ((IBukkitTaskManager) game.getTaskManager()).registerTask(heartbeatTask);
    }

    private boolean gameContainsEntity(IGame game, Entity bukkitEntity) {
        if (bukkitEntity instanceof Player player) {
            IGamePlayer gamePlayer = RFMPluginSingleton.getPlugin().getGamePlayer(player.getUniqueId());
            return game.containsPlayer(gamePlayer);
        }
        return false;
    }

    private final Map<UUID, Delayer> heartbeatDelayer = new HashMap<>();
    private void heartbeat(IGame game) {
        for (IGamePlayer alivePlayer : game.getAlivePlayers()) {
            if (!game.getPlayerAbilities(alivePlayer).isMayBeCaught()) {
                continue;
            }
            Player handle = ((IBukkitGamePlayer) alivePlayer).getHandle().orElse(null);
            if (handle != null) {
                final double detectionRange = 50;
                final String invisibleTag = "invisible";
                double nearest = handle.getNearbyEntities(detectionRange, detectionRange, detectionRange)
                        .stream()
                        .filter(it -> it.getType() == EntityType.PLAYER)
                        .filter(it -> gameContainsEntity(game, it))
                        .filter(it -> it.getScoreboardTags().contains(invisibleTag))
                        .filter(it -> ((Player) it).getGameMode() != GameMode.SPECTATOR)
                        .mapToDouble(it -> handle.getLocation().distance(it.getLocation()))
                        .min()
                        .orElse(-1);
                final int maxDist = 50;
                if (nearest >= 0 && nearest <= maxDist) { // or no result
                    int delay = distanceToDelay(nearest);
                    Delayer delayer = heartbeatDelayer.computeIfAbsent(alivePlayer.getUuid(), k -> new Delayer());
                    delayer.setDelay(delay);
                    if (delayer.reached()) {
                        handle.playSound(handle.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.HOSTILE, 1, 1);
                    }
                } else {
                    heartbeatDelayer.remove(alivePlayer.getUuid());
                }
            }
        }
    }

    private int delay1 = 10;
    private int delay2 = 6;
    private int delay3 = 5;
    private int delay4 = 4;

    private int distanceToDelay(double distance) {
        if (distance >= 35) { // [35, 50]
            return delay1; // 10 tick = 2 times / s
        } else if (distance >= 24) { // [24, 35)
            return delay2; // 6 ticks = 3 times / s
        } else if (distance >= 12) { // [12, 24)
            return delay3; // 5 ticks = 4 times / s
        } else { // [0, 12)
            return delay4; // 4 ticks = 5 times / s
        }
    }

    private boolean delay(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        delay1 = Integer.parseInt(args[0]);
        delay2 = Integer.parseInt(args[1]);
        delay3 = Integer.parseInt(args[2]);
        delay4 = Integer.parseInt(args[3]);
        return true;
    }

    private final Set<UUID> executedRNG = new HashSet<>();
    private final Random theRNG = new SecureRandom(); // make the result unpredictable
    private final IntList rngResults = new IntArrayList();
    private int rngMax = 50;
    private boolean rng(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (sender instanceof Player player) {
            if (executedRNG.add(player.getUniqueId())) {
                int rn;
                double p = theRNG.nextDouble();
                if (p >= 0.95) {
                    rn = rngMax;
                } else {
                    rn = theRNG.nextInt(0, rngMax) + 1;
                }
                rngResults.add(rn);
                getLogger().info("Player " + player + " rolled " + rn);

                getServer().getOnlinePlayers()
                        .stream()
                        .filter(it -> RFMPluginSingleton.getPlugin().getGamePlayer(it.getUniqueId()).isOp())
                        .forEach(op -> {
                            op.sendMessage("[DFTG202510] 玩家 " + player + " 摇出了 " + rn);
                            op.sendMessage("[DFTG202510] 当前总和 " + rngResults.intStream().sum());
                        });

                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 1, 1);

                getServer().getScheduler().runTaskLater(this, () -> {
                    doForPreStartRunners((wrapped, handle) -> {
                        player.showTitle(Title.title(Component.empty(), Component.text("抽取结果是 " + rn).color(NamedTextColor.GRAY).decorate(TextDecoration.BOLD)));
                    });
                }, 20L * 5);
            }
        }
        return true;
    }

    private boolean rngMax(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            rngMax = Integer.parseInt(args[0]);
            sender.sendMessage("Set MAX to " + rngMax);
        }
        return true;
    }

    private boolean rngReset(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        executedRNG.clear();
        rngResults.clear();
        return true;
    }

    private boolean rngSumLevel(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 2) {
            _1stSumLevel = Integer.parseInt(args[0]);
            _2ndSumLevel = Integer.parseInt(args[1]);
        }
        return true;
    }

    private int _1stSumLevel;
    private int _2ndSumLevel;
    private boolean rngSum(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        int sum = rngResults.intStream().sum();
        int hrt;
        GameLauncher gameLauncher = RFMPluginSingleton.getPlugin().getGameLauncher();
        if (sum < _1stSumLevel) {
            hrt = 60;
        } else if (sum < _2ndSumLevel) {
            hrt = 30;
        } else {
            IGameTeam team = gameLauncher.getTeamManager()
                    .getTeam(IGameTeam.RUNNER)
                    .orElseThrow(() -> new IllegalArgumentException("Missing default team? Is the implementation break?"));
            final int duration = 30 * 20;
            boolean f = false; // shortcut for false literal
            PotionEffect speedEffect = new PotionEffect(PotionEffectType.SPEED, duration, 2, f, f, f);
            for (UUID member : team.getEntriesView()) {
                Player player = getServer().getPlayer(member);
                if (player != null) {
                    player.addPotionEffect(speedEffect);
                }
            }
            gameLauncher.startGame(RFMPluginSingleton.getPlugin().getObjectResolver().getLevel("minecraft:overworld"));
            return true;
        }
        doForPreStartRunners((wrapped, handle) -> {
            handle.showTitle(Title.title(Component.text("总和是...").color(NamedTextColor.RED).decorate(TextDecoration.BOLD), Component.empty()));
        });
        getServer().getScheduler().runTaskLater(this, () -> {
            doForPreStartRunners((wrapped, handle) -> {
                handle.showTitle(Title.title(Component.text(sum).color(NamedTextColor.RED).decorate(TextDecoration.BOLD), Component.empty()));
            });
            gameLauncher.getInitialDataProvider().setHunterReleaseTime(hrt);
            gameLauncher.startGame(RFMPluginSingleton.getPlugin().getObjectResolver().getLevel("minecraft:overworld"));
        }, 100L);
        return true;
    }

    private void doForPreStartRunners(BiConsumer<IGamePlayer, Player> runnable) {
        IGameTeam team = RFMPluginSingleton.getPlugin().getGameLauncher().getTeamManager()
                .getTeam(IGameTeam.RUNNER)
                .orElseThrow(() -> new IllegalArgumentException("Missing default team? Is the implementation break?"));
        for (UUID member : team.getEntriesView()) {
            IBukkitGamePlayer wrapped = (IBukkitGamePlayer) RFMPluginSingleton.getPlugin().getGamePlayer(member);
            runnable.accept(wrapped, wrapped.getHandle().orElseThrow());
        }
    }

    @EventHandler
    public void ad(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        player.showTitle(Title.title(MiniMessage.miniMessage().deserialize("<rainbow>倒 反 天 罡"),
                Component.text("欢迎！ by SNWCreations").color(NamedTextColor.GREEN)));
    }
}
