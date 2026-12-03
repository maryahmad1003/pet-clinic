# Phase 3 — Rendez-vous

Ce document décrit la fonctionnalité Rendez-vous, les règles métier qu'elle applique et le chemin du code. Il sert de guide pour comprendre le module avant de le modifier ou de le présenter.

## Objectif fonctionnel

Un rendez-vous comporte une date, une heure au format `HH:mm`, un motif, un animal, un médecin et la clinique de ce médecin. La liste peut afficher tous les rendez-vous ou filtrer une journée. La création, la modification complète et la modification partielle passent par les validations du service Spring.

La durée d'un rendez-vous n'est pas modélisée dans le sujet ni dans le JDL actuel. Deux rendez-vous du même médecin sont donc considérés en conflit lorsqu'ils ont la même date et la même heure exacte.

## Règles métier

| Règle | Où elle est appliquée | Résultat en cas d'erreur |
|---|---|---|
| La date est obligatoire et ne peut pas précéder aujourd'hui. Pour un rendez-vous aujourd'hui, l'heure doit encore être à venir. | Validateur Angular, date minimale du formulaire et `RendezVousService` (horloge injectée). | HTTP 400 avec `error.datepassee` ou `error.heurepassee`. |
| L'heure est obligatoire et doit respecter `HH:mm` sur 24 heures (`00:00` à `23:59`). | Validateurs Angular, Bean Validation et `RendezVousService`. | HTTP 400 avec `error.heureobligatoire` ou `error.heureinvalide`. |
| Animal, médecin et clinique doivent être présents et exister à la création ou à la modification. | `RendezVousService`, puis contraintes relationnelles en base. | HTTP 400 avec une clé d'erreur spécifique à la relation manquante ou introuvable. |
| La clinique choisie doit être celle qui est rattachée au médecin. | Formulaire Angular : choix filtrés et clinique synchronisée au changement du médecin ; comparaison avec `MedecinRepository` côté serveur. | HTTP 400 avec `error.cliniquemedecin`. |
| Un médecin ne peut avoir qu'un rendez-vous à une date et heure données. | Vérification dans le service et contrainte unique Liquibase en base. | HTTP 400 avec `error.creneauindisponible`. |

La vérification dans le service donne un message métier clair. La contrainte unique protège aussi la base lorsqu'une requête concurrente passe au même moment. Elle porte sur `(medecin_id, date, heure)`. Les trois relations d'un rendez-vous sont désormais obligatoires.

## Parcours d'une requête

L'application générée utilise Spring WebFlux et R2DBC. Le backend de ce dépôt est réactif ; il n'utilise pas les repositories JPA décrits dans certaines versions du sujet.

```text
Liste / formulaire Angular
  → RendezVousService Angular
  → RendezVousResource REST
  → RendezVousService (règles métier)
  → RendezVousRepository + AnimalRepository + MedecinRepository + CliniqueRepository
  → MySQL via R2DBC
```

Les emplacements principaux sont :

- `src/main/webapp/app/entities/rendez-vous/list/` : liste paginée et filtre par date.
- `src/main/webapp/app/entities/rendez-vous/update/` : formulaire, validation de date et cohérence médecin/clinique.
- `src/main/webapp/app/entities/rendez-vous/service/rendez-vous.service.ts` : appels HTTP et conversion de la date.
- `src/main/java/com/petclinic/app/web/rest/RendezVousResource.java` : endpoints REST et pagination.
- `src/main/java/com/petclinic/app/service/RendezVousService.java` : validation de la date, des relations et du créneau.
- `src/main/java/com/petclinic/app/repository/RendezVousRepository.java` : persistance et recherche des conflits.
- `src/main/java/com/petclinic/app/repository/RendezVousRepositoryInternalImpl.java` : requête paginée filtrée par date avec relations chargées.
- `src/main/resources/config/liquibase/changelog/20261201090000_rendez_vous_medecin_creneau_unique.xml` : garde-fou unique en base.
- `src/main/resources/config/liquibase/changelog/20261203120000_rendez_vous_relations_required.xml` : vérifie les relations existantes, la cohérence médecin/clinique et le mapping historique des lignes Faker `1–30`, puis rend les trois clés obligatoires. Si les données existantes sont incohérentes, Liquibase arrête la migration pour permettre leur correction avant reprise.
- `src/main/resources/config/liquibase/fake-data/rendez_vous.csv` : rendez-vous de démonstration reliés à un animal, un médecin et la clinique correspondante. Une migration de contexte Faker rattache aussi les anciennes lignes de démonstration lors d'une mise à jour.

