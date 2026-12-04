# Phase 4 — Recherche et tableau de bord

## Périmètre

La phase 4 comporte deux parcours complémentaires : une recherche globale depuis la navigation et une recherche paginée dans les listes métier. Le tableau de bord présente le nombre total d'animaux et le nombre de rendez-vous du jour.

La recherche globale interroge les clients, les animaux, les médecins et les cliniques. Dans chacune des cinq listes (clients, animaux, cliniques, médecins et rendez-vous), le champ commun utilise le paramètre `q`. Les filtres spécifiques restent combinables avec `q` : spécialité et clinique pour les médecins, date pour les rendez-vous. Les anciennes clés `nom` et `espece` restent acceptées par les API concernées pour les liens existants.

## API REST

| Fonction | Endpoint | Comportement |
|---|---|---|
| Recherche globale | `GET /api/search?query={terme}` | Résultats regroupés par clients, animaux, médecins et cliniques. |
| Liste des clients | `GET /api/clients?q={terme}&page=0&size=20` | Recherche paginée et `X-Total-Count`. |
| Liste des animaux | `GET /api/animals?q={terme}&page=0&size=20` | Recherche sur le nom et l'espèce, avec pagination. |
| Liste des cliniques | `GET /api/cliniques?q={terme}&page=0&size=20` | Recherche sur le nom, l'adresse et le téléphone. |
| Liste des médecins | `GET /api/medecins?q={terme}&specialite={filtre}&cliniqueId={id}` | Recherche sur l'identité, la spécialité, l'e-mail et la clinique, combinée aux filtres existants. |
| Liste des rendez-vous | `GET /api/rendez-vous?q={terme}&date=2026-12-03&page=0&size=20` | Recherche sur le motif, la date, l'heure et les données liées; le filtre de date reste actif. |
| Total des animaux | `GET /api/dashboard/animals/count` | Renvoie `totalAnimals`. |
| Rendez-vous du jour | `GET /api/dashboard/appointments/today` | Renvoie `totalAppointments`. |

Les endpoints de liste conservent la pagination JHipster et le nombre d'éléments dans `X-Total-Count`. Un terme vide laisse la liste non filtrée.

## Parcours Angular

- `app/layouts/navbar/` contient la recherche globale et `app/search/` affiche ses résultats.
- `app/shared/search/list-search` fournit le champ commun des cinq listes : libellé accessible, effacement et temporisation de 300 ms.
- Les composants de liste répercutent `q` dans l'URL. Le tri, la pagination et les filtres de rendez-vous ou de médecin conservent les critères en cours.
- `app/home/` affiche les deux widgets et `app/home/dashboard.service.ts` appelle les endpoints Angular.
- Les libellés du champ commun sont dans `i18n/fr/global.json`, sous `global.search.list`.

## Vérification manuelle

1. Dans chaque liste, chercher un terme présent dans un champ métier différent, par exemple une adresse de clinique ou une spécialité de médecin.
2. Vérifier que le terme reste dans l'URL pendant le tri et la pagination, puis l'effacer.
3. Dans la liste des médecins, combiner le terme avec la clinique ou la spécialité.
4. Dans la liste des rendez-vous, combiner un terme avec le filtre par date, puis changer le tri.
5. Ouvrir l'accueil et comparer les deux compteurs avec les endpoints du tableau de bord.
