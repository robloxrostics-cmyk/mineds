package ru.alphagrief.applications.paper;
import net.luckperms.api.LuckPerms;import net.luckperms.api.event.user.UserDataRecalculateEvent;import org.bukkit.plugin.java.JavaPlugin;import java.sql.*;import java.util.*;
/** Watches effective LuckPerms group changes and queues the matching Discord role. */
public final class LuckPermsSyncListener {
 private final JavaPlugin plugin;private final String url;
 public LuckPermsSyncListener(JavaPlugin plugin,LuckPerms api,String url){this.plugin=plugin;this.url=url;
  api.getEventBus().subscribe(plugin,UserDataRecalculateEvent.class,event->sync(event.getUser().getUniqueId().toString(),event.getUser().getPrimaryGroup(),event.getUser().getInheritedGroups(event.getUser().getQueryOptions()).stream().map(g->g.getName()).collect(java.util.stream.Collectors.toSet())));
 }
 private void sync(String uuid,String primary,Set<String> groups){
  try(Connection c=DriverManager.getConnection(url)){
   String discord=null;try(PreparedStatement p=c.prepareStatement("SELECT discord_user_id FROM player_links WHERE minecraft_uuid=?")){p.setString(1,uuid);try(ResultSet r=p.executeQuery()){if(r.next())discord=r.getString(1);}}
   if(discord==null)return;
   try(PreparedStatement p=c.prepareStatement("SELECT discord_role_id,luckperms_group FROM role_mappings");ResultSet r=p.executeQuery()){
    while(r.next()){String role=r.getString(1),group=r.getString(2);String state=groups.contains(group)||primary.equalsIgnoreCase(group)?"ADD":"REMOVE";String previous=null;
     try(PreparedStatement q=c.prepareStatement("SELECT state FROM role_sync_state WHERE discord_user_id=? AND discord_role_id=?")){q.setString(1,discord);q.setString(2,role);try(ResultSet x=q.executeQuery()){if(x.next())previous=x.getString(1);}}
     if(!state.equals(previous)){
      try(PreparedStatement q=c.prepareStatement("INSERT INTO role_sync_state(discord_user_id,discord_role_id,state) VALUES(?,?,?) ON CONFLICT(discord_user_id,discord_role_id) DO UPDATE SET state=excluded.state")){q.setString(1,discord);q.setString(2,role);q.setString(3,state);q.executeUpdate();}
      try(PreparedStatement q=c.prepareStatement("INSERT INTO sync_queue(discord_user_id,discord_role_id,action,source) VALUES(?,?,?,'minecraft')")){q.setString(1,discord);q.setString(2,role);q.setString(3,state);q.executeUpdate();}
     }
    }
   }
  }catch(Exception e){plugin.getLogger().warning("LuckPerms -> Discord sync: "+e.getMessage());}
 }
}