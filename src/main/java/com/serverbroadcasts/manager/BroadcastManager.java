package com.serverbroadcasts.manager;

import com.serverbroadcasts.ServerBroadcasts;
import com.serverbroadcasts.model.BroadcastMessage;
import com.serverbroadcasts.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Owns the scheduled broadcast timer and the currently-loaded list of
 * enabled broadcasts. Also responsible for actually sending a broadcast
 * to every online player (and the console), including optional
 * PlaceholderAPI expansion.
 * <p>
 * Call {@link #reload()} whenever the config changes; this reloads the
 * broadcast list from disk and restarts the timer with the current
 * interval/enabled settings. Call {@link #cancel()} on plugin disable.
 */
public final class BroadcastManager {

    private final ServerBroadcasts plugin;
    private List<BroadcastMessage> broadcasts = Collections.emptyList();
    private BukkitTask task;
    private int cursor = 0;
    private boolean placeholderApiEnabled;

    public BroadcastManager(ServerBroadcasts plugin) {
        this.plugin = plugin;
    }

    /**
     * Reloads broadcasts from the plugin's current in-memory config and
     * restarts the scheduled timer to reflect any changed settings.
     * Does NOT read the file from disk itself — call
     * {@link org.bukkit.plugin.java.JavaPlugin#reloadConfig()} first if you
     * want to pick up changes made directly to config.yml.
     */
    public void reload() {
        loadBroadcasts();
        restartTimer();
    }

    /** Cancels the scheduled task, if running. Safe to call multiple times. */
    public void cancel() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /**
     * Flips {@code settings.enabled}, persists it to disk, and restarts the
     * timer accordingly.
     *
     * @return the new enabled state
     */
    public boolean toggle() {
        boolean newState = !plugin.getConfig().getBoolean("settings.enabled", true);
        plugin.getConfig().set("settings.enabled", newState);
        plugin.saveConfig();
        restartTimer();
        return newState;
    }

    /**
     * Immediately sends the broadcast with the given id, bypassing the timer.
     *
     * @param id the broadcast's configured id (case-insensitive)
     * @return true if a broadcast with that id was found and sent
     */
    public boolean sendById(String id) {
        for (BroadcastMessage message : broadcasts) {
            if (message.id().equalsIgnoreCase(id)) {
                send(message);
                return true;
            }
        }
        return false;
    }

    /** @return the ids of every currently enabled broadcast, in config order */
    public List<String> getBroadcastIds() {
        return broadcasts.stream().map(BroadcastMessage::id).collect(Collectors.toList());
    }

    // -----------------------------------------------------------------
    //  Internals
    // -----------------------------------------------------------------

    private void loadBroadcasts() {
        placeholderApiEnabled = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");

        List<Map<?, ?>> rawList = plugin.getConfig().getMapList("broadcasts");
        List<BroadcastMessage> loaded = new ArrayList<>();

        for (Map<?, ?> raw : rawList) {
            Object idObj = raw.get("id");
            String id = idObj != null ? String.valueOf(idObj) : "broadcast-" + loaded.size();

            Object enabledObj = raw.get("enabled");
            boolean enabled = enabledObj == null || Boolean.parseBoolean(String.valueOf(enabledObj));

            List<String> lines = new ArrayList<>();
            Object linesObj = raw.get("lines");
            if (linesObj instanceof List<?> rawLines) {
                for (Object line : rawLines) {
                    lines.add(String.valueOf(line));
                }
            }

            if (enabled && !lines.isEmpty()) {
                loaded.add(new BroadcastMessage(id, List.copyOf(lines)));
            }
        }

        this.broadcasts = List.copyOf(loaded);
        this.cursor = 0;
    }

    private void restartTimer() {
        cancel();

        if (!plugin.getConfig().getBoolean("settings.enabled", true) || broadcasts.isEmpty()) {
            return;
        }

        int intervalSeconds = Math.max(1, plugin.getConfig().getInt("settings.interval-seconds", 300));
        long intervalTicks = intervalSeconds * 20L;

        task = Bukkit.getScheduler().runTaskTimer(plugin, this::sendNextScheduled, intervalTicks, intervalTicks);
    }

    private void sendNextScheduled() {
        if (broadcasts.isEmpty()) {
            return;
        }

        BroadcastMessage message;
        if (plugin.getConfig().getBoolean("settings.random-order", false)) {
            message = broadcasts.get(ThreadLocalRandom.current().nextInt(broadcasts.size()));
        } else {
            if (cursor >= broadcasts.size()) {
                cursor = 0;
            }
            message = broadcasts.get(cursor++);
        }

        send(message);
    }

    /**
     * Sends a single broadcast to every online player and the console.
     * Global {@code {placeholder}} tokens are substituted first, then, if
     * PlaceholderAPI is installed, {@code %placeholder%} tokens are expanded
     * per-recipient before the line is colorized and sent.
     */
    private void send(BroadcastMessage message) {
        Map<String, String> globals = buildGlobalPlaceholders();

        List<CommandSender> recipients = new ArrayList<>(Bukkit.getOnlinePlayers());
        recipients.add(Bukkit.getConsoleSender());

        for (CommandSender recipient : recipients) {
            for (String rawLine : message.lines()) {
                String text = applyGlobalPlaceholders(rawLine, globals);

                if (placeholderApiEnabled && recipient instanceof Player player) {
                    text = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
                }

                recipient.sendMessage(MessageUtil.parse(text));
            }
        }
    }

    private Map<String, String> buildGlobalPlaceholders() {
        Map<String, String> map = new HashMap<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("placeholders");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                map.put(key, section.getString(key, ""));
            }
        }
        return map;
    }

    private String applyGlobalPlaceholders(String line, Map<String, String> placeholders) {
        String result = line;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }
}
