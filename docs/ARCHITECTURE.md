# Architecture et choix techniques

## Couches

```
Navigateur                         Client de l'API (Swagger, Postman)
    |                                   |
web/  (contrôleurs Thymeleaf)      api/  (contrôleurs REST, JSON)
    \                                   /
     \-------------  service/  --------/       règles métier, transactions, droits
                        |
                  repository/                  Spring Data JPA
                        |
                    PostgreSQL

batch/ : job Spring Batch, lancé par ExportService (à la demande ou chaque nuit à 2 h)
```

- Les deux types de contrôleurs appellent les **mêmes services** : une règle métier n'est écrite qu'une fois.
- Les services renvoient des **DTO** (`dto/`), jamais les entités : le JSON ne dépend pas de la base et le mot de passe ne peut pas sortir.
- Les erreurs métier sont des exceptions traduites au bord : JSON `application/problem+json` côté API (`ApiErreurs`), message dans la page côté web (`WebErreurs`).

## Modèle de données

```mermaid
erDiagram
    UTILISATEUR ||--o{ EVENEMENT : organise
    UTILISATEUR ||--o{ RESERVATION : effectue
    LIEU ||--o{ EVENEMENT : accueille
    EVENEMENT ||--o{ CATEGORIE_BILLET : propose
    EVENEMENT ||--o{ RESERVATION : concerne
    RESERVATION ||--|{ BILLET : contient
    CATEGORIE_BILLET ||--o{ BILLET : tarife
    RESERVATION ||--|{ HISTORIQUE_STATUT : trace
```

| Table | Colonnes |
|---|---|
| `utilisateur` | id, nom, email (unique), mot_de_passe (BCrypt), role (CLIENT, ORGANISATEUR, ADMIN) |
| `lieu` | id, nom, adresse, ville, capacite |
| `evenement` | id, nom, description, date_evenement, capacite_max, places_reservees, statut (PUBLIE, ANNULE), lieu_id, organisateur_id |
| `categorie_billet` | id, evenement_id, nom, tarif, nb_places, places_reservees ; (evenement_id, nom) unique |
| `reservation` | id, date_reservation, statut (CONFIRMEE, ANNULEE), montant_total, client_id, evenement_id |
| `billet` | id, code (unique), prix, reservation_id, categorie_id |
| `historique_statut` | id, reservation_id, ancien_statut, nouveau_statut, date_changement, auteur, motif |

Les tables sont créées par Hibernate au premier lancement ; le script équivalent est dans [schema.sql](schema.sql).
Spring Batch ajoute ses propres tables `batch_*` (suivi des exécutions).

`billet.prix` recopie le tarif au moment de l'achat : changer un tarif ne modifie pas les ventes passées.

## Éviter la surréservation

**Le problème.** Il reste 1 place. Deux clients lisent « 1 place » au même instant, puis réservent tous les deux : 2 billets vendus pour 1 place.

**La solution.** Le test et la mise à jour se font dans une seule requête :

```sql
UPDATE categorie_billet
SET places_reservees = places_reservees + :nb
WHERE id = :id AND places_reservees + :nb <= nb_places
```

PostgreSQL verrouille la ligne pendant l'UPDATE. La deuxième requête attend la première, puis relit la valeur à jour : la condition est fausse, 0 ligne modifiée, la réservation est refusée (409).

- La même requête s'applique à l'événement et à chaque catégorie, dans **une seule transaction** : si une catégorie manque de places, tout est annulé.
- Les lignes sont toujours verrouillées dans le même ordre (événement, puis catégories par id) pour éviter les interblocages.
- Une contrainte `CHECK` en base refuse tout dépassement, même en cas de bug.
- Quand un organisateur modifie la capacité, l'événement est verrouillé (`SELECT ... FOR UPDATE`) : aucune réservation ne passe entre le contrôle et l'enregistrement.

**Pourquoi pas un verrou optimiste (`@Version`) ?** Sur un événement très demandé, presque toutes les transactions échoueraient et devraient être rejouées. L'UPDATE conditionnel est plus simple et n'échoue que s'il n'y a vraiment plus de place.

## Autres choix

| Choix | Raison |
|---|---|
| Option B, Spring Batch | Un export périodique est un traitement par lots ; pas de serveur de messages à installer |
| Thymeleaf | Vu en cours, pas de second projet à maintenir |
| Spring Security | Formulaire et session pour le site, HTTP Basic sans session pour l'API |
| H2 | Seulement pour les tests et l'essai rapide ; la base de l'application est PostgreSQL |
| Événement avec réservations : annulé au lieu d'effacé | Garde la trace des ventes et l'historique |

## Règles de gestion

1. Le total des places des catégories ne dépasse pas la capacité de l'événement, qui ne dépasse pas celle du lieu.
2. On ne réserve que pour un événement publié et à venir, 10 billets au maximum par réservation.
3. Le client annule ses réservations ; l'organisateur annule celles de ses événements ; jamais après la date de l'événement.
4. Annuler libère les places. Une réservation ne s'annule qu'une fois.
5. Chaque changement de statut ajoute une ligne d'historique (date, auteur, motif).
6. On ne descend pas le nombre de places d'une catégorie sous le nombre déjà vendu.
7. Un organisateur ne voit et ne modifie que ses événements ; l'administrateur voit tout.
