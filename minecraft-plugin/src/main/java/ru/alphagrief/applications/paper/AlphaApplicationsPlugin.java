package ru.alphagrief.applications.paper;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.node.Node;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import java.nio.file.Path;
import java.sql.*;
import java.util.UUID;

public final class AlphaApplicationsPlugin extends JavaPlugin {
    private LuckPerms luckPerms;
    private String dbUrl;

    @Override public void onEnable() {
        saveDefaultConfig();
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            getLogger().severe("LuckPerms не найден! Плагин отключается.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }
        luckPerms = Bukkit.getServicesManager().load(LuckPerms.class);
        if (luckPerms == null) { getLogger().severe("Не удалось подключить LuckPerms API."); Bukkit.getPluginManager().disablePlugin(this); return; }
        dbUrl = "jdbc:sqlite:" + Path.of(getConfig().getString("database")).toAbsolutePath();
        try (Connection c = DriverManager.getConnection(dbUrl); Statement s = c.createStatement()) {
            s.execute("PRAGMA journal_mode=WAL");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS role_mappings (discord_role_id TEXT PRIMARY KEY, luckperms_group TEXT NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS sync_queue (id INTEGER PRIMARY KEY AUTOINCREMENT, discord_user_id TEXT NOT NULL, discord_role_id TEXT NOT NULL, action TEXT NOT NULL, source TEXT NOT NULL, created_at INTEGER NOT NULL DEFAULT (unixepoch()), processed INTEGER NOT NULL DEFAULT 0)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS player_links (discord_user_id TEXT PRIMARY KEY, minecraft_uuid TEXT NOT NULL)");
        } catch (SQLException ex) { getLogger().severe("Ошибка БД: " + ex.getMessage()); Bukkit.getPluginManager().disablePlugin(this); return; }
        long interval = Math.max(2, getConfig().getLong("sync-interval-seconds", 5));
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, this::processQueue, 40L, interval * 20L);
        getCommand("alphaapplications").setExecutor((sender, command, label, args) -> {
            sender.sendMessage("§6AlphaApplications §8» §7Синхронизация ролей настроена через Discord-админку.");
            return true;
        });
        getLogger().info("AlphaApplications enabled.");
    }

    private void processQueue() {
        try (Connection c = DriverManager.getConnection(dbUrl);
             PreparedStatement q = c.prepareStatement("SELECT id,discord_user_id,discord_role_id,action FROM sync_queue WHERE processed=0 AND source='discord' ORDER BY id LIMIT 100");
             ResultSet rs = q.executeQuery()) {
            while (rs.next()) {
                long id=rs.getLong("id"); String discordId=rs.getString("discord_user_id");
                String roleId=rs.getString("discord_role_id"); String action=rs.getString("action");
                String group = mapping(roleId);
                if (group == null) { mark(c,id); continue; }
                String uuid = linkedUuid(discordId);
                if (uuid == null) { getLogger().warning("Нет привязки Discord/Minecraft для Discord ID " + discordId); mark(c,id); continue; }
                Bukkit.getScheduler().runTask(this, () -> applyLuckPerms(uuid, group, action));
                mark(c,id);
            }
        } catch (Exception ex) { getLogger().warning("Ошибка обработки очереди: " + ex.getMessage()); }
    }
    private String mapping(String roleId) throws SQLException {
        try (Connection c=DriverManager.getConnection(dbUrl); PreparedStatement p=c.prepareStatement("SELECT luckperms_group FROM role_mappings WHERE discord_role_id=?")) {
            p.setString(1,roleId); try(ResultSet r=p.executeQuery()){return r.next()?r.getString(1):null;}
        }
    }
    private String linkedUuid(String discordId) throws SQLException {
        try (Connection c=DriverManager.getConnection(dbUrl); PreparedStatement p=c.prepareStatement("SELECT minecraft_uuid FROM player_links WHERE discord_user_id=?")) {
            p.setString(1,discordId); try(ResultSet r=p.executeQuery()){return r.next()?r.getString(1):null;}
        }
    }
    private void applyLuckPerms(String uuidText, String groupName, String action) {
        try {
            UUID uuid=UUID.fromString(uuidText);
            luckPerms.getUserManager().loadUser(uuid).thenAccept(user -> {
                var group=luckPerms.getGroupManager().getGroup(groupName);
                if(group==null){getLogger().warning("Группа LuckPerms не найдена: "+groupName);return;}
                Node node=Node.builder("group."+groupName).build();
                if(action.equalsIgnoreCase("ADD")) user.data().add(node); else user.data().remove(node);
                luckPerms.getUserManager().saveUser(user);
            });
        } catch (Exception ex) { getLogger().warning("Не удалось изменить группу: "+ex.getMessage()); }
    }
    private void mark(Connection c,long id) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("UPDATE sync_queue SET processed=1 WHERE id=?")){p.setLong(1,id);p.executeUpdate();}
    }
}