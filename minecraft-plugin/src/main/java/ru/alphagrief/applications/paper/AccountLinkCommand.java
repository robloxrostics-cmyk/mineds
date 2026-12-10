package ru.alphagrief.applications.paper;
import org.bukkit.command.*;import org.bukkit.entity.Player;
public final class AccountLinkCommand implements CommandExecutor {
 private final AlphaApplicationsPlugin plugin;AccountLinkCommand(AlphaApplicationsPlugin p){plugin=p;}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p)){sender.sendMessage("Только игрок может выполнить эту команду.");return true;}if(args.length!=1){p.sendMessage("§6AlphaApplications §8» §7Использование: /aalink <код>");return true;}try{String id=plugin.consumeLink(args[0],p.getUniqueId(),p.getName());if(id==null)p.sendMessage("§cКод неверный или истёк.");else p.sendMessage("§aАккаунт Minecraft подтверждён!");}catch(Exception e){p.sendMessage("§cОшибка подтверждения. Обратись к администрации.");plugin.getLogger().warning(e.getMessage());}return true;}
}