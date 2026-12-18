package com.usk.homes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tempo de recarga por jogador e por tipo (tpa, rtp). Fica só em memória. */
public final class Cooldowns {

    private final Map<String, Long> fim = new ConcurrentHashMap<>();

    private static String chave(UUID id, String tipo) {
        return id + ":" + tipo;
    }

    /** Segundos que faltam (arredondado para cima); 0 se já pode usar. */
    public int faltam(UUID id, String tipo) {
        Long t = fim.get(chave(id, tipo));
        if (t == null) return 0;
        long ms = t - System.currentTimeMillis();
        if (ms <= 0) {
            fim.remove(chave(id, tipo));
            return 0;
        }
        return (int) Math.ceil(ms / 1000.0);
    }

    public void iniciar(UUID id, String tipo, int segundos) {
        if (segundos > 0) fim.put(chave(id, tipo), System.currentTimeMillis() + segundos * 1000L);
    }

    public void limpar(UUID id) {
        fim.keySet().removeIf(k -> k.startsWith(id.toString()));
    }
}
