package com.usk.clans;

public enum EventType {
    PVP_TOURNAMENT("Torneio PvP", "Batalha entre membros do clan"),
    PARKOUR("Parkour", "Percurso de parkour"),
    RACE("Corrida", "Corrida até um destino"),
    CUSTOM("Personalizado", "Evento personalizado");

    private final String displayName;
    private final String description;

    EventType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}