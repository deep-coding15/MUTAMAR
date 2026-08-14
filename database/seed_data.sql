-- ============================================================
-- MUTAMAR APP — Données de test V1
-- Cycle de vie complet : création → soumission → review → décision
--
-- Mot de passe commun pour tous les comptes : password123
--
-- Scénarios couverts :
--   Paper statuses   → SUBMITTED · UNDER_REVIEW · ACCEPTED · REJECTED
--   Assignment statuses → INVITED · ASSIGNED · SUBMITTED · REFUSED
--                         COI_FLAGGED · WITHDRAWN_COI
--   BlindMode        → DOUBLE (Track 1) · SIMPLE (Track 2)
--   Rôles            → ORGANISER · REVIEWER · META_REVIEWER
--   UserRoleStatus   → ACTIVE · PENDING
-- ============================================================

-- ============================================================
-- USERS
-- 1 · Alice Martin    → Organisatrice (ORGANISER)
-- 2 · Bob Dupont      → Reviewer principal (REVIEWER)
-- 3 · Clara Bernard   → Auteure avec compte MUTAMAR
-- 4 · Eve Leclerc     → Méta-reviewer (META_REVIEWER)
-- 5 · Frank Thomas    → Second reviewer (REVIEWER)
-- ============================================================
INSERT INTO users (id, name, email, username, status, open_alex_id, password) VALUES
(1, 'Alice Martin',
    'organiser@mutamar.io',    'alice.martin',   'ACTIVE', 'oal-alice-001',
    '$2a$10$geGhnnNg3dP8XEl4RxNlc.i8LbtX.b1V0dysNScb0Pl1a.1s7YX.i'),

(2, 'Bob Dupont',
    'reviewer1@mutamar.io',    'bob.dupont',     'ACTIVE', 'oal-bob-002',
    '$2a$10$.j240GlOQ85KwcO0P7UVEOLktIOSbA/TKqQgOAKr0qNM3VnUUj5XK'),

(3, 'Clara Bernard',
    'author@mutamar.io',       'clara.bernard',  'ACTIVE', 'oal-clara-003',
    '$2a$10$5cYwBSdZx.nZq8weJ.AtduMMKlsL/8ZFlg.xHEbBXgxH7gBO1Sby.'),

(4, 'Eve Leclerc',
    'metareviewer@mutamar.io', 'eve.leclerc',    'ACTIVE', 'oal-eve-004',
    '$2a$10$0RFfqjB95nvHHbKqRmz2Befx9dnnKyv3krrqqxKKyVH0hm36/3HtC'),

(5, 'Frank Thomas',
    'reviewer2@mutamar.io',    'frank.thomas',   'ACTIVE', NULL,
    '$2a$10$c2OoWXLNSCGgvpm8zK3w2.ZeQGf0/SkiC5kmwTCYpluGr2dws9evC');

SELECT setval('users_id_seq', 5);

-- ============================================================
-- ORGANISATION
-- ============================================================
INSERT INTO organisations (id, name, abbr) VALUES
(1, 'Société Française d''Informatique', 'SFI');

SELECT setval('organisations_id_seq', 1);

-- ============================================================
-- CONFÉRENCE
-- ============================================================
INSERT INTO conferences (id, title, tagline, date_debut, date_fin, heure_debut, heure_fin, created_at, organisation_id) VALUES
(1, 'MUTAMAR 2026',
    'Conférence internationale sur les méthodes formelles et systèmes distribués',
    '2026-10-01', '2026-10-04',
    '09:00:00', '18:00:00',
    '2026-01-15 10:00:00',
    1);

SELECT setval('conferences_id_seq', 1);

-- ============================================================
-- THÈMES
-- ============================================================
INSERT INTO themes (id, name, conference_id) VALUES
(1, 'Méthodes Formelles',   1),
(2, 'Systèmes Distribués',  1);

SELECT setval('themes_id_seq', 2);

-- ============================================================
-- SOUS-THÈMES
-- ============================================================
INSERT INTO sub_themes (id, name, theme_id) VALUES
(1, 'Vérification de modèles',  1),   -- thème MF
(2, 'Preuve de théorèmes',       1),   -- thème MF
(3, 'Protocoles de consensus',   2),   -- thème SD
(4, 'Tolérance aux pannes',      2);   -- thème SD

SELECT setval('sub_themes_id_seq', 4);

-- ============================================================
-- TRACKS
-- Track 1 · Méthodes Formelles → BlindMode DOUBLE, CFP ouvert
-- Track 2 · Systèmes Distribués → BlindMode SIMPLE, CFP ouvert
-- ============================================================
INSERT INTO tracks (id, name, date_debut, date_fin, heure_debut, heure_fin,
                    cfp_open_date, cfp_close_date, blind_mode, conference_id) VALUES
