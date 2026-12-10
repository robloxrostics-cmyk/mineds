package ru.alphagrief.applications.bot;
import net.dv8tion.jda.api.JDA;import net.dv8tion.jda.api.JDABuilder;import net.dv8tion.jda.api.entities.Activity;import net.dv8tion.jda.api.interactions.commands.build.Commands;import net.dv8tion.jda.api.requests.GatewayIntent;import java.util.Properties;
public final class BotMain {
 public static void main(String[] args)throws Exception{
 Properties p=Config.load();String token=required(p,"token"),guildId=required(p,"guild-id");
 String dbPath=p.getProperty("database","../shared/alphaapplications.db");
 Database panelDb=new Database(dbPath);panelDb.initialize();
 CoreDatabase core=new CoreDatabase(dbPath.startsWith("jdbc:")?dbPath:"jdbc:sqlite:"+java.nio.file.Path.of(dbPath).toAbsolutePath());core.migrate();
 JDA jda=JDABuilder.createDefault(token).enableIntents(GatewayIntent.GUILD_MEMBERS).setActivity(Activity.playing("AlphaApplications"))
 .addEventListeners(new AdminPanel(panelDb,p.getProperty("admin-role-id","")),new RoleSyncListener(core)).build();
 jda.awaitReady();var guild=jda.getGuildById(guildId);if(guild==null)throw new IllegalStateException("Discord server not found: "+guildId);
 guild.updateCommands().addCommands(Commands.slash("alphaadmin","Открыть панель AlphaApplications"),Commands.slash("alphamappings","Показать соответствия ролей")).queue();
 System.out.println("AlphaApplications bot started. Domain tables migrated.");
 }
 private static String required(Properties p,String key){String v=p.getProperty(key,"").trim();if(v.isEmpty()||v.startsWith("PUT_"))throw new IllegalStateException("Заполни "+key+" в config.yml");return v;}
}