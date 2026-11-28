# SafeWork

**Signalement et suivi des incidents de sécurité au travail** : application Android SaaS multi-entreprises.
Binôme : Yassine Aounallah et Yassine Laribi. Mini-projet de développement mobile Android.

> Le cahier des charges complet est dans [`CLAUDE.md`](CLAUDE.md).
> Projet **100 % gratuit** : Firebase plan Spark, sans carte bancaire et sans Play Store (APK signé).

## Stack

Java 17 · MVVM (Activity → ViewModel → Repository → Firebase) · Material 3 · ViewBinding ·
Firebase Auth + Firestore (hors-ligne) · Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`) ·
minSdk 26 / targetSdk 36 / compileSdk 36 · AGP 9.3.3 · Gradle 9.6.0.

## Avancement

| Phase | Contenu | État |
|---|---|---|
| 0 | Projet Java, Gradle, Version Catalog, packages, Git, `CLAUDE.md` | ✅ |
| 1 | Design system clair/sombre, typographie, composants, icône adaptative, Splash | ✅ (écran de démo) |
| 2 | Modèles + énumérations, `Resource<T>`, dépôts Firebase, émulateurs | ✅ (16 tests unitaires) |
| 3 → 13 | Authentification, écrans, IA, notifications, tableau de bord, release | ⏳ |

## Ce que vous devez faire vous-mêmes (gratuit)

1. **Valider l'`applicationId`** : `com.safework.app` est proposé. Il ne faut plus le changer une fois enregistré dans Firebase.
2. **Créer le projet Firebase** sur https://console.firebase.google.com :
   - « Ajouter un projet » → nom `SafeWork` → Google Analytics facultatif.
   - **Rester sur le plan Spark** : ne jamais cliquer sur « Passer au forfait Blaze ».
   - « Ajouter une application » → Android → package `com.safework.app` → télécharger **`google-services.json`**.
   - Copier ce fichier dans `app/google-services.json`. Il est ignoré par Git.
   - Menu **Authentication** → « Commencer » → activer **E-mail/Mot de passe**.
   - Menu **Firestore Database** → « Créer une base de données » → emplacement `eur3` (Europe) → **mode production**.
3. **Créer un compte Cloudflare gratuit** sur https://dash.cloudflare.com/sign-up, sans carte. Il ne servira qu'à la phase 9 (notifications push).
4. **Installer Node.js LTS** (https://nodejs.org), nécessaire pour la Firebase Local Emulator Suite et les tests des règles (phase 3).

Sans `google-services.json`, l'application compile et se lance quand même, avec un message « Firebase n'est pas encore configuré ».

## Lancer le projet

- **Android Studio** : File → Open → ce dossier → attendre le Gradle Sync → ▶ Run.
- **Ligne de commande** (émulateur ouvert ou téléphone branché) :

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; .\gradlew installDebug
```

## Tests

```powershell
.\gradlew testDebugUnitTest
```
```powershell
.\gradlew lintDebug
```

## Architecture (packages)

```
com.safework.app
  data/enums        Role, TypeDanger, Gravite, Statut, StatutAction
  data/model        Entreprise, Zone, Invitation, Utilisateur, Incident, HistoriqueStatut,
                    ActionCorrective, Notification, Photo
  data/repository   FirestoreChemins, AuthRepository, IncidentRepository
  data/remote       FirebaseProvider (cache hors-ligne, émulateurs) — puis AIService (phase 6)
  ui/common         Badges, StatutStepperView, EdgeToEdgeUtils
  ui/demo           DesignSystemActivity (démo des composants)
  util              Resource<T>, FirebaseErreurs, FirestoreLiveData, TaskLiveData, ThemeManager
```

L'ancienne version Kotlin + SQLite reste dans l'historique Git (commits `c0932b4` et `31289bf`).