(1, 'Track Méthodes Formelles',
    '2026-10-01', '2026-10-02', '09:00:00', '17:00:00',
    '2026-01-01 00:00:00', '2026-09-30 23:59:59',
    'DOUBLE', 1),

(2, 'Track Systèmes Distribués',
    '2026-10-03', '2026-10-04', '09:00:00', '17:00:00',
    '2026-01-01 00:00:00', '2026-09-30 23:59:59',
    'SIMPLE', 1);

SELECT setval('tracks_id_seq', 2);

-- Track 1 couvre les sous-thèmes MF, Track 2 couvre les sous-thèmes SD
INSERT INTO track_sub_themes (track_id, sub_theme_id) VALUES
(1, 1), (1, 2),
(2, 3), (2, 4);

-- ============================================================
-- RÔLES UTILISATEURS
--
--  1 · Alice  → ORGANISER      / ORGANISATION 1 / ACTIVE
--  2 · Bob    → REVIEWER       / TRACK 1        / ACTIVE  (invitation acceptée)
--  3 · Eve    → META_REVIEWER  / TRACK 1        / ACTIVE  (invitation acceptée)
--  4 · Frank  → REVIEWER       / TRACK 1        / ACTIVE  (invitation acceptée)
--  5 · Bob    → REVIEWER       / TRACK 2        / PENDING (invitation en attente)
--  6 · Clara  → REVIEWER       / TRACK 1        / ACTIVE  (co-auteure paper 1, pour test COI)
-- ============================================================
INSERT INTO user_role_assignments (id, role, scope_type, scope_id, status, comment, user_id) VALUES
(1, 'ORGANISER',     'ORGANISATION', 1, 'ACTIVE',  NULL, 1),
(2, 'REVIEWER',      'TRACK',        1, 'ACTIVE',  NULL, 2),
(3, 'META_REVIEWER', 'TRACK',        1, 'ACTIVE',  NULL, 4),
(4, 'REVIEWER',      'TRACK',        1, 'ACTIVE',  NULL, 5),
(5, 'REVIEWER',      'TRACK',        2, 'PENDING', NULL, 2),
(6, 'REVIEWER',      'TRACK',        1, 'ACTIVE',  NULL, 3);

SELECT setval('user_role_assignments_id_seq', 6);

-- ============================================================
-- PAPERS (tous sur Track 1 sauf précision)
--
--  Paper 1 · Cycle complet        → ACCEPTED  (2 reviews SUBMITTED)
--  Paper 2 · En cours d''évaluation → UNDER_REVIEW (1 ASSIGNED, 1 INVITED)
--  Paper 3 · Soumis, non distribué → SUBMITTED  (aucune assignation)
--  Paper 4 · Rejeté               → REJECTED   (1 SUBMITTED, 1 REFUSED)
--  Paper 5 · Scénario COI         → UNDER_REVIEW (COI_FLAGGED + WITHDRAWN_COI)
-- ============================================================
INSERT INTO papers (id, title, abstract_text, submitted_at, decision_message, status, track_id) VALUES
(1,
 'Vérification formelle des protocoles de sécurité',
 'Nous proposons une nouvelle approche de vérification formelle des protocoles '
 'cryptographiques basée sur la logique temporelle linéaire. Notre méthode permet '
 'de détecter automatiquement les attaques par rejeu et les vulnérabilités '
 'd''authentification dans les protocoles TLS et SSH, et est implantée dans '
 'l''outil ProVerif étendu.',
 '2026-03-15 14:30:00',
 'Paper accepté à l''unanimité des deux reviewers. Contributions originales, '
 'preuves rigoureuses et évaluation empirique convaincante.',
 'ACCEPTED', 1),

(2,
 'Analyse statique par interprétation abstraite pour les programmes multi-threadés',
 'Cet article présente une nouvelle technique d''analyse statique fondée sur '
 'l''interprétation abstraite pour la détection de race conditions. Nous étendons '
 'le domaine des intervalles à une sémantique de partage mémoire et démontrons '
 'la correction de notre sur-approximation.',
 '2026-04-02 09:15:00',
 NULL,
 'UNDER_REVIEW', 1),

(3,
 'Vérification des systèmes embarqués temps-réel par model-checking symbolique',
 'Nous présentons un outil de model-checking adapté aux systèmes embarqués '
 'contraints en temps-réel. L''approche combine la vérification de propriétés '
 'TCTL avec une abstraction automatique du modèle via des BDD temporisés.',
 '2026-05-20 16:45:00',
 NULL,
 'SUBMITTED', 1),

