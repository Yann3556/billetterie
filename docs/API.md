# API REST

Documentation interactive : http://localhost:8080/swagger-ui.html (bouton `Authorize` pour saisir un compte).
Authentification : HTTP Basic.

| Méthode | URL | Accès | Rôle |
|---|---|---|---|
| GET | `/api/evenements?recherche=` | public | événements à venir |
| GET | `/api/evenements/{id}` | public | détail |
| GET | `/api/evenements/{id}/categories` | public | catégories et disponibilités |
| GET | `/api/evenements/geres` | organisateur | mes événements |
| POST | `/api/evenements` | organisateur | créer |
| PUT | `/api/evenements/{id}` | organisateur | modifier |
| DELETE | `/api/evenements/{id}` | organisateur | supprimer |
| POST | `/api/evenements/{id}/categories` | organisateur | ajouter une catégorie |
| PUT | `/api/evenements/{id}/categories/{categorieId}` | organisateur | modifier une catégorie |
| DELETE | `/api/evenements/{id}/categories/{categorieId}` | organisateur | supprimer une catégorie |
| GET | `/api/evenements/{id}/reservations` | organisateur | réservations de l'événement |
| GET | `/api/evenements/{id}/ventes` | organisateur | bilan des ventes |
| POST | `/api/reservations` | connecté | réserver |
| GET | `/api/reservations` | connecté | mes réservations |
| GET | `/api/reservations/{id}` | connecté | détail, billets, historique |
| POST | `/api/reservations/{id}/annulation` | connecté | annuler |
| GET, POST | `/api/lieux` | public, organisateur | lister, ajouter un lieu |
| POST | `/api/utilisateurs` | public | créer un compte client |
| POST | `/api/exports` | organisateur | lancer le job Batch |
| GET | `/api/exports` | organisateur | lister les fichiers |
| GET | `/api/exports/{fichier}` | organisateur | télécharger |

## Exemples de corps

Créer un événement :

```json
{ "nom": "Concert", "description": "Un concert", "date": "2027-06-12T20:30:00", "lieuId": 1, "capaciteMax": 500 }
```

Ajouter une catégorie :

```json
{ "nom": "VIP", "tarif": 60.00, "nbPlaces": 50 }
```

Réserver :

```json
{ "evenementId": 1, "lignes": [ { "categorieId": 1, "quantite": 2 }, { "categorieId": 2, "quantite": 1 } ] }
```

## Codes de réponse

| Code | Sens |
|---|---|
| 200, 201, 204 | succès |
| 400 | données invalides (détail par champ dans `champs`) |
| 401 | non connecté |
| 403 | droits insuffisants |
| 404 | ressource introuvable |
| 409 | règle métier non respectée : plus de places, déjà annulée... |
