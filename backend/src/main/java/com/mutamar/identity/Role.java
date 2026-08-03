package com.mutamar.identity;

/**
 * PARTICIPANT et AUTHOR sont listés à titre documentaire.
 * Ils ne peuvent pas être utilisés pour créer un UserRoleAssignment
 * (règle de validation à implémenter dans une étape ultérieure).
 */
public enum Role {
    ORGANISER,
    REVIEWER,
    META_REVIEWER,
    CHAIR_CONFERENCE,
    PARTICIPANT,
    AUTHOR
}
