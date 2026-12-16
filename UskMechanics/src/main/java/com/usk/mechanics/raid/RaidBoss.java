package com.usk.mechanics.raid;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public interface RaidBoss {

    LivingEntity getEntity();

    void tick();

    void onDamage(EntityDamageByEntityEvent event);

    void onDeath();

    void cleanup();
}
