# Télémédecine simplifiée

Projet EMSI — Sujet n° 13 (Santé et bien-être).
Application de télémédecine : rendez-vous, salle d'attente virtuelle, dossier patient et ordonnance numérique.

## Fonctionnalités

- **Patient** : rechercher un médecin, réserver / annuler un rendez-vous, consulter son dossier médical et ses ordonnances, recevoir des notifications.
- **Médecin** : gérer ses disponibilités, accepter / refuser une demande, démarrer et terminer une consultation, rédiger un compte rendu, créer une ordonnance (lignes de médicaments, export PDF).
- **Administrateur** : valider les médecins, gérer patients, médecins, spécialités et comptes, consulter les statistiques.
- **Salle d'attente virtuelle** : le patient se présente avant sa consultation, le médecin voit la file d'attente et démarre la consultation.

## Technologies

| Élément | Choix |
|---|---|
| Langage | Java 17 |
| Framework | Spring Boot 3.5.x |
| Build | Maven |
| Persistance | Spring Data JPA |
| Base de données | H2 (fichier local) |
| Migrations | Flyway |
| Configuration | `application.yml` |

## Structure du projet

```
telemedecine/
├── pom.xml
├── README.md
├── HELP.md
└── src/main/
    ├── java/com/emsi/telemedecine/
    │   └── TelemedecineApplication.java
    └── resources/
        ├── application.yml
        └── db/migration/
            └── V1__init_schema.sql
```

## Lancer le projet

1. Ouvrir le dossier dans IntelliJ IDEA (projet Maven).
2. Vérifier que le JDK est 17 ou plus.
3. Lancer la classe `TelemedecineApplication` (flèche verte), ou en terminal :

```bash
mvn spring-boot:run
```

Au premier démarrage, Flyway crée les tables à partir de `V1__init_schema.sql`.
Le fichier de base de données est créé dans `./data/`.

## Base de données

Le schéma est dérivé du diagramme de classes :

- `users` (+ `patient`, `medecin`, `administrateur` en héritage « joined »)
- `specialite`, `disponibilite`, `rendez_vous`, `consultation`
- `dossier_medical`, `diagnostic`
- `compte_rendu`, `ordonnance`, `ligne_ordonnance`
- `notification`

Pour changer de base (PostgreSQL / MySQL), modifier l'URL et le driver dans `application.yml`.
Les migrations SQL restent valables.

## Auteur

Bilal Zouine — EMSI, Groupe 7