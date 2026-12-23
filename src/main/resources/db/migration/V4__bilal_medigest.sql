ALTER TABLE compte_rendu ADD COLUMN diagnostic VARCHAR(2000);
ALTER TABLE paiement ADD COLUMN montant_paye DOUBLE PRECISION NOT NULL DEFAULT 0;
UPDATE paiement SET montant_paye = montant WHERE statut_paiement = 'PAYE';
ALTER TABLE rendez_vous ADD COLUMN rappel_envoye BOOLEAN NOT NULL DEFAULT FALSE;
