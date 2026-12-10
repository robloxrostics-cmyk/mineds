package ru.alphagrief.applications.bot;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.requests.GatewayIntent;
import java.util.Properties;

public final class BotMain {
    public static void main(String[] args) throws Exception {
        Properties p = Config.load();
        String token = required(p, "token");
        String guildId = required(p, "guild-id");
        Database db = new Database(p.getProperty("database", "../shared/alphaapplications.db"));
        db.initialize();

        JDA jda = JDABuilder.createDefault(token)
                .enableIntents(GatewayIntent.GUILD_MEMBERS)
                .setActivity(Activity.playing("AlphaApplications"))
                .addEventListeners(new AdminPanel(db, p.getProperty("admin-role-id", "")))
                .build();
        jda.awaitReady();
        var guild = jda.getGuildById(guildId);
        if (guild == null) throw new IllegalStateException("Discord server not found: " + guildId);
        guild.updateCommands().addCommands(
                Commands.slash("alphaadmin", "Открыть панель AlphaApplications"),
                Commands.slash("alphamappings", "Показать настроенные соответствия ролей")
        ).queue();
        System.out.println("AlphaApplications Discord bot started.");
    }
    private static String required(Properties p, String key) {
        String v = p.getProperty(key, "").trim();
        if (v.isEmpty() || v.startsWith("PUT_")) throw new IllegalStateException("Заполни " + key + " в config.yml");
        return v;
    }
}