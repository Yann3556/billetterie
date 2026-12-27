# Export des réservations (Spring Batch)

Le job `exportReservationsJob` (classe `ExportReservationsJobConfig`) a deux étapes :

| Étape | Type | Rôle |
|---|---|---|
| `exporterReservations` | lecture, transformation, écriture par paquets de 50 | `JpaPagingItemReader` lit les réservations filtrées, `ItemProcessor` les convertit, `JsonFileItemWriter` les écrit |
| `genererStatistiques` | tasklet | relit le fichier produit et calcule les statistiques |

**Lancement :** page `Exporter les réservations`, `POST /api/exports`, ou automatiquement chaque nuit à 2 h (toutes les réservations confirmées). L'heure se règle avec `billetterie.export.cron`. Pour une démonstration, `0 * * * * *` lance le job toutes les minutes.

**Filtres, tous facultatifs :** `evenementId`, `statut`, `du`, `au` (dates de réservation incluses). Un organisateur n'exporte que les réservations de ses événements.

**Fichiers**, dans le dossier `exports/` : `reservations_<origine>_<date>.json` et `statistiques_<origine>_<date>.json`, où l'origine est `auto` ou `u` suivi de l'identifiant de l'utilisateur.

## Fichier des réservations

Un tableau JSON, trié par identifiant. Dates au format ISO 8601, montants en euros.

```json
[
 {
  "id": 1,
  "dateReservation": "2026-12-25T15:30:00",
  "statut": "CONFIRMEE",
  "montantTotal": 70.00,
  "client": { "nom": "Alice Martin", "email": "alice@exemple.fr" },
  "evenement": { "id": 1, "nom": "Festival Électro de l'Ouest", "date": "2027-02-08T21:00:00", "lieu": "Grande Halle", "ville": "Vannes" },
  "billets": [
   { "code": "5f0c...", "categorie": "Standard", "prix": 35.00 },
   { "code": "a81e...", "categorie": "Standard", "prix": 35.00 }
  ]
 }
]
```

## Fichier de statistiques

Les billets vendus et le chiffre d'affaires ne comptent que les réservations `CONFIRMEE`.

```json
{
  "genereLe": "2026-12-25T15:31:00",
  "nbReservations": 1,
  "nbConfirmees": 1,
  "nbAnnulees": 0,
  "billetsVendus": 2,
  "chiffreAffaires": 70.00,
  "parEvenement": [
    { "evenementId": 1, "evenement": "Festival Électro de l'Ouest", "reservationsConfirmees": 1, "billetsVendus": 2, "chiffreAffaires": 70.00 }
  ]
}
```
