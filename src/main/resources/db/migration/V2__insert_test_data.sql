-- V2: Données de test alignées avec V1__init_schema.sql et le diagramme de classes

-- 1. Spécialités
INSERT INTO specialite (nom, description) VALUES
           ('Cardiologie', 'Diagnostic et suivi des pathologies cardiovasculaires'),
          ('Dermatologie', 'Soins des affections de la peau, des ongles et des muqueuses'),
             ('Médecine générale', 'Consultation de premier recours et suivi global');

-- 2. Utilisateurs (héritage JOINED : 1 ligne dans users + 1 ligne dans la sous-classe avec le même id)
INSERT INTO users (nom, prenom, email, telephone, mot_de_passe, actif, role) VALUES
      ('Benali', 'Youssef', 'youssef.benali@telemed.ma', '0611000001', 'pass123', TRUE, 'PATIENT'),
      ('El Amrani', 'Salma', 'salma.elamrani@telemed.ma', '0611000002', 'pass123', TRUE, 'PATIENT'),
      ('Mansouri', 'Karim', 'dr.mansouri@telemed.ma', '0611000003', 'pass123', TRUE, 'MEDECIN'),
     ('Tazi', 'Nadia', 'dr.tazi@telemed.ma', '0611000004', 'pass123', TRUE, 'MEDECIN'),
     ('Idrissi', 'Omar', 'admin@telemed.ma', '0611000005', 'admin123', TRUE, 'ADMIN');

-- 3. Sous-classes de users
INSERT INTO patient (id, date_naissance, adresse) VALUES
                                                      ((SELECT id FROM users WHERE email = 'youssef.benali@telemed.ma'), '1996-04-15', '12 Rue Atlas, Casablanca'),
                                                      ((SELECT id FROM users WHERE email = 'salma.elamrani@telemed.ma'), '1999-11-02', '45 Avenue Hassan II, Rabat');

INSERT INTO medecin (id, numero_ordre, description, annees_experience, statut, specialite_id) VALUES
                                                                                                  ((SELECT id FROM users WHERE email = 'dr.mansouri@telemed.ma'), 'ORD-CARD-101', 'Cardiologue clinicien en téléconsultation', 8, 'VALIDE', (SELECT id FROM specialite WHERE nom = 'Cardiologie')),
                                                                                                  ((SELECT id FROM users WHERE email = 'dr.tazi@telemed.ma'), 'ORD-DERM-204', 'Spécialiste en dermatologie médicale', 5, 'VALIDE', (SELECT id FROM specialite WHERE nom = 'Dermatologie'));

INSERT INTO administrateur (id) VALUES
    ((SELECT id FROM users WHERE email = 'admin@telemed.ma'));

-- 4. Dossiers médicaux et diagnostics
INSERT INTO dossier_medical (patient_id, antecedents, allergies, date_creation) VALUES
                                                                                    ((SELECT id FROM users WHERE email = 'youssef.benali@telemed.ma'), 'Hypertension légère suivie', 'Pénicilline', CURRENT_DATE),
                                                                                    ((SELECT id FROM users WHERE email = 'salma.elamrani@telemed.ma'), 'Aucun antécédent majeur', 'Aucune allergie connue', CURRENT_DATE);

INSERT INTO diagnostic (dossier_id, description, date_diagnostic) VALUES
    ((SELECT id FROM dossier_medical WHERE patient_id = (SELECT id FROM users WHERE email = 'youssef.benali@telemed.ma')), 'Contrôle tensionnel régulier recommandé', CURRENT_DATE);

-- 5. Rendez-vous et disponibilités
INSERT INTO rendez_vous (patient_id, medecin_id, date, heure, motif, description, statut) VALUES
                                                                                              ((SELECT id FROM users WHERE email = 'youssef.benali@telemed.ma'), (SELECT id FROM users WHERE email = 'dr.mansouri@telemed.ma'), CURRENT_DATE, '10:00:00', 'Suivi cardiaque', 'Bilan et renouvellement', 'CONFIRME'),
                                                                                              ((SELECT id FROM users WHERE email = 'salma.elamrani@telemed.ma'), (SELECT id FROM users WHERE email = 'dr.tazi@telemed.ma'), CURRENT_DATE, '14:30:00', 'Éruption cutanée', 'Première téléconsultation', 'EN_ATTENTE');

INSERT INTO disponibilite (medecin_id, date, heure_debut, heure_fin, disponible, rendez_vous_id) VALUES
                                                                                                     ((SELECT id FROM users WHERE email = 'dr.mansouri@telemed.ma'), CURRENT_DATE, '10:00:00', '10:30:00', FALSE, (SELECT id FROM rendez_vous WHERE motif = 'Suivi cardiaque')),
                                                                                                     ((SELECT id FROM users WHERE email = 'dr.mansouri@telemed.ma'), CURRENT_DATE, '11:00:00', '11:30:00', TRUE, NULL),
                                                                                                     ((SELECT id FROM users WHERE email = 'dr.tazi@telemed.ma'), CURRENT_DATE, '14:30:00', '15:00:00', TRUE, NULL);

-- 6. Consultation, compte rendu, ordonnance et lignes d'ordonnance
INSERT INTO consultation (rendez_vous_id, date_debut, date_fin, statut) VALUES
    ((SELECT id FROM rendez_vous WHERE motif = 'Suivi cardiaque'), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'TERMINEE');

INSERT INTO compte_rendu (consultation_id, observations, recommandations, date_creation) VALUES
    ((SELECT id FROM consultation WHERE rendez_vous_id = (SELECT id FROM rendez_vous WHERE motif = 'Suivi cardiaque')), 'État général stable à distance', 'Mesurer la tension matin et soir', CURRENT_DATE);

INSERT INTO ordonnance (consultation_id, date_creation, recommandations) VALUES
    ((SELECT id FROM consultation WHERE rendez_vous_id = (SELECT id FROM rendez_vous WHERE motif = 'Suivi cardiaque')), CURRENT_DATE, 'À suivre pendant 30 jours');

INSERT INTO ligne_ordonnance (ordonnance_id, nom_medicament, dosage, posologie, duree_jours) VALUES
    ((SELECT id FROM ordonnance WHERE consultation_id = (SELECT id FROM consultation WHERE rendez_vous_id = (SELECT id FROM rendez_vous WHERE motif = 'Suivi cardiaque'))), 'Amlodipine', '5 mg', '1 comprimé le matin', 30);

-- 7. Notifications
INSERT INTO notification (user_id, message, date_envoi, lue) VALUES
  ((SELECT id FROM users WHERE email = 'youssef.benali@telemed.ma'), 'Votre rendez-vous avec Dr Mansouri est confirmé.', CURRENT_TIMESTAMP, FALSE),
 ((SELECT id FROM users WHERE email = 'dr.mansouri@telemed.ma'), 'Nouveau rendez-vous prévu aujourd hui à 10:00.', CURRENT_TIMESTAMP, FALSE);