package com.usk.duels;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/** Mensagens do config.yml em MiniMessage. Valores vindos de jogadores entram sempre sem parse. */
final class Msg {
  private final UskDuels plugin;
  private final MiniMessage mm = MiniMessage.miniMessage();
  private String prefix = "";

  Msg(UskDuels plugin) {
    this.plugin = plugin;
  }

  void reload() {
    prefix = plugin.getConfig().getString("messages.prefix", "");
  }

  Component get(String key, TagResolver... resolvers) {
    String raw = plugin.getConfig().getString("messages." + key);
    if (raw == null) raw = "<red>[mensagem " + key + " faltando]";
    return mm.deserialize(raw.replace("<prefix>", prefix), resolvers);
  }

  void send(CommandSender to, String key, TagResolver... resolvers) {
    if (to != null) to.sendMessage(get(key, resolvers));
  }

  static TagResolver p(String name, Object value) {
    return Placeholder.unparsed(name, String.valueOf(value));
  }
}
