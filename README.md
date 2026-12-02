<p align="center">
  <img src="docs/identite/rendus/safework-icone-app.png" width="112" alt="Icône SafeWork">
</p>

<h1 align="center">SafeWork</h1>

<p align="center">
  Application Android pour signaler un danger au travail en 30 secondes,<br>
  et le suivre jusqu'à sa résolution.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/badge/Firebase-Firestore%20%C2%B7%20Auth%20%C2%B7%20FCM-FFCA28?logo=firebase&logoColor=black" alt="Firebase">
  <img src="https://img.shields.io/badge/IA-ML%20Kit%20%2B%20Gemini-4285F4?logo=google&logoColor=white" alt="ML Kit et Gemini">
  <img src="https://img.shields.io/badge/licence-propri%C3%A9taire-0F2340" alt="Licence propriétaire">
</p>

<p align="center">
  <img src="docs/marketing/visuels/sources/m_accueil.png" width="230" alt="Accueil">
  <img src="docs/marketing/visuels/sources/m_signalement.png" width="230" alt="Nouveau signalement">
  <img src="docs/marketing/visuels/sources/m_liste.png" width="230" alt="Liste des incidents">
</p>

## Le problème

En France, 783 personnes sont mortes d'un accident du travail en 2025 (Assurance Maladie, chiffres publiés en octobre 2026). Avant un accident, il y a souvent un danger visible que personne n'a signalé, parce que le signalement se fait à l'oral, sur papier ou sur WhatsApp, et que le responsable sécurité l'apprend trop tard.

SafeWork donne à chaque ouvrier un gros bouton orange : une photo, quelques secondes, et le responsable est prévenu. Le danger est ensuite suivi jusqu'à sa résolution, avec une photo de preuve.

## Fonctionnalités

**Ouvrier.** Signale un danger avec photo, position GPS, type, gravité et description (dictée vocale possible). Suit ses signalements et reçoit une notification à chaque étape.

**Responsable sécurité.** Reçoit une notification immédiate, assigne une action corrective avec une échéance, ajoute la photo de preuve et clôture. Le tableau de bord montre les incidents par zone et par gravité, le temps moyen de résolution et un résumé automatique.

**Gérant (admin).** Crée l'entreprise et ses zones, invite l'équipe avec des codes qui fixent le rôle de chacun, active ou désactive les membres.

**IA.** ML Kit reconnaît les objets sur le téléphone, même sans réseau. Gemini (Firebase AI Logic) propose ensuite le type, la gravité, une description et des actions correctives. Tout reste modifiable : l'IA ne décide jamais seule. Sur un test avec 16 vraies photos de dangers, elle a proposé le bon type 15 fois ([évaluation](docs/04_EVAL_IA.md)).

**Terrain.** Fonctionne hors ligne (envoi automatique au retour du réseau), reste lisible de 100 % à 200 % de taille de texte, thème sombre et clair, interface 100 % en français.

## Architecture

```mermaid
flowchart LR
    A[Application Android<br>Java 17, 10 Activities] -->|Auth, lecture, écriture| F[(Firestore<br>règles de sécurité)]
    A -->|photo + contexte| G[Gemini<br>Firebase AI Logic]
    A -->|POST /notifier + jeton Firebase| W[Cloudflare Worker<br>TypeScript]
    W -->|vérifie le membre, trouve les destinataires| F
    W -->|FCM HTTP v1| P[Téléphones des destinataires]
```

Il n'y a pas de serveur payant : les règles Firestore font office de backend (isolation des entreprises, rôles, cycle de vie des incidents) et un Cloudflare Worker gratuit envoie les notifications push. Tout tourne sur des offres gratuites (Firebase Spark, Cloudflare Workers Free).

