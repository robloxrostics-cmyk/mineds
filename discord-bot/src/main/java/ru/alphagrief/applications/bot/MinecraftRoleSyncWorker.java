package ru.alphagrief.applications.bot;
import net.dv8tion.jda.api.JDA;import net.dv8tion.jda.api.entities.Role;import java.sql.*;import java.util.concurrent.*;
/** Delivers Minecraft-originated queue entries to Discord. Queue rows are idempotent and retried. */
public final class MinecraftRoleSyncWorker implements AutoCloseable {
 private final String url,guildId;private final JDA jda;private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
 public MinecraftRoleSyncWorker(String url,String guildId,JDA jda){this.url=url.startsWith("jdbc:")?url:"jdbc:sqlite:"+java.nio.file.Path.of(url).toAbsolutePath();this.guildId=guildId;this.jda=jda;}
 public void start(){timer.scheduleWithFixedDelay(this::drain,5,5,TimeUnit.SECONDS);}
 private void drain(){var guild=jda.getGuildById(guildId);if(guild==null)return;
  try(Connection c=DriverManager.getConnection(url);PreparedStatement q=c.prepareStatement("SELECT id,discord_user_id,discord_role_id,action FROM sync_queue WHERE processed=0 AND source='minecraft' AND attempts<8 ORDER BY id LIMIT 30");ResultSet r=q.executeQuery()){
   while(r.next()){long id=r.getLong(1);String user=r.getString(2),roleId=r.getString(3),action=r.getString(4);Role role=guild.getRoleById(roleId);if(role==null){mark(c,id,"Discord role missing");continue;}
    guild.retrieveMemberById(user).queue(member->{if(action.equals("ADD"))guild.addRoleToMember(member,role).queue(ok->markAsync(id,null),err->markAsync(id,err.getMessage()));else guild.removeRoleFromMember(member,role).queue(ok->markAsync(id,null),err->markAsync(id,err.getMessage()));},err->markAsync(id,err.getMessage()));
   }
  }catch(Exception e){System.err.println("[AlphaApplications] Minecraft sync worker: "+e.getMessage());}
 }
 private void markAsync(long id,String error){try(Connection c=DriverManager.getConnection(url)){mark(c,id,error);}catch(Exception e){System.err.println(e.getMessage());}}
 private void mark(Connection c,long id,String error)throws SQLException{try(PreparedStatement p=c.prepareStatement("UPDATE sync_queue SET processed=?,attempts=attempts+1,last_error=? WHERE id=?")){p.setInt(1,error==null?1:0);p.setString(2,error);p.setLong(3,id);p.executeUpdate();}}
 @Override public void close(){timer.shutdownNow();}
}