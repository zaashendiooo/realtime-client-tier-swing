package model.auth;

/**
 * Peran pengguna (RBAC) pada sistem ComPOS Kopi Kenangan.
 */
public enum Role {
    KASIR("KASIR", "Kasir"),
    BARISTA("BARISTA", "Barista"),
    MANAGER("MANAGER", "Manager");

    private final String badgeLabel;
    private final String displayName;

    Role(String badgeLabel, String displayName) {
        this.badgeLabel = badgeLabel;
        this.displayName = displayName;
    }

    public String getBadgeLabel() {
        return badgeLabel;
    }

    public String getDisplayName() {
        return displayName;
    }
}
