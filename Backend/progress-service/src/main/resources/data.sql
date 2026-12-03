-- ============================================================
--  progress-service — données de démonstration
--  Chargé au démarrage uniquement si la table est vide
-- ============================================================

-- ── Progressions ────────────────────────────────────────────
INSERT INTO progression_apprenant (apprenant_id, langue, niveau_cible, niveau_estime, derniere_mise_a_jour)
SELECT * FROM (SELECT 'apprenant-001', 'FR', 'B2', 'B1', '2026-10-01 09:00:00') AS tmp
WHERE NOT EXISTS (SELECT 1 FROM progression_apprenant WHERE apprenant_id = 'apprenant-001' AND langue = 'FR');

INSERT INTO progression_apprenant (apprenant_id, langue, niveau_cible, niveau_estime, derniere_mise_a_jour)
SELECT * FROM (SELECT 'apprenant-002', 'EN', 'C1', 'B2', '2026-10-05 10:00:00') AS tmp
WHERE NOT EXISTS (SELECT 1 FROM progression_apprenant WHERE apprenant_id = 'apprenant-002' AND langue = 'EN');

INSERT INTO progression_apprenant (apprenant_id, langue, niveau_cible, niveau_estime, derniere_mise_a_jour)
SELECT * FROM (SELECT 'apprenant-003', 'FR', 'C1', 'B2', '2026-10-10 11:00:00') AS tmp
WHERE NOT EXISTS (SELECT 1 FROM progression_apprenant WHERE apprenant_id = 'apprenant-003' AND langue = 'FR');

INSERT INTO progression_apprenant (apprenant_id, langue, niveau_cible, niveau_estime, derniere_mise_a_jour)
SELECT * FROM (SELECT 'apprenant-004', 'EN', 'B2', 'B1', '2026-10-15 08:30:00') AS tmp
WHERE NOT EXISTS (SELECT 1 FROM progression_apprenant WHERE apprenant_id = 'apprenant-004' AND langue = 'EN');

-- ── Indicateurs critères (liés aux progressions par ID) ─────
INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'PRONONCIATION', 72.5, '2026-10-02 09:00:00', 'src-001', 1) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-001');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'FLUIDITE', 65.0, '2026-10-02 09:05:00', 'src-002', 1) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-002');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'INTONATION', 80.0, '2026-10-02 09:10:00', 'src-003', 1) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-003');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'PRONONCIATION', 78.0, '2026-10-15 09:00:00', 'src-004', 1) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-004');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'FLUIDITE', 70.0, '2026-10-15 09:05:00', 'src-005', 1) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-005');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'LEXIQUE', 55.0, '2026-10-06 10:00:00', 'src-006', 2) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-006');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'GRAMMAIRE', 60.0, '2026-10-06 10:05:00', 'src-007', 2) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-007');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'COHERENCE', 58.5, '2026-10-06 10:10:00', 'src-008', 2) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-008');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'PRONONCIATION', 90.0, '2026-10-11 11:00:00', 'src-009', 3) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-009');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'FLUIDITE', 85.0, '2026-10-11 11:05:00', 'src-010', 3) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-010');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'GRAMMAIRE', 40.0, '2026-10-16 08:30:00', 'src-011', 4) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-011');

INSERT INTO indicateur_critere (critere, valeur, date_mesure, source_id, progression_id)
SELECT * FROM (SELECT 'LEXIQUE', 42.0, '2026-10-16 08:35:00', 'src-012', 4) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM indicateur_critere WHERE source_id = 'src-012');

-- ── Alertes formateur ────────────────────────────────────────
INSERT INTO alerte_formateur (apprenant_id, groupe_id, type, message, date_creation, traitee, progression_id)
SELECT * FROM (SELECT 'apprenant-002', 10, 'STAGNATION', 'L apprenant stagne sur le critère LEXIQUE depuis 3 séances.', '2026-10-20 08:00:00', false, 2) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM alerte_formateur WHERE apprenant_id = 'apprenant-002' AND type = 'STAGNATION');

INSERT INTO alerte_formateur (apprenant_id, groupe_id, type, message, date_creation, traitee, progression_id)
SELECT * FROM (SELECT 'apprenant-004', 10, 'BAISSE', 'Baisse significative du score GRAMMAIRE détectée.', '2026-10-21 09:00:00', false, 4) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM alerte_formateur WHERE apprenant_id = 'apprenant-004' AND type = 'BAISSE');

INSERT INTO alerte_formateur (apprenant_id, groupe_id, type, message, date_creation, traitee, progression_id)
SELECT * FROM (SELECT 'apprenant-001', 10, 'INACTIVITE', 'Aucune session enregistrée depuis 10 jours.', '2026-10-22 10:00:00', true, 1) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM alerte_formateur WHERE apprenant_id = 'apprenant-001' AND type = 'INACTIVITE');

INSERT INTO alerte_formateur (apprenant_id, groupe_id, type, message, date_creation, traitee, progression_id)
SELECT * FROM (SELECT 'apprenant-003', 11, 'STAGNATION', 'Progression FLUIDITE stable sans amélioration notable.', '2026-10-23 11:00:00', false, 3) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM alerte_formateur WHERE apprenant_id = 'apprenant-003' AND type = 'STAGNATION');
