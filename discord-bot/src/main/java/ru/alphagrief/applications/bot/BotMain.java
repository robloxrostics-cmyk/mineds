package ru.alphagrief.applications.bot;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.requests.GatewayIntent;
import java.util.Properties;

public final class BotMain {
 public static void main(String[] args) throws Exception {
  Properties p = Config.load();
  String token = required(p, "token");
  String guildId = required(p, "guild-id");
  String dbPath = p.getProperty("database", "../shared/alphaapplications.db");
  Database panelDb = new Database(dbPath);
  panelDb.initialize();
  CoreDatabase core = new CoreDatabase(dbPath.startsWith("jdbc:") ? dbPath : "jdbc:sqlite:" + java.nio.file.Path.of(dbPath).toAbsolutePath());
  core.migrate();

  JDA jda = JDABuilder.createDefault(token)
   .enableIntents(GatewayIntent.GUILD_MEMBERS)
   .setActivity(Activity.playing("AlphaApplications"))
   .addEventListeners(
    new AdminPanel(panelDb, p.getProperty("admin-role-id", "")),
    new RoleSyncListener(core),
    new CaseCommandListener(core, p.getProperty("staff-role-id", p.getProperty("admin-role-id", "")))
   ).build();
  jda.awaitReady();
  var guild = jda.getGuildById(guildId);
  if (guild == null) throw new IllegalStateException("Discord server not found: " + guildId);

  guild.updateCommands().addCommands(
   Commands.slash("alphaadmin", "Открыть панель AlphaApplications"),
   Commands.slash("alphamappings", "Показать соответствия ролей"),
   Commands.slash("aagenerate-link", "Создать код привязки Minecraft")
    .addOptions(new OptionData(OptionType.USER, "target", "Пользователь Discord", true)),
   Commands.slash("aaapprove", "Одобрить заявку")
    .addOptions(new OptionData(OptionType.INTEGER, "id", "ID заявки", true), new OptionData(OptionType.STRING, "note", "Комментарий", true)),
   Commands.slash("aareject", "Отклонить заявку")
    .addOptions(new OptionData(OptionType.INTEGER, "id", "ID заявки", true), new OptionData(OptionType.STRING, "note", "Причина", true)),
   Commands.slash("aaapply", "Подать заявку")
    .addOptions(new OptionData(OptionType.STRING, "type", "Тип заявки", true).addChoice("Хелпер", "helper").addChoice("Медиа", "media"),
     new OptionData(OptionType.STRING, "answers", "Ответы на вопросы", true)),
   Commands.slash("aacomplaint", "Подать жалобу")
    .addOptions(new OptionData(OptionType.STRING, "target_type", "Тип жалобы", true).addChoice("Игрок", "player").addChoice("Персонал", "staff"),
     new OptionData(OptionType.STRING, "subject", "Discord ID обвиняемого", true), new OptionData(OptionType.STRING, "details", "Подробности", true)),
   Commands.slash("aastaffaction", "Записать дисциплинарное действие")
    .addOptions(new OptionData(OptionType.USER, "target", "Сотрудник", true),
     new OptionData(OptionType.STRING, "action", "Тип действия", true).addChoice("Предупреждение", "WARNING").addChoice("Варн", "WARN").addChoice("Выговор", "REPRIMAND").addChoice("Снятие", "REMOVE"),
     new OptionData(OptionType.STRING, "reason", "Причина", true)),
   Commands.slash("aaappeal", "Подать апелляцию")
    .addOptions(new OptionData(OptionType.INTEGER, "action_id", "ID дисциплинарного действия", true), new OptionData(OptionType.STRING, "details", "Текст апелляции", true)),
   Commands.slash("aacasehistory", "История дисциплинарных действий")
    .addOptions(new OptionData(OptionType.USER, "target", "Игрок или сотрудник", true))
  ).queue();
  new MinecraftRoleSyncWorker(dbPath, guildId, jda).start();
  System.out.println("AlphaApplications bot started.");
 }
 private static String required(Properties p, String key) {
  String v = p.getProperty(key, "").trim();
  if (v.isEmpty() || v.startsWith("PUT_")) throw new IllegalStateException("Заполни " + key + " в config.yml");
  return v;
 }
}