package com.usk.clans;

public enum Role {
    OWNER(6),
    CO_LEADER(5),
    MODERATOR(4),
    TRUSTED(3),
    MEMBER(2),
    RECRUIT(1);

    private final int weight;

    Role(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public boolean isAtLeast(Role role) {
        return this.weight >= role.getWeight();
    }
}
