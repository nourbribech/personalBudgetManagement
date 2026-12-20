package com.example.gestion.User;

public enum UserRole {
    USER("Utilisateur"),
    ADMIN("Administrateur");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }

    /** Maps the value stored in the database ("ADMIN", "ADMINISTRATOR", "USER"...) to a role. */
    public static UserRole fromString(String value) {
        if (value == null) return USER;
        String v = value.trim().toUpperCase();
        return (v.equals("ADMIN") || v.equals("ADMINISTRATOR")) ? ADMIN : USER;
    }

    @Override
    public String toString() { return displayName; }
}
