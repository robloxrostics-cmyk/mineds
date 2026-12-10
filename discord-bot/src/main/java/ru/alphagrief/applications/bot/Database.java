package ru.alphagrief.applications.bot;

import java.nio.file.*;
import java.sql.*;
import java.util.*;

public final class Database {
    private final String url;
    public Database(String path) { this.url = "jdbc:sqlite:" + Path.of(path).toAbsolutePath(); }
    public void initialize() throws SQLException {
        try (Connection c = DriverManager.getConnection(url); Statement s = c.createStatement()) {
            s.execute("PRAGMA journal_mode=WAL");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS role_mappings (discord_role_id TEXT PRIMARY KEY, luckperms_group TEXT NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS sync_queue (id INTEGER PRIMARY KEY AUTOINCREMENT, discord_user_id TEXT NOT NULL, discord_role_id TEXT NOT NULL, action TEXT NOT NULL, source TEXT NOT NULL, created_at INTEGER NOT NULL DEFAULT (unixepoch()), processed INTEGER NOT NULL DEFAULT 0)");
        }
    }
    public void putMapping(String roleId, String group) throws SQLException {
        try (Connection c = DriverManager.getConnection(url); PreparedStatement p = c.prepareStatement(
                "INSERT INTO role_mappings(discord_role_id,luckperms_group) VALUES(?,?) ON CONFLICT(discord_role_id) DO UPDATE SET luckperms_group=excluded.luckperms_group")) {
            p.setString(1, roleId); p.setString(2, group); p.executeUpdate();
        }
    }
    public Map<String,String> mappings() throws SQLException {
        Map<String,String> out = new LinkedHashMap<>();
        try (Connection c = DriverManager.getConnection(url); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT discord_role_id,luckperms_group FROM role_mappings ORDER BY discord_role_id")) {
            while (r.next()) out.put(r.getString(1), r.getString(2));
        }
        return out;
    }
}