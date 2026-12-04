# Tester le backend avec Swagger

## Ce qui est déjà disponible

Le frontend Angular existe sous `src/main/webapp/app/`. L'accueil et les deux widgets sont dans `app/home/`; les listes et formulaires sont dans `app/entities/`; la recherche globale est dans `app/layouts/navbar/` et `app/search/`.

Le backend expose une documentation OpenAPI avec Swagger UI. En développement, le groupe Spring `dev` active aussi `api-docs`. Swagger UI est accessible à l'adresse `http://localhost:8080/swagger-ui/index.html`. Les routes `/v3/api-docs/**` exigent le rôle administrateur. La page Swagger du dépôt récupère le JWT dans le stockage navigateur sous `jhi-authenticationToken` et le joint aux requêtes.

## Étape 1 — Démarrer la base et le backend

Dans un terminal PowerShell ouvert à la racine du dépôt :

```powershell
& .\npmw.cmd run docker:db:up
& .\npmw.cmd run backend:start
```

Attendre le démarrage complet du backend. Vérifier ensuite `http://localhost:8080/management/health`; l'endpoint doit répondre avec un statut de santé `UP`.

## Étape 2 — Démarrer et vérifier le frontend

Dans un second terminal :

```powershell
& .\npmw.cmd start
```

Ouvrir `http://localhost:4200`. La page d'accueil et les liens vers les modules confirment que l'interface Angular démarre. Le frontend peut aussi servir à la démonstration, mais Swagger sera ouvert séparément sur le port `8080`.

## Étape 3 — Donner un JWT administrateur à Swagger

Ouvrir Swagger UI dans le navigateur : `http://localhost:8080/swagger-ui/index.html`.

Dans un terminal PowerShell, demander un jeton avec le compte de développement fourni par JHipster :

```powershell
$auth = Invoke-RestMethod `
  -Uri 'http://localhost:8080/api/authenticate' `
  -Method Post `
  -ContentType 'application/json' `
  -Body (@{ username = 'admin'; password = 'admin'; rememberMe = $false } | ConvertTo-Json)

$auth.id_token
```

Copier le texte retourné. Dans Swagger UI, ouvrir les outils développeur du navigateur (`F12`), sélectionner **Console**, puis exécuter la commande suivante en remplaçant `COLLER_LE_JETON_ICI` par le jeton copié :

```javascript
localStorage.setItem('jhi-authenticationToken', JSON.stringify('COLLER_LE_JETON_ICI'));
location.reload();
```

Il faut faire cette opération sur la page Swagger du port `8080`, car le stockage navigateur du frontend sur `4200` est séparé. Après le rechargement, Swagger peut charger le document OpenAPI et joindre automatiquement le jeton aux appels.

## Étape 4 — Essayer les endpoints

Dans Swagger, ouvrir une route, cliquer sur **Try it out**, remplir les paramètres ou le JSON, puis cliquer sur **Execute**. Pour les créations, noter chaque identifiant `id` renvoyé : les exemples suivants utilisent ces identifiants.

### A. Vérifier les listes

Essayer les routes `GET` suivantes :

| Endpoint           | Exemple de paramètres                                   |
| ------------------ | ------------------------------------------------------- |
| `/api/cliniques`   | `page=0`, `size=20`, `sort=nom,asc`                     |
| `/api/medecins`    | `page=0`, `size=20`, `q=Fall`, `specialite=Généraliste` |
| `/api/clients`     | `page=0`, `size=20`, `q=Diop`                           |
| `/api/animals`     | `page=0`, `size=20`, `q=Rex`                            |
| `/api/rendez-vous` | `page=0`, `size=20`, `date=2030-01-15`                  |

Les listes sont paginées. La réponse contient le tableau JSON et l'en-tête `X-Total-Count`.

### B. Créer les éléments de démonstration

Créer d'abord une clinique avec `POST /api/cliniques` :

```json
{
  "nom": "Clinique Swagger Démo",
  "adresse": "1 rue de la Démonstration, Dakar",
  "telephone": "+221 33 123 45 67"
}
```

Créer un médecin avec `POST /api/medecins`. Remplacer `ID_CLINIQUE` par l'identifiant retourné par la création précédente. Utiliser une adresse e-mail unique :

```json
{
  "nom": "Fall",
  "prenom": "Awa",
  "specialite": "Généraliste",
  "email": "awa.fall.swagger.demo@example.com",
  "clinique": { "id": ID_CLINIQUE }
}
```

Créer un client avec `POST /api/clients` :

```json
{
  "nom": "Diop",
  "prenom": "Moussa",
  "adresse": "Dakar",
  "telephone": "+221 77 123 45 67"
}
```

Créer un animal avec `POST /api/animals`, en remplaçant `ID_CLIENT` :

```json
{
  "nom": "Rex Swagger",
  "espece": "Chien",
  "dateNaissance": "2022-04-10",
  "poids": 12.5,
  "client": { "id": ID_CLIENT }
}
```

### C. Tester les règles métier des rendez-vous

Avec les identifiants créés, appeler `POST /api/rendez-vous` :

```json
{
  "date": "2030-01-15",
  "heure": "10:30",
  "motif": "Consultation de contrôle",
  "animal": { "id": ID_ANIMAL },
  "medecin": { "id": ID_MEDECIN },
  "clinique": { "id": ID_CLINIQUE }
}
```

La date doit être future. L'heure doit respecter le format 24 heures `HH:mm`. La clinique indiquée doit être celle du médecin.

Pour vérifier le conflit de créneau, renvoyer une seconde création avec le même médecin, la même date et la même heure. Le backend doit répondre `400 Bad Request` avec le code métier `creneauindisponible`. Tester également une date passée ou une clinique qui ne correspond pas au médecin : ces requêtes doivent être refusées.

Pour consulter le rendez-vous, essayer `GET /api/rendez-vous?date=2030-01-15&sort=heure,asc&page=0&size=20`.

### D. Tester recherche et tableau de bord

- `GET /api/search?query=Rex` : résultats globaux regroupés par type.
- `GET /api/animals?q=Rex` : recherche dans la liste des animaux.
- `GET /api/dashboard/animals/count` : total d'animaux, propriété `totalAnimals`.
- `GET /api/dashboard/appointments/today` : rendez-vous du jour, propriété `totalAppointments`.

## Étape 5 — Nettoyer les données de démonstration

Supprimer uniquement les objets créés pour cet essai, en commençant par les rendez-vous puis l'animal, le médecin, le client et enfin la clinique. Utiliser leurs propres identifiants retournés par Swagger; ne pas supprimer les données Faker existantes.

## Si Swagger n'affiche pas les routes

1. Vérifier que le backend est bien lancé sur le port `8080` et que le profil `dev` est actif.
2. Vérifier que le JWT administrateur est présent dans le stockage local du site Swagger, puis recharger la page.
3. Vérifier l'accès au document brut à `http://localhost:8080/v3/api-docs` après authentification.
