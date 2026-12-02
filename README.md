# SafeWork — version 2

**Signalement et suivi des incidents de sécurité au travail.** Application Android SaaS multi-entreprises.
Binôme : Yassine Aounallah et Yassine Laribi. Mini-projet de développement mobile Android.

> Projet **100 % gratuit** : Firebase plan Spark (sans carte bancaire), Cloudflare Worker gratuit, pas de Google Play (APK).

| Document | Contenu |
|---|---|
| [`docs/05_GUIDE_COMPLET.md`](docs/05_GUIDE_COMPLET.md) | **Guide complet, à lire en premier** : toute l'application de la création aux tests, la base de données et comment la voir, les décisions de l'IA vérifiées |
| [`docs/07_AUDIT_ET_FEUILLE_DE_ROUTE.md`](docs/07_AUDIT_ET_FEUILLE_DE_ROUTE.md) | Audit complet (textes coupés corrigés, testés de 100 % à 200 % de police), priorités P0/P1/P2, pourquoi on garde Java |
| [`docs/08_PROTECTION_ANTI_COPIE.md`](docs/08_PROTECTION_ANTI_COPIE.md) | Protection contre la copie (droit d'auteur, R8, secrets côté serveur), audit de sécurité du Worker, comment lancer Strix |
| [`docs/marketing/ETUDE_MARCHE.md`](docs/marketing/ETUDE_MARCHE.md) | Étude de marché sourcée : chiffres OIT et Assurance Maladie, DUERP, concurrents, segments, plan de validation client |
| [`docs/identite/README.md`](docs/identite/README.md) | Identité visuelle : symbole « Parole » (triangle de danger qui parle), couleurs, fichiers, règles d'usage |
| [`docs/marketing/GUIDE_PUBLICATION.md`](docs/marketing/GUIDE_PUBLICATION.md) | **Prêt à publier** : carrousel LinkedIn en PDF, plaquette A4, où publier (France, pays francophones, international), textes FR/EN |
| [`docs/marketing/KIT_MARKETING.md`](docs/marketing/KIT_MARKETING.md) | Kit marketing : positionnement, slogans, textes LinkedIn / Facebook / e-mail, script vidéo, [5 visuels](docs/marketing/visuels/) |
| [`docs/PROMPT_MAITRE_V3.md`](docs/PROMPT_MAITRE_V3.md) | Prompt complet pour continuer le projet dans une nouvelle session Claude |
| [`docs/04_EVAL_IA.md`](docs/04_EVAL_IA.md) | Évaluation de l'IA sur 16 vraies photos et architecture de l'IA (quota, apprentissage par corrections) |
| [`docs/SOUTENANCE_V2.md`](docs/SOUTENANCE_V2.md) | **Dossier de soutenance** : fichiers et relations, schémas, scénario de démo, questions du professeur |
| [`docs/03_TESTS_V2.md`](docs/03_TESTS_V2.md) | Résultats des tests (parcours A à E, règles, IA, hors-ligne) + [captures](docs/captures/) |
| [`docs/02_PLAN_V2.md`](docs/02_PLAN_V2.md) · [`docs/01_ANALYSE_V1.md`](docs/01_ANALYSE_V1.md) | Plan de la v2 et analyse de la v1 |
| [`docs/PROMPT_2_V2.md`](docs/PROMPT_2_V2.md) · [`CLAUDE.md`](CLAUDE.md) | Consignes (prompt 2 prioritaire pour l'architecture, prompt 1 pour les fonctionnalités) |

La **version 1** est conservée sous le tag Git `v1.0`.

## Ce que fait l'application

- **Ouvrier** : signale un danger en moins de 30 secondes (photo, GPS, type, gravité, description, dictée vocale), suit ses signalements, reçoit les notifications.
- **Responsable sécurité** : est prévenu tout de suite, assigne une action corrective avec une échéance, ajoute la photo de preuve, clôture ; tableau de bord et résumé IA.
- **Admin** : crée l'entreprise, invite l'équipe avec des codes (le code fixe le rôle), gère les membres et les zones.
- **IA** : ML Kit (sur le téléphone) puis Gemini via Firebase AI Logic proposent des suggestions **modifiables**, jamais une décision automatique.

## Organisation du code

```
app/src/main/java/com/safework/app/
    activities/   10 Activities (une par écran, navigation par Intent)
    adapters/     IncidentAdapter, NotificationAdapter, MembreAdapter (RecyclerView), RaccourciAdapter (GridView)
    models/       Entreprise, Zone, Invitation, Utilisateur, Incident, HistoriqueStatut, ActionCorrective, Notification
    config/       FirebaseConfig (tout Firebase), WorkerConfig (push), NotificationService (réception FCM)
    ia/           AIService (ML Kit + Gemini)
    utils/        Constantes, DateUtils, ImageUtils, UiUtils, RappelWorker
firestore.rules   règles de sécurité (notre « serveur »)
tests-regles/     37 tests des règles sur l'émulateur Firestore
worker/           Cloudflare Worker des notifications push (TypeScript)
donnees-demo/     données de démonstration pour l'émulateur local
docs/             documents du projet et de la soutenance
```

Stack : Java 17 · vues XML Material 3 · ViewBinding · Firebase Auth + Firestore + Messaging + AI Logic · ML Kit · MPAndroidChart · WorkManager · minSdk 26 / targetSdk 36 · AGP 9.3.3 · Gradle 9.6.0.

## Lancer l'application (sans compte Firebase, avec l'émulateur local)

Il faut Android Studio (et son émulateur) et **Node.js LTS** (https://nodejs.org).

1. Démarrer l'émulateur Firebase avec les données de démo (laisser ce terminal ouvert) :

```powershell
cd tests-regles; npm install; npm run demo
```

2. Ouvrir le projet dans Android Studio (File → Open → ce dossier) puis ▶ **Run** sur un émulateur Android.
   En ligne de commande :

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; .\gradlew installDebug
```

Sans `google-services.json`, l'application de debug se connecte automatiquement à l'émulateur local (projet `demo-safework`). L'interface de l'émulateur est sur http://127.0.0.1:4000.

### Comptes de démonstration (émulateur local uniquement)

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Admin (responsable) | `chef@safework.fr` | `demo1234` |
| Ouvrier | `marc@safework.fr` | `demo1234` |

Entreprise « Chantier Demo » avec 3 zones et 2 incidents. Codes d'invitation déjà créés : `ACZ87LZX` (ouvrier) et `D9489U5C` (responsable), valables jusqu'au 05/12/2026 ; l'admin peut en générer d'autres dans Profil → « Gérer l'équipe et les zones ».

## Tests

```powershell
.\gradlew testDebugUnitTest
```
```powershell
.\gradlew lintDebug
```
```powershell
cd tests-regles; npm test
```
```powershell
cd worker; npm install; npm run verifier
```

## Passer au vrai projet Firebase (à faire par vous, gratuit)

1. https://console.firebase.google.com → « Ajouter un projet » → **rester sur le plan Spark** (ne jamais passer en Blaze).
2. Ajouter une application Android, package **`com.safework.app`**, télécharger `google-services.json` dans `app/` (il est ignoré par Git).
3. **Authentication** → activer « E-mail/Mot de passe ». **Firestore** → créer la base (mode production, région `eur3`).
4. Publier les règles : `cd tests-regles; npx firebase login; npx firebase deploy --only firestore:rules --project <id-du-projet>`.
5. **Firebase AI Logic** → « Commencer » → fournisseur **Gemini Developer API** (niveau gratuit). C'est ce qui active les vraies suggestions de l'IA.
6. Recompiler : avec `google-services.json`, l'app utilise le vrai projet (l'émulateur n'est plus utilisé).

## Notifications push (Cloudflare Worker, gratuit)

1. Compte gratuit sur https://dash.cloudflare.com/sign-up (sans carte).
2. Console Firebase → Paramètres du projet → Comptes de service → « Générer une nouvelle clé privée » (fichier JSON, **à ne jamais mettre dans Git**).
3. Dans `worker/` :

```powershell
npx wrangler login
```
```powershell
npx wrangler kv namespace create CACHE
```

   Coller l'identifiant obtenu et l'id du projet Firebase dans `wrangler.toml`, puis :

```powershell
npx wrangler secret put FIREBASE_SERVICE_ACCOUNT
```
```powershell
npm run deployer
```

4. Mettre l'adresse du Worker dans `gradle.properties` : `safework.workerUrl=https://safework-notifications.<vous>.workers.dev`, puis recompiler.

Sans Worker, les notifications in-app (cloche, écran Notifications) fonctionnent quand même.

## Release (APK signé)

La clé de signature se crée **vous-mêmes** (elle ne doit jamais être dans Git) :

```powershell
keytool -genkeypair -v -keystore safework-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias safework
```

Ensuite : `keystore.properties` (ignoré par Git) + `signingConfigs` dans `app/build.gradle.kts`, puis `.\gradlew assembleRelease`.
