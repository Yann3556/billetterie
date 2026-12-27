# Billetterie événementielle

Application Spring Boot : les organisateurs publient des événements, les clients réservent des billets.
Option choisie : **B, Spring Batch** (export JSON des réservations et statistiques).

## Lancer dans Eclipse

**Il faut :** Eclipse IDE for Java Developers (ou Enterprise Java) récent, un JDK 17 ou plus, et une connexion internet au premier import (Maven télécharge les bibliothèques).

1. Dézippez le projet.
2. `File > Import > Maven > Existing Maven Projects`, choisissez le dossier `billetterie`, puis `Finish`.
3. Attendez la fin du téléchargement (barre en bas à droite). Le premier import prend quelques minutes.
4. Dépliez le dossier `eclipse` du projet, clic droit sur un fichier `.launch`, puis `Run As` :
   - **Billetterie (sans PostgreSQL - H2)** : pour essayer tout de suite, rien à installer. Les données sont perdues à l'arrêt.
   - **Billetterie (PostgreSQL)** : la version à rendre et à présenter (voir ci-dessous).
5. Ouvrez http://localhost:8080

### Préparer PostgreSQL

1. Dans pgAdmin, créez une base vide nommée `billetterie`. Les tables et les données de test sont créées au premier lancement.
2. Si votre mot de passe n'est pas `postgres`, changez `spring.datasource.password` dans `src/main/resources/application.properties` :
   remplacez `${DB_PASSWORD:postgres}` par `${DB_PASSWORD:votre_mot_de_passe}`.

Avec Docker à la place : `docker compose up -d db`.

### Si ça bloque

| Problème | Solution |
|---|---|
| Croix rouges après l'import | Clic droit sur le projet, `Maven > Update Project`, cocher `Force Update of Snapshots/Releases` |
| `release version 17 not supported` ou erreur de JRE | `Window > Preferences > Java > Installed JREs` : ajouter un JDK 17 ou plus et le cocher |
| `Port 8080 was already in use` | Arrêter l'autre application (carré rouge de la console) ou changer `server.port` |
| `password authentication failed` | Mot de passe PostgreSQL à corriger dans `application.properties` |
| `database "billetterie" does not exist` | Créer la base dans pgAdmin |

## Comptes de test

Mot de passe de tous les comptes : `password`

| Rôle | Email |
|---|---|
| Client | `alice@exemple.fr`, `bruno@exemple.fr`, `chloe@exemple.fr` |
| Organisateur | `orga.ouest@billetterie.fr`, `orga.angers@billetterie.fr` |
| Administrateur | `admin@billetterie.fr` |

Le jeu de données (classe `DonneesDemo`) contient 4 lieux, 4 événements, 8 catégories et 6 réservations dont une annulée.
Pour repartir de zéro avec PostgreSQL : supprimer puis recréer la base `billetterie`.

## Documentation

- API REST (Swagger) : http://localhost:8080/swagger-ui.html, résumé dans [docs/API.md](docs/API.md)
- Architecture, choix techniques et modèle de données : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Traitement Batch et format du fichier JSON : [docs/EXPORT.md](docs/EXPORT.md)

## Tests

Clic droit sur `src/test/java`, puis `Run As > JUnit Test`. Ils utilisent une base H2 en mémoire : PostgreSQL n'est pas nécessaire.

| Classe | Vérifie |
|---|---|
| `ReservationConcurrenceTest` | 20 réservations simultanées pour 5 places : 5 réussites, pas une de plus |
| `ReservationServiceTest` | réservation, annulation, historique, droits, capacité, suppression |
| `ExportReservationsJobTest` | exécution du job, filtres, contenu des fichiers JSON |
| `ApplicationWebTest` | droits et erreurs de l'API, affichage de toutes les pages |

## Tout lancer avec Docker (bonus)

```
docker compose up --build
```

## Scénario de démonstration

1. Sans compte : rechercher « Angers », ouvrir « Soirée Stand-up » (5 places).
2. Se connecter avec `alice@exemple.fr` et réserver 3 billets, puis essayer d'en réserver 3 autres : refus, il n'en reste que 2.
3. Annuler la réservation : les places reviennent, l'historique montre les deux statuts.
4. Se connecter avec `orga.angers@billetterie.fr` : ventes, réservations, création d'un événement et de ses catégories.
5. `Exporter les réservations` : lancer l'export filtré sur « Confirmée », ouvrir les deux fichiers JSON.
6. Dans Eclipse, lancer `ReservationConcurrenceTest`.