(4,
 'Synthèse automatique d''invariants de boucle par apprentissage statistique',
 'Cet article propose une méthode de synthèse automatique d''invariants de boucle '
 'par apprentissage statistique. Nous utilisons des réseaux de neurones pour '
 'inférer des candidats d''invariants, puis les validons par un prouveur SMT.',
 '2026-03-28 11:00:00',
 'Paper rejeté. Les contributions sont insuffisamment différenciées de l''état '
 'de l''art (Cousot et al. 2020). L''évaluation empirique ne porte que sur '
 '3 benchmarks, insuffisamment représentatifs.',
 'REJECTED', 1),

(5,
 'Raffinement de spécifications formelles vers des implémentations certifiées en Coq',
 'Nous explorons une approche de raffinement de spécifications B vers des '
 'implémentations Coq certifiées. La méthode est illustrée sur des algorithmes '
 'classiques de tri et de recherche, avec extraction automatique vers OCaml.',
 '2026-06-10 13:20:00',
 NULL,
 'UNDER_REVIEW', 1);

SELECT setval('papers_id_seq', 5);

-- Paper → sous-thèmes (tous dans le périmètre du Track 1 : sub_themes 1 et 2)
INSERT INTO paper_sub_themes (paper_id, sub_theme_id) VALUES
(1, 1),          -- Paper 1 : Vérification de modèles
(2, 1), (2, 2),  -- Paper 2 : Vérification de modèles + Preuve de théorèmes
(3, 1),          -- Paper 3 : Vérification de modèles
(4, 2),          -- Paper 4 : Preuve de théorèmes
(5, 2);          -- Paper 5 : Preuve de théorèmes

-- ============================================================
-- AUTEURS DES PAPERS
-- Clara (user_id=3) est auteure sur les papers 1, 2, 5.
-- Les autres auteurs sont externes (user_id NULL).
-- ============================================================
INSERT INTO paper_authors (id, name, email, affiliation_name, is_correspondant, order_author, user_id, paper_id) VALUES
-- Paper 1 · Clara (correspondante) + Didier (externe INRIA)
(1, 'Clara Bernard',  'author@mutamar.io',            'Université Paris-Saclay', TRUE,  1, 3,    1),
(2, 'Didier Martin',  'didier.martin@inria.fr',       'INRIA Rocquencourt',      FALSE, 2, NULL, 1),
-- Paper 2 · Clara seule
(3, 'Clara Bernard',  'author@mutamar.io',            'Université Paris-Saclay', TRUE,  1, 3,    2),
-- Paper 3 · Paul Nguyen (externe LIP6)
(4, 'Paul Nguyen',    'p.nguyen@lip6.fr',             'LIP6 — Sorbonne Univ.',   TRUE,  1, NULL, 3),
-- Paper 4 · Sophie Durand (IRISA) + Jean Martin (LIG)
(5, 'Sophie Durand',  's.durand@irisa.fr',            'IRISA — Rennes',          TRUE,  1, NULL, 4),
(6, 'Jean Martin',    'j.martin@univ-grenoble.fr',    'LIG — Grenoble',          FALSE, 2, NULL, 4),
-- Paper 5 · Clara (correspondante) + Marc Fontaine (externe LSV)
(7, 'Clara Bernard',  'author@mutamar.io',            'Université Paris-Saclay', TRUE,  1, 3,    5),
(8, 'Marc Fontaine',  'm.fontaine@lsv.fr',            'LSV — ENS Paris-Saclay',  FALSE, 2, NULL, 5);

SELECT setval('paper_authors_id_seq', 8);

-- ============================================================
-- ASSIGNATIONS DE REVIEWERS
--
--  ── Paper 1 (ACCEPTED) ──────────────────────────────────────
--  Bob   → REVIEWER      SUBMITTED score=4   ✅ review complet
--  Eve   → META_REVIEWER SUBMITTED score=4   ✅ review complet
--  ─→ Alice prend la décision ACCEPTED
--
--  ── Paper 2 (UNDER_REVIEW) ─────────────────────────────────
--  Frank → REVIEWER      ASSIGNED            ✅ accepté, review en cours
--  Bob   → REVIEWER      INVITED             ⏳ pas encore accepté
--
--  ── Paper 3 (SUBMITTED) ────────────────────────────────────
--  (aucune assignation — paper non encore distribué)
--
--  ── Paper 4 (REJECTED) ─────────────────────────────────────
--  Frank → REVIEWER      SUBMITTED score=1   ✅ review négatif
--  Bob   → REVIEWER      REFUSED             ❌ a décliné
--  ─→ Alice prend la décision REJECTED
--
--  ── Paper 5 (UNDER_REVIEW — scénario COI) ──────────────────
--  Eve   → META_REVIEWER ASSIGNED            ✅ accepté, en cours
--  Bob   → REVIEWER      COI_FLAGGED         ⚠ même affiliation que Clara
--  Frank → REVIEWER      WITHDRAWN_COI       🚫 COI confirmé, retiré par Alice
-- ============================================================
INSERT INTO review_assignments (id, score, comment, status, role, paper_id, reviewer_id) VALUES

