package com.usk.login;

import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.apache.logging.log4j.message.Message;

/**
 * O servidor grava no console "Fulano issued server command: /login minhasenha", e outros
 * plugins podem gravar o comando digitado de outro jeito (o UskAssist chegou a logar
 * "[UskAssist] command: /login ..."). Este filtro descarta qualquer linha de log que contenha
 * um dos comandos secretos com barra, em qualquer posição, para a senha não ir parar no
 * latest.log.
 */
final class PasswordLogFilter extends AbstractFilter {
  private final Pattern pattern;

  PasswordLogFilter(Set<String> commands) {
    String names = commands.stream().map(Pattern::quote).collect(Collectors.joining("|"));
    // "/" no começo ou depois de espaço, aspas ou dois-pontos; namespace opcional (plugin:cmd);
    // o nome do comando tem que terminar em espaço ou no fim da linha.
    this.pattern = Pattern.compile(
        "(?:^|[\\s\"':\\[])/(?:[a-z0-9_.\\-]+:)?(?:" + names + ")(?=\\s|$)",
        Pattern.CASE_INSENSITIVE);
  }

  static void install(Set<String> commands) {
    ((Logger) LogManager.getRootLogger()).addFilter(new PasswordLogFilter(commands));
  }

  Result check(String msg) {
    if (msg == null || msg.indexOf('/') < 0) return Result.NEUTRAL;
    return pattern.matcher(msg).find() ? Result.DENY : Result.NEUTRAL;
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
