-- ============================================================
-- MUTAMAR APP — Schéma de base de données V1
-- PostgreSQL 16
-- Généré depuis les entités JPA (ddl-auto=none)
-- ============================================================

-- ============================================================
-- MODULE : identity
-- ============================================================

CREATE TABLE users (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(255),
    email       VARCHAR(255) NOT NULL UNIQUE,
    username    VARCHAR(255),
    status      VARCHAR(50)  NOT NULL DEFAULT 'ACTIVE',
    open_alex_id VARCHAR(255),
    password    VARCHAR(255) NOT NULL
);

CREATE TABLE user_role_assignments (
    id          BIGSERIAL   PRIMARY KEY,
    role        VARCHAR(50) NOT NULL,
    scope_type  VARCHAR(50) NOT NULL,
    scope_id    BIGINT      NOT NULL,
    status      VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    comment     TEXT,
    user_id     BIGINT      NOT NULL REFERENCES users(id)
);

-- Index couvrant les vérifications d'autorisation (hasActiveRole / isConferenceOrganiserOrChair)
CREATE INDEX idx_ura_user_role_scope
    ON user_role_assignments (user_id, role, scope_type, scope_id, status);

-- ============================================================
-- MODULE : conference
-- ============================================================

CREATE TABLE organisations (
    id    BIGSERIAL    PRIMARY KEY,
    name  VARCHAR(255),
    abbr  VARCHAR(255)
);

CREATE TABLE conferences (
    id              BIGSERIAL    PRIMARY KEY,
    title           VARCHAR(255),
    tagline         VARCHAR(255),
    date_debut      DATE,
    date_fin        DATE,
    heure_debut     TIME,
    heure_fin       TIME,
    created_at      TIMESTAMP    NOT NULL,
    organisation_id BIGINT       NOT NULL REFERENCES organisations(id)
);

CREATE TABLE themes (
    id            BIGSERIAL    PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    conference_id BIGINT       NOT NULL REFERENCES conferences(id)
);

CREATE TABLE sub_themes (
    id       BIGSERIAL    PRIMARY KEY,
    name     VARCHAR(255) NOT NULL,
    theme_id BIGINT       NOT NULL REFERENCES themes(id)
);

CREATE TABLE tracks (
    id             BIGSERIAL    PRIMARY KEY,
    name           VARCHAR(255),
    date_debut     DATE,
    date_fin       DATE,
    heure_debut    TIME,
    heure_fin      TIME,
    cfp_open_date  TIMESTAMP,
    cfp_close_date TIMESTAMP,
    blind_mode     VARCHAR(50)  NOT NULL DEFAULT 'SIMPLE',
    conference_id  BIGINT       NOT NULL REFERENCES conferences(id)
);

-- Table de jointure Track ↔ SubTheme
CREATE TABLE track_sub_themes (
    track_id     BIGINT NOT NULL REFERENCES tracks(id),
    sub_theme_id BIGINT NOT NULL REFERENCES sub_themes(id),
    PRIMARY KEY (track_id, sub_theme_id)
);

-- ============================================================
-- MODULE : submission
-- ============================================================

CREATE TABLE papers (
    id               BIGSERIAL    PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    abstract_text    TEXT         NOT NULL,
    file_url         VARCHAR(255),
    doi_id           VARCHAR(255),
    submitted_at     TIMESTAMP    NOT NULL,
    decision_message TEXT,
    status           VARCHAR(50)  NOT NULL DEFAULT 'SUBMITTED',
    track_id         BIGINT       NOT NULL REFERENCES tracks(id)
);

-- Table de jointure Paper ↔ SubTheme
CREATE TABLE paper_sub_themes (
    paper_id     BIGINT NOT NULL REFERENCES papers(id),
    sub_theme_id BIGINT NOT NULL REFERENCES sub_themes(id),
    PRIMARY KEY (paper_id, sub_theme_id)
);

CREATE TABLE paper_authors (
    id               BIGSERIAL    PRIMARY KEY,
    name             VARCHAR(255) NOT NULL,
    email            VARCHAR(255) NOT NULL,
    affiliation_name VARCHAR(255),
    is_correspondant BOOLEAN      NOT NULL DEFAULT FALSE,
    order_author     INTEGER      NOT NULL DEFAULT 0,
    user_id          BIGINT       REFERENCES users(id),   -- nullable : auteur sans compte
    paper_id         BIGINT       NOT NULL REFERENCES papers(id)
);

-- Index pour la détection de COI (historique d'affiliation par utilisateur)
CREATE INDEX idx_paper_authors_user_id ON paper_authors (user_id);

-- ============================================================
-- MODULE : review
-- ============================================================

CREATE TABLE review_assignments (
    id          BIGSERIAL   PRIMARY KEY,
    score       INTEGER,
    comment     TEXT,
    status      VARCHAR(50) NOT NULL DEFAULT 'INVITED',
    role        VARCHAR(50) NOT NULL,
    paper_id    BIGINT      NOT NULL REFERENCES papers(id),
    reviewer_id BIGINT      NOT NULL REFERENCES users(id)
);

-- Index pour les requêtes critiques du ReviewAssignmentRepository
CREATE INDEX idx_ra_paper_reviewer   ON review_assignments (paper_id, reviewer_id);
CREATE INDEX idx_ra_reviewer         ON review_assignments (reviewer_id);
CREATE INDEX idx_ra_paper_status     ON review_assignments (paper_id, status);
CREATE INDEX idx_ra_track_status     ON review_assignments (paper_id, status);
