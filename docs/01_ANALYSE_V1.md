# 01 — Analyse de la version 1

> Version analysée : tag **`v1.0`** (commit `13328de`), branche `main`.

## 1. Constat principal

La version 1 correspond aux **phases 0 à 2 du prompt 1** seulement :

| Élément | État en v1 |
|---|---|
| Projet Java 17, Gradle Kotlin DSL, Version Catalog | ✅ fait |
| Design system (couleurs, thèmes clair/sombre, typographie, styles, icône, splash) | ✅ fait |
| Modèles Firestore + énumérations | ✅ fait |
| Couches `Repository`, `Resource<T>`, `LiveData` | ✅ faites, mais utilisées par **aucun écran** |
| Écrans métier (connexion, accueil, signalement, liste, détail, tableau de bord…) | ❌ **aucun** |
| Règles Firestore, Cloudflare Worker, IA (ML Kit + Gemini) | ❌ non commencés |
| Écran présent | 1 seul : `DesignSystemActivity` (démonstration des composants) |

La version 2 doit donc **réaliser les fonctionnalités prévues par le prompt 1**, en respectant cette fois la structure simple demandée par le professeur (prompt 2).

## 2. Inventaire des fichiers v1

| Dossier | Fichiers | Lignes | Remarque |
|---|---|---|---|
| `data/enums` | 6 (Role, TypeDanger, Gravite, Statut, StatutAction, EnumUtils) | ≈ 200 | utiles, mais 6 fichiers pour des listes de codes |
| `data/model` | 9 (Entreprise, Zone, Invitation, Utilisateur, Incident, HistoriqueStatut, ActionCorrective, Notification, Photo) | ≈ 330 | à garder (alignés sur l'UML corrigé) |
| `data/repository` | 3 (AuthRepository, IncidentRepository, FirestoreChemins) | ≈ 230 | couche à fusionner dans `FirebaseConfig` |
| `data/remote` | 1 (FirebaseProvider) | ≈ 60 | à fusionner dans `FirebaseConfig` |
| `util` | 5 (Resource, FirebaseErreurs, FirestoreLiveData, TaskLiveData, ThemeManager) | ≈ 260 | `Resource`, `FirestoreLiveData`, `TaskLiveData` : **trop compliqués** pour la soutenance |
| `ui/common` | 3 (Badges, EdgeToEdgeUtils, StatutStepperView) | ≈ 140 | à regrouper dans `utils/` ; le stepper peut devenir un simple layout XML |
| `ui/demo` | 1 (DesignSystemActivity) | ≈ 100 | écran de démo, n'a pas sa place dans l'app finale |
| `SafeWorkApp` | 1 | ≈ 15 | à garder (initialisation) |
| Tests | 3 fichiers, 16 tests | ≈ 250 | à adapter aux nouvelles classes |
| Ressources | 34 fichiers (couleurs, thèmes, styles, icônes, 2 layouts) | | design à **conserver à l'identique** |

**Total v1 : 29 classes Java, 1 420 lignes Java (tests compris), 1 Activity.**

## 3. Écrans, navigation et fonctionnalités

- **Écrans** : uniquement `DesignSystemActivity` (lanceur provisoire).
- **Navigation** : aucune.
- **Fonctionnalités prévues par le prompt 1 et non réalisées** : authentification, inscription avec code d'invitation, création d'entreprise, mot de passe oublié, accueil selon le rôle, signalement (photo, GPS, IA, hors-ligne), liste temps réel avec filtres, détail avec historique, action corrective, preuve et clôture, notifications in-app et push, tableau de bord avec résumé IA, profil, suppression de compte, administration (membres, invitations, zones).

## 4. Firebase

- Collections prévues (dans `FirestoreChemins`) : `entreprises/{eid}` avec `zones`, `invitations`, `incidents` (+ `historique`, `actions`), `photos` ; `utilisateurs/{uid}` (+ `tokens`) ; `notifications/{uid}/items`.
- Aucun `google-services.json` : le projet Firebase n'est pas encore créé.
- Aucune règle `firestore.rules`.
- **Supabase** : aucune trace (ni code, ni dépendance, ni configuration). Rien à retirer.

## 5. IA et notifications

- IA : seule la mention « Suggestion de l'IA — à vérifier » existe (texte). ML Kit et Gemini ne sont pas intégrés.
- Notifications : rien (ni FCM, ni Worker).

## 6. Code inutile, répété ou trop compliqué

| Problème | Fichiers | Décision v2 |
|---|---|---|
| Couches MVVM sans écran qui les utilise | `AuthRepository`, `IncidentRepository`, `Resource`, `FirestoreLiveData`, `TaskLiveData` | supprimées ; tout passe par `config/FirebaseConfig` avec des callbacks simples |
| Accès Firebase réparti dans 4 classes | `FirebaseProvider`, `FirestoreChemins`, 2 repositories | une seule classe `FirebaseConfig` |
| 6 fichiers d'énumérations pour des listes de codes | `data/enums/*` | une classe `utils/Constantes` + des `string-array` français (directement utilisables par les `Spinner`) |
| Vue personnalisée dessinée au `Canvas` | `StatutStepperView` | remplacée par un layout XML `view_stepper.xml` (plus simple à expliquer) |
| Écran de démonstration | `DesignSystemActivity` | retiré de l'app (le design reste identique dans les vrais écrans) |
| Modèle `Photo` utilisé seulement pour écrire | `Photo` | remplacé par une `Map` dans `FirebaseConfig.ajouterPhoto()` |
| Dépendances non utilisées | `swiperefreshlayout`, `lifecycle-viewmodel`, `lifecycle-livedata`, `core-testing` | retirées |
