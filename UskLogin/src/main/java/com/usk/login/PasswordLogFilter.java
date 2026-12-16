package com.usk.login;

import java.util.Locale;
import java.util.Set;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.apache.logging.log4j.message.Message;

/**
 * O servidor grava no console "Fulano issued server command: /login minhasenha".
 * Este filtro troca essas linhas por nada, para a senha não ir parar no latest.log.
 */
final class PasswordLogFilter extends AbstractFilter {
  private static final String MARK = "issued server command: /";
  private final Set<String> commands;

  PasswordLogFilter(Set<String> commands) {
    this.commands = commands;
  }

  static void install(Set<String> commands) {
    ((Logger) LogManager.getRootLogger()).addFilter(new PasswordLogFilter(commands));
  }

  private Result check(String msg) {
    if (msg == null) return Result.NEUTRAL;
    int i = msg.indexOf(MARK);
    if (i < 0) return Result.NEUTRAL;
    String rest = msg.substring(i + MARK.length()).toLowerCase(Locale.ROOT);
    int space = rest.indexOf(' ');
    String cmd = space < 0 ? rest : rest.substring(0, space);
    int colon = cmd.indexOf(':');
    if (colon >= 0) cmd = cmd.substring(colon + 1);
    return commands.contains(cmd) ? Result.DENY : Result.NEUTRAL;
  }

  @Override
  public Result filter(LogEvent event) {
    return event.getMessage() == null ? Result.NEUTRAL : check(event.getMessage().getFormattedMessage());
  }

  @Override
  public Result filter(Logger logger, Level level, Marker marker, Message msg, Throwable t) {
    return msg == null ? Result.NEUTRAL : check(msg.getFormattedMessage());
  }

  @Override
  public Result filter(Logger logger, Level level, Marker marker, String msg, Object... params) {
    return check(msg);
  }

  @Override
  public Result filter(Logger logger, Level level, Marker marker, Object msg, Throwable t) {
    return msg == null ? Result.NEUTRAL : check(msg.toString());
  }
}