Les migrations Faker historiques et `rendez_vous.csv` ne sont pas modifiés : Liquibase conserve leurs sommes de contrôle. La nouvelle migration vérifie les lignes réellement présentes, y compris le mapping `1–30` explicitement utilisé par l'ancien changeset de liaison.

## API REST

La ressource de base est `/api/rendez-vous`. Les opérations CRUD existantes restent disponibles. La liste prend un paramètre `date` optionnel et conserve la pagination JHipster :

```http
GET /api/rendez-vous?date=2026-12-02&page=0&size=20&sort=heure,asc
```

Sans `date`, l'API renvoie la liste paginée complète. Avec `date`, elle renvoie uniquement les rendez-vous de cette journée et le nombre total correspondant dans `X-Total-Count`.

Exemple de corps de création ; les relations sont envoyées sous forme d'objets contenant leur identifiant :

```json
{
  "date": "2026-12-02",
  "heure": "10:30",
  "motif": "Vaccination annuelle",
  "animal": { "id": 12 },
  "medecin": { "id": 4 },
  "clinique": { "id": 2 }
}
```

L'identifiant de clinique doit être celui du médecin `4`. L'heure est une chaîne de 24 heures (`00:00` à `23:59`).

## Modification et validation

Les opérations `POST`, `PUT` et `PATCH` appellent le service. Un `PATCH` commence par lire le rendez-vous existant, fusionne les champs fournis, puis valide l'état complet avant sauvegarde. Un rendez-vous historique existant peut rester affiché ; une tentative de le modifier avec une date passée est rejetée.

Le formulaire Angular empêche la sélection d'une date antérieure à aujourd'hui et signale une heure déjà passée pour la journée courante. Il ne propose que la clinique du médecin sélectionné et la met à jour quand le médecin change. Le serveur refait ces contrôles et confirme l'existence des trois relations : la validation du navigateur ne remplace jamais celle du backend. Le filtre par date reste actif lors du tri et de la pagination, y compris lorsque le tri utilise le nom d'un animal, d'un médecin ou d'une clinique.

## Tests

- `src/test/java/com/petclinic/app/service/RendezVousServiceTest.java` couvre l'heure passée ou invalide, les relations absentes ou inconnues, la clinique incohérente, les conflits, les mises à jour `PUT` et les fusions `PATCH`.
- `src/test/java/com/petclinic/app/web/rest/RendezVousResourceIT.java` couvre les refus REST correspondants, les médecins différents au même créneau, le tri relationnel avec filtre par date et le nettoyage des seules lignes créées par chaque test.
- Les composants Angular ont des tests du formulaire, de la synchronisation médecin/clinique, et de la conservation du filtre de date lors du tri et de la pagination.

Commandes ciblées pour lancer les tests :

```bash
./mvnw -Dskip.installnodenpm -Dskip.npm -Dtest=RendezVousServiceTest test
./mvnw -Dskip.installnodenpm -Dskip.npm -Dit.test=RendezVousResourceIT verify
```

Les tests d'intégration utilisent MySQL/Testcontainers comme le reste du projet. Il faut que Docker soit disponible. Les commandes ci-dessus sont documentées pour la vérification ; l'exécution éventuelle dépend de l'environnement local.

Pour cette mise à jour, la compilation Maven propre inclut les sources de tests, les 17 tests unitaires `RendezVousServiceTest` passent, et la suite Angular passe avec 555 tests. Le build Angular de développement passe également. Les migrations Liquibase ont été appliquées sur une base scratch vierge puis rejouées sur un schéma simulant une base historique ; les trois clés relationnelles sont non nulles après migration. `RendezVousResourceIT` a été compilé, mais son exécution Testcontainers reste à faire dans un environnement où Docker est disponible.

## Démonstration manuelle

1. Crée un rendez-vous futur avec un animal, un médecin et la clinique de ce médecin.
2. Essaie une date passée, puis une heure déjà passée aujourd'hui : le formulaire signale les deux cas et le backend protège aussi l'API.
3. Change le médecin : le formulaire sélectionne sa clinique et ne propose pas une autre clinique ; le backend refuse aussi une relation incohérente envoyée directement à l'API.
4. Crée un second rendez-vous pour le même médecin à la même date et heure : il est refusé.
5. Ouvre la liste et saisis une date pour vérifier que seuls les rendez-vous du jour sélectionné apparaissent ; efface le filtre pour revenir à la liste complète.

## Périmètre reporté

La vue calendrier est un bonus du sujet et n'est pas incluse. La liste par jour répond au besoin obligatoire. La durée d'une consultation et les conflits entre plages qui se chevauchent ne peuvent pas être calculés tant qu'une durée ou une heure de fin n'est pas définie dans le modèle.