```
app/src/main/java/com/safework/app/
    activities/   10 écrans, navigation par Intent
    adapters/     listes (RecyclerView avec DiffUtil, GridView)
    models/       Entreprise, Zone, Invitation, Utilisateur, Incident, HistoriqueStatut, ActionCorrective, Notification
    config/       FirebaseConfig (tout Firebase), WorkerConfig (push), NotificationService (FCM)
    ia/           AIService (ML Kit + Gemini, cache, limite quotidienne)
    utils/        dates, images (cache et décodage en arrière-plan), interface, rappels WorkManager
firestore.rules   règles de sécurité
tests-regles/     tests des règles sur l'émulateur Firestore
worker/           Worker des notifications (TypeScript) et ses tests
docs/             documentation du projet
```

**Technologies.** Java 17, vues XML Material 3, ViewBinding, Firebase Auth, Firestore, Cloud Messaging et AI Logic, ML Kit Image Labeling, MPAndroidChart, WorkManager, Cloudflare Workers. minSdk 26, targetSdk 36.

## Sécurité et qualité

| Vérification | Résultat |
|---|---|
| Tests des règles Firestore (isolation des entreprises, rôles, clôture avec preuve) | 42 tests |
| Tests unitaires (IA, modèles, résumé du tableau de bord) | 23 tests |
| Tests de sécurité du Worker (identifiants refusés s'ils sortent de l'entreprise) | 4 tests |
| Android Lint | 0 erreur |
| Version release | R8 (code réduit et renommé), aucun journal de débogage |

Les secrets (compte de service Firebase) restent dans le Worker, jamais dans l'application ni dans le dépôt.

## Lancer le projet

Il faut Android Studio et Node.js LTS. Sans compte Firebase, la version de debug se connecte toute seule à l'émulateur Firebase local.

1. Démarrer l'émulateur Firebase avec les données de démonstration (laisser ce terminal ouvert) :

```powershell
cd tests-regles; npm install; npm run demo
```

2. Ouvrir le projet dans Android Studio, puis **Run** sur un émulateur Android. En ligne de commande :

```powershell
.\gradlew installDebug
```

Comptes de démonstration, valables **uniquement sur l'émulateur local** : `chef@safework.fr` (admin) et `marc@safework.fr` (ouvrier), mot de passe `demo1234`.

### Tests

```powershell
.\gradlew testDebugUnitTest lintDebug
```
```powershell
cd tests-regles; npm test
```
```powershell
cd worker; npm install; npm test
```

### Vrai projet Firebase, notifications et version signée

La configuration complète (projet Firebase sur le plan gratuit, Worker Cloudflare, clé de signature) est décrite pas à pas dans [l'installation complète](docs/09_INSTALLATION.md). Les fichiers sensibles (`google-services.json` de production, clé de signature, `keystore.properties`) ne sont jamais versionnés.

## Documentation

| Document | Contenu |
|---|---|
| [Guide complet](docs/05_GUIDE_COMPLET.md) | Toute l'application, fichier par fichier, avec des extraits de code |
| [Installation complète](docs/09_INSTALLATION.md) | Vrai projet Firebase, Worker de notifications, version signée |
| [Évaluation de l'IA](docs/04_EVAL_IA.md) | Test sur 16 vraies photos, architecture de l'IA |
| [Tests](docs/03_TESTS_V2.md) | Parcours testés de bout en bout, captures |
| [Audit et feuille de route](docs/07_AUDIT_ET_FEUILLE_DE_ROUTE.md) | Ce qui est fait, ce qui reste, priorités |
| [Protection et sécurité](docs/08_PROTECTION_ANTI_COPIE.md) | Ce qui protège le projet, audit du Worker |
| [Identité visuelle](docs/identite/README.md) | Le symbole « Parole », couleurs, règles d'usage |
| [Étude de marché](docs/marketing/ETUDE_MARCHE.md) | Chiffres sourcés, concurrents, segments |
| [Dossier de soutenance](docs/SOUTENANCE_V2.md) | Schémas, scénario de démonstration |

## Auteur

Yassine Aounallah. Projet réalisé dans le cadre d'un mini-projet de développement mobile Android.

## Licence

Code source sous licence propriétaire, tous droits réservés : voir [LICENSE](LICENSE). SafeWork aide à signaler les dangers ; il ne remplace pas les secours. En cas de danger grave et immédiat, appelez le 112.
