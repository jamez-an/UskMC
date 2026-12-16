package com.usk.clans.update;

public enum UpdateType {

    MEMBER_JOIN("members"),
    MEMBER_LEAVE("members"),
    MEMBER_KICK("members"),
    MEMBER_PROMOTE("members"),
    MEMBER_DEMOTE("members"),
    LEADER_TRANSFER("members"),

    BANK_DEPOSIT("bank"),
    BANK_WITHDRAW("bank"),
    BANK_PURCHASE("bank"),
    BANK_PAYMENT("bank"),

    BEACON_UPGRADE("beacon"),
    BEACON_LEVEL_CHANGE("beacon"),
    BEACON_MOVE("beacon"),
    BEACON_DESTROY("beacon"),
    BEACON_RECOVER("beacon"),

    WAR_STARTED("wars"),
    WAR_ACCEPTED("wars"),
    WAR_DECLINED("wars"),
    WAR_VICTORY("wars"),
    WAR_DEFEAT("wars"),
    WAR_DRAW("wars"),
    WAR_ENDED("wars"),

    RAID_STARTED("raids"),
    RAID_ENDED("raids"),
    RAID_BEACON_DESTROYED("raids"),
    RAID_DEFENSE_SUCCESS("raids"),
    RAID_RESOURCES_STOLEN("raids"),
    RAID_INVADERS_REPELLED("raids"),

    ADMIN_NAME_CHANGE("administration"),
    ADMIN_TAG_CHANGE("administration"),
    ADMIN_DESC_CHANGE("administration"),
    ADMIN_PERMISSIONS_CHANGE("administration"),
    ADMIN_INVITE_SENT("administration"),
    ADMIN_INVITE_ACCEPTED("administration");

    private final String category;

    UpdateType(String category) {
        this.category = category;
    }

    public String getCategory() {
        return category;
    }
}
