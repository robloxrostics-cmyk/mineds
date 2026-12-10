package ru.alphagrief.applications.bot;

import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import java.sql.*;
import java.util.Objects;

/** Slash command handlers. Staff-only operations are guarded server-side on every call. */
public final class CaseCommandListener extends ListenerAdapter {
 private final CoreDatabase db;private final String staffRoleId;
 public CaseCommandListener(CoreDatabase db,String staffRoleId){this.db=db;this.staffRoleId=staffRoleId;}
 private boolean staff(Member m){return m!=null&&(m.isOwner()||m.getRoles().stream().anyMatch(r->r.getId().equals(staffRoleId)));}
 @Override public void onSlashCommandInteraction(SlashCommandInteractionEvent e){
  try{
   switch(e.getName()){
    case "aaapply" -> apply(e);
    case "aagenerate-link" -> generateLink(e);
    case "aaapprove" -> decideApplication(e,true);
    case "aareject" -> decideApplication(e,false);
    case "aacomplaint" -> complaint(e);
    case "aastaffaction" -> staffAction(e);
    case "aaappeal" -> appeal(e);
    case "aacasehistory" -> history(e);
    default -> { }
   }
  }catch(Exception ex){if(e.isAcknowledged())e.getHook().sendMessage("Ошибка обработки. Обратись к администрации.").setEphemeral(true).queue();else e.reply("Ошибка обработки. Обратись к администрации.").setEphemeral(true).queue();System.err.println("[AlphaApplications] "+ex.getMessage());}
 }

 private void generateLink(SlashCommandInteractionEvent e)throws Exception{
  if(!staff(e.getMember())){e.reply("Недостаточно прав.").setEphemeral(true).queue();return;}
  String target=Objects.requireNonNull(e.getOption("target")).getAsUser().getId();
  String code=Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(100000,999999));
  db.createLinkCode(code,target,System.currentTimeMillis()/1000+600);
  e.getJDA().retrieveUserById(target).queue(user->user.openPrivateChannel().queue(ch->ch.sendMessage("Для подтверждения Minecraft-аккаунта зайди на сервер и введи /aalink "+code+". Код действует 10 минут.").queue(),err->e.getHook().sendMessage("Не удалось отправить ЛС пользователю.").setEphemeral(true).queue()));
  e.reply("Код создан и отправляется пользователю в ЛС.").setEphemeral(true).queue();
 }
 private void decideApplication(SlashCommandInteractionEvent e,boolean accepted)throws SQLException{
  if(!staff(e.getMember())){e.reply("Недостаточно прав.").setEphemeral(true).queue();return;}
  long id=Objects.requireNonNull(e.getOption("id")).getAsLong();
  String note=Objects.requireNonNull(e.getOption("note")).getAsString();
  db.setApplicationReview(id,e.getUser().getId(),accepted?"ACCEPTED":"REJECTED",note);
  db.audit(e.getUser().getId(),accepted?"APPLICATION_ACCEPTED":"APPLICATION_REJECTED",Long.toString(id),note);
  e.reply("Заявка #"+id+" "+(accepted?"одобрена":"отклонена")+".").setEphemeral(true).queue();
 }
 private void apply(SlashCommandInteractionEvent e)throws SQLException{
  String kind=Objects.requireNonNull(e.getOption("type")).getAsString();
  String answers=Objects.requireNonNull(e.getOption("answers")).getAsString();
  if(!kind.equals("helper")&&!kind.equals("media")){e.reply("Тип заявки должен быть helper или media.").setEphemeral(true).queue();return;}
  long id=db.createApplication(e.getUser().getId(),kind,null,answers);
  e.reply("Заявка #"+id+" сохранена. Администратор проверит её; ИИ не принимает кадровых решений.").setEphemeral(true).queue();
 }
 private void complaint(SlashCommandInteractionEvent e)throws SQLException{
  String type=Objects.requireNonNull(e.getOption("target_type")).getAsString();
  String subject=Objects.requireNonNull(e.getOption("subject")).getAsString();
  String body=Objects.requireNonNull(e.getOption("details")).getAsString();
  boolean confidential=type.equals("staff");
  long id=db.createComplaint(e.getUser().getId(),subject,type,body,confidential);
  e.reply("Жалоба #"+id+" принята. "+(confidential?"Она помечена как конфиденциальная и не должна быть доступна обвинённому сотруднику.":"Её рассмотрит модерация.")).setEphemeral(true).queue();
 }
 private void staffAction(SlashCommandInteractionEvent e)throws SQLException{
  if(!staff(e.getMember())){e.reply("Недостаточно прав.").setEphemeral(true).queue();return;}
  String target=Objects.requireNonNull(e.getOption("target")).getAsUser().getId();
  String type=Objects.requireNonNull(e.getOption("action")).getAsString();
  String reason=Objects.requireNonNull(e.getOption("reason")).getAsString();
  if(!java.util.Set.of("WARNING","WARN","REPRIMAND","REMOVE").contains(type)){e.reply("Неизвестный тип действия.").setEphemeral(true).queue();return;}
  long id=db.addStaffAction(target,e.getUser().getId(),type,reason,null);db.audit(e.getUser().getId(),"STAFF_ACTION",target,type+": "+reason);
  e.reply("Дисциплинарное действие #"+id+" записано в историю.").setEphemeral(true).queue();
 }
 private void appeal(SlashCommandInteractionEvent e)throws SQLException{
  long action=Objects.requireNonNull(e.getOption("action_id")).getAsLong();
  String body=Objects.requireNonNull(e.getOption("details")).getAsString();
  try(Connection c=DriverManager.getConnection("jdbc:sqlite:../shared/alphaapplications.db");PreparedStatement p=c.prepareStatement("INSERT INTO appeals(action_id,author_id,body) VALUES(?,?,?)")){p.setLong(1,action);p.setString(2,e.getUser().getId());p.setString(3,body);p.executeUpdate();}
  e.reply("Апелляция зарегистрирована.").setEphemeral(true).queue();
 }
 private void history(SlashCommandInteractionEvent e)throws SQLException{
  if(!staff(e.getMember())){e.reply("Недостаточно прав.").setEphemeral(true).queue();return;}
  String target=Objects.requireNonNull(e.getOption("target")).getAsUser().getId();
  StringBuilder out=new StringBuilder("История дисциплинарных действий для <@").append(target).append(">:\n");
  try(Connection c=DriverManager.getConnection("jdbc:sqlite:../shared/alphaapplications.db");PreparedStatement p=c.prepareStatement("SELECT id,action_type,reason,created_at FROM staff_actions WHERE target_id=? ORDER BY id DESC LIMIT 15")){p.setString(1,target);try(ResultSet r=p.executeQuery()){while(r.next())out.append("#").append(r.getLong(1)).append(" — ").append(r.getString(2)).append(": ").append(r.getString(3)).append("\n");}}
  e.reply(out.toString()).setEphemeral(true).queue();
 }
}