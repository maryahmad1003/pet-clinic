# Phase 5 — Consolidation finale

## Objectif

La branche `feature/p5-consolidation` rassemble les corrections des règles de rendez-vous et la consolidation de la recherche sur les listes. Elle prépare la revue croisée, le compte rendu technique et la démonstration finale.

## Travaux consolidés

- Le service valide la date, l'heure, l'existence des relations et la cohérence entre médecin et clinique. La base impose les relations requises et l'unicité du créneau médecin/date/heure.
- La recherche paginée est harmonisée sur les cinq listes avec un paramètre `q`, conservation des filtres métier, du tri et de la pagination.
- La recherche des rendez-vous couvre le motif, la date, l'heure et les données liées; le filtre par jour reste actif. Les colonnes de tri utilisées par la liste sont explicitement autorisées dans la requête.
- La recherche globale, les deux widgets du tableau de bord et leurs endpoints REST sont conservés depuis la phase 4.
- Les libellés de recherche commune sont centralisés dans les traductions françaises.
- Les guides des phases 3 et 4, l'architecture et les consignes de démarrage sont référencés dans le README.

## Revue croisée à consigner

La revue technique de consolidation a guidé les changements ci-dessus. La validation par un autre stagiaire doit être renseignée par les personnes qui l'effectuent; ce dépôt ne doit pas attribuer une revue ou une démonstration à quelqu'un sans son accord.

| Module relu | Stagiaire qui a testé | Stagiaire responsable du module | Résultat / anomalie | Date |
|---|---|---|---|---|
| Cliniques et médecins | À compléter | À compléter | À compléter | À compléter |
| Clients et animaux | À compléter | À compléter | À compléter | À compléter |
| Rendez-vous | À compléter | À compléter | À compléter | À compléter |
| Recherche et tableau de bord | À compléter | À compléter | À compléter | À compléter |

Pour chaque ligne, le testeur note le scénario exécuté, le résultat observé, les anomalies ouvertes ou corrigées, puis le lien vers la documentation correspondante.

## Vérifications techniques

Les tests unitaires des règles métier de rendez-vous sont dans `RendezVousServiceTest`. Les tests REST d'intégration utilisent Testcontainers et nécessitent Docker. Les composants Angular ont leurs tests unitaires dans les fichiers `*.spec.ts` correspondants.

```bash
./mvnw "-Dskip.installnodenpm=true" "-Dskip.npm=true" -Dtest=RendezVousServiceTest test
./mvnw "-Dskip.installnodenpm=true" "-Dskip.npm=true" -Dit.test=RendezVousResourceIT verify
./npmw test -- --watch=false
./npmw run webapp:build:dev
```

Sous Windows PowerShell, utiliser `& .\mvnw.cmd` et `& .\npmw.cmd` avec les mêmes arguments. Le test d'intégration REST doit être exécuté avec Docker disponible.

Sur cette branche, `mvn "-Dskip.installnodenpm=true" "-Dskip.npm=true" -Dtest=RendezVousServiceTest clean test` passe avec 18 tests et aucune erreur. `npm.cmd run lint`, `npm.cmd run webapp:build:dev` et `npm.cmd test -- --watch=false` passent également. Le build Angular affiche des avertissements de dépréciation Sass déjà présents dans les feuilles de style du projet. Les tests REST Testcontainers n'ont pas été lancés : le moteur Docker n'est pas disponible dans l'environnement courant.

## Démonstration finale

1. Présenter le modèle JDL et les modules de gestion.
2. Rechercher un terme dans la barre globale, puis dans une liste, et montrer qu'il est conservé avec le tri et la pagination.
3. Filtrer les médecins par clinique/spécialité et les rendez-vous par date.
4. Montrer les deux widgets du tableau de bord et leurs endpoints.
5. Créer un rendez-vous valide, puis montrer le refus d'un créneau occupé ou d'une clinique qui ne correspond pas au médecin.
6. Présenter les résultats des tests disponibles et le journal hebdomadaire.

| Préparation de la démonstration | À renseigner |
|---|---|
| Encadrant et date | À confirmer |
| Machine / environnement | À confirmer |
| Données préparées | À confirmer |
| Retour de l'encadrant et suites | À compléter après la démonstration |