-- Paper 1 — ACCEPTED
(1,
 4,
 'Travail de haute qualité. L''approche formelle est rigoureuse, les preuves '
 'correctes et les expériences convaincantes sur ProVerif. La comparaison avec '
 'Tamarin est bien menée. Recommande fortement l''acceptation.',
 'SUBMITTED', 'REVIEWER', 1, 2),       -- Bob

(2,
 4,
 'Je partage entièrement l''avis positif du reviewer. La technique proposée est '
 'novatrice et bien positionnée par rapport à l''état de l''art. La formalisation '
 'en LTL est élégante. Acceptation sans réserve.',
 'SUBMITTED', 'META_REVIEWER', 1, 4),  -- Eve

-- Paper 2 — UNDER_REVIEW
(3,
 NULL, NULL,
 'ASSIGNED', 'REVIEWER', 2, 5),        -- Frank (a accepté, review à faire)

(4,
 NULL, NULL,
 'INVITED', 'REVIEWER', 2, 2),         -- Bob (invitation envoyée, pas encore acceptée)

-- Paper 4 — REJECTED
(5,
 1,
 'Les contributions sont marginales. L''invariant synthétisé est identique à '
 'celui de Cousot et al. (2020) dans 80 % des cas de test. L''évaluation ne '
 'porte que sur 3 benchmarks artificiels. Rejet recommandé.',
 'SUBMITTED', 'REVIEWER', 4, 5),       -- Frank

(6,
 NULL,
 'Conflit d''intérêt : j''ai co-signé un article avec Sophie Durand en 2024 '
 '(LNCS vol. 14712). Décline l''assignation.',
 'REFUSED', 'REVIEWER', 4, 2),         -- Bob

-- Paper 5 — UNDER_REVIEW (scénarios COI)
(7,
 NULL, NULL,
 'ASSIGNED', 'META_REVIEWER', 5, 4),   -- Eve (en cours)

(8,
 NULL,
 'Auto-flaggé : affiliation commune avec l''auteure correspondante '
 '(Université Paris-Saclay). En attente de décision de l''organisatrice.',
 'COI_FLAGGED', 'REVIEWER', 5, 2),     -- Bob (COI détecté automatiquement)

(9,
 NULL,
 'COI confirmé par l''organisatrice : Frank Thomas est co-auteur de Marc Fontaine '
 '(paper 5, auteur 2) dans une publication TACAS 2025. Assignation retirée.',
 'WITHDRAWN_COI', 'REVIEWER', 5, 5);   -- Frank (COI retiré par Alice)

SELECT setval('review_assignments_id_seq', 9);

-- ============================================================
-- RÉSUMÉ DE L'ÉTAT FINAL
-- ============================================================
-- Track 1 (DOUBLE blind) — 5 papers :
--
--   Paper 1  ACCEPTED     · Bob ✅(4) · Eve ✅(4)
--   Paper 2  UNDER_REVIEW · Frank 🔄 · Bob ⏳
--   Paper 3  SUBMITTED    · (non distribué)
--   Paper 4  REJECTED     · Frank ✅(1) · Bob ❌
--   Paper 5  UNDER_REVIEW · Eve 🔄 · Bob ⚠COI · Frank 🚫WITHDRAWN
--
-- Track 2 (SIMPLE blind) — 0 paper soumis (CFP ouvert, invitation Bob PENDING)
--
-- Comptes disponibles (password123) :
--   organiser@mutamar.io     → Alice  (ORGANISER SFI)
--   reviewer1@mutamar.io     → Bob    (REVIEWER  track 1 actif)
--   author@mutamar.io        → Clara  (auteure papers 1, 2, 5)
--   metareviewer@mutamar.io  → Eve    (META_REVIEWER track 1)
--   reviewer2@mutamar.io     → Frank  (REVIEWER  track 1 actif)
-- ============================================================
