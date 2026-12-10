package ru.alphagrief.applications.bot;
import net.dv8tion.jda.api.entities.Role;import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent;import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent;import net.dv8tion.jda.api.hooks.ListenerAdapter;import java.sql.SQLException;import java.util.Map;
public final class RoleSyncListener extends ListenerAdapter {
 private final CoreDatabase db;public RoleSyncListener(CoreDatabase db){this.db=db;}
 @Override public void onGuildMemberRoleAdd(GuildMemberRoleAddEvent e){enqueue(e.getUser().getId(),e.getRoles(),"ADD");}
 @Override public void onGuildMemberRoleRemove(GuildMemberRoleRemoveEvent e){enqueue(e.getUser().getId(),e.getRoles(),"REMOVE");}
 private void enqueue(String user,java.util.List<Role> roles,String action){try{Map<String,String> configured=db.mappings();for(Role role:roles)if(configured.containsKey(role.getId()))db.queueRole(user,role.getId(),action,"discord");}catch(SQLException ex){System.err.println("[AlphaApplications] "+ex.getMessage());}}
}