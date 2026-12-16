package com.usk.login;

import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.Bukkit;

/** Pergunta ao Floodgate, por reflexão, se o jogador entrou pelo Bedrock. Sem Floodgate, sempre false. */
final class FloodgateHook {
  private final Object api;
  private final Method isFloodgatePlayer;

  private FloodgateHook(Object api, Method isFloodgatePlayer) {
    this.api = api;
    this.isFloodgatePlayer = isFloodgatePlayer;
  }

  static FloodgateHook detect() {
    if (Bukkit.getPluginManager().getPlugin("floodgate") == null) return new FloodgateHook(null, null);
    try {
      Class<?> cls = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
      Object api = cls.getMethod("getInstance").invoke(null);
      Method m = cls.getMethod("isFloodgatePlayer", UUID.class);
      return new FloodgateHook(api, m);
    } catch (ReflectiveOperationException | LinkageError e) {
      return new FloodgateHook(null, null);
    }
  }

  boolean available() {
    return api != null;
  }

  boolean isBedrock(UUID uuid) {
    if (api == null) return false;
    try {
      return Boolean.TRUE.equals(isFloodgatePlayer.invoke(api, uuid));
    } catch (ReflectiveOperationException e) {
      return false;
    }
  }
}
