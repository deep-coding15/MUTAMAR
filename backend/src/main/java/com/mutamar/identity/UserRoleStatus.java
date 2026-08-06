package com.mutamar.identity;

public enum UserRoleStatus {
    // 1. Les constantes en premier (obligatoire en Java)
    PENDING("PENDING", "Pending"), 
    ACTIVE("ACTIVE", "Active"), 
    REVOKED("REVOKED", "Revoked"), 
    DECLINED("DECLINED", "Declined"),
    EXPIRED("EXPIRED", "Expired");

    // 2. Les champs privés
    private final String status;
    private final String libelle;

    // 3. Le constructeur
    private UserRoleStatus(String status, String libelle) {
        this.status = status;
        this.libelle = libelle;
    }

    // 4. Les getters pour exploiter les données
    public String getStatus() {
        return this.status;
    }

    public String getLibelle() {
        return this.libelle;
    }
}

