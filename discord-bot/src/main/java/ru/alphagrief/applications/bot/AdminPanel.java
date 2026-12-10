package ru.alphagrief.applications.bot;

import net.dv8tion.jda.api.entities.*;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.interactions.components.selections.EntitySelectMenu.SelectTarget;
import net.dv8tion.jda.api.interactions.modals.Modal;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import java.sql.SQLException;

public final class AdminPanel extends ListenerAdapter {
    private final Database db;
    private final String adminRoleId;
    public AdminPanel(Database db, String adminRoleId) { this.db=db; this.adminRoleId=adminRoleId; }

    private boolean allowed(Member m) {
        return m != null && (m.isOwner() || m.getRoles().stream().anyMatch(r -> r.getId().equals(adminRoleId)));
    }
    @Override public void onSlashCommandInteraction(SlashCommandInteractionEvent e) {
        if (!e.getName().equals("alphaadmin") && !e.getName().equals("alphamappings")) return;
        if (!allowed(e.getMember())) { e.reply("Недостаточно прав для управления AlphaApplications.").setEphemeral(true).queue(); return; }
        if (e.getName().equals("alphamappings")) {
            try {
                StringBuilder b = new StringBuilder("**Настроенные соответствия:**\n");
                db.mappings().forEach((role, group) -> b.append("<@&").append(role).append("> → `").append(group).append("`\n"));
                e.reply(b.toString()).setEphemeral(true).queue();
            } catch (SQLException ex) { e.reply("Ошибка базы данных: " + ex.getMessage()).setEphemeral(true).queue(); }
            return;
        }
        EntitySelectMenu roles = EntitySelectMenu.create("aa:role", SelectTarget.ROLE)
                .setPlaceholder("Выбери Discord-роль для привязки").setRequiredRange(1,1).build();
        e.reply("**AlphaApplications — управление синхронизацией**\nВыбери Discord-роль. Следующим шагом укажешь группу LuckPerms.")
                .addActionRow(roles)
                .addActionRow(Button.secondary("aa:list", "Показать соответствия"))
                .setEphemeral(true).queue();
    }
    @Override public void onEntitySelectInteraction(net.dv8tion.jda.api.events.interaction.component.EntitySelectInteractionEvent e) {
        if (!e.getComponentId().equals("aa:role")) return;
        if (!allowed(e.getMember())) { e.reply("Недостаточно прав.").setEphemeral(true).queue(); return; }
        Role role = e.getMentions().getRoles().get(0);
        TextInput group = TextInput.create("group", "Группа LuckPerms", TextInputStyle.SHORT)
                .setPlaceholder("Например: helper").setMinLength(1).setMaxLength(64).setRequired(true).build();
        Modal modal = Modal.create("aa:map:" + role.getId(), "Группа LuckPerms для " + role.getName())
                .addComponents(ActionRow.of(group)).build();
        e.replyModal(modal).queue();
    }
    @Override public void onModalInteraction(ModalInteractionEvent e) {
        if (!e.getModalId().startsWith("aa:map:")) return;
        if (!allowed(e.getMember())) { e.reply("Недостаточно прав.").setEphemeral(true).queue(); return; }
        String roleId = e.getModalId().substring("aa:map:".length());
        String group = e.getValue("group").getAsString().trim().toLowerCase();
        if (!group.matches("[a-z0-9_-]{1,64}")) { e.reply("Недопустимое имя группы LuckPerms.").setEphemeral(true).queue(); return; }
        try { db.putMapping(roleId, group); e.reply("Сохранено: <@&" + roleId + "> → `" + group + "`.").setEphemeral(true).queue(); }
        catch (SQLException ex) { e.reply("Не удалось сохранить: " + ex.getMessage()).setEphemeral(true).queue(); }
    }
    @Override public void onStringSelectInteraction(StringSelectInteractionEvent e) {
        if (e.getComponentId().equals("unused")) e.reply("Не используется").setEphemeral(true).queue();
    }
}