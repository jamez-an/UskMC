package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;

public enum BossType {

    WITHER_COLOSSO("Wither Colosso", 1024.0, 5000.0, EntityType.WITHER),
    REI_PIGLIN("Rei Piglin", 500.0, 3000.0, EntityType.PIGLIN_BRUTE),
    ILUSIONISTA("O Ilusionista", 200.0, 2000.0, EntityType.ILLUSIONER);

    private final String displayName;
    private final double baseHealth;
    private final double baseReward;
    private final EntityType entityType;

    BossType(String displayName, double baseHealth, double baseReward, EntityType entityType) {
        this.displayName = displayName;
        this.baseHealth = baseHealth;
        this.baseReward = baseReward;
        this.entityType = entityType;
    }

    public String getDisplayName() { return displayName; }
    public double getBaseHealth() { return baseHealth; }
    public double getBaseReward() { return baseReward; }
    public EntityType getEntityType() { return entityType; }

    public RaidBoss createInstance(LivingEntity entity, UskMechanics plugin) {
        switch (this) {
            case WITHER_COLOSSO:
                return new WitherColosso(entity, plugin);
            case REI_PIGLIN:
                return new PiglinKing(entity, plugin);
            case ILUSIONISTA:
                return new Illusionista(entity, plugin);
            default:
                return null;
        }
    }
}
