# PROMPT 2 — SAFEWORK VERSION 2 : REFACTORISATION, SIMPLIFICATION ET DOSSIER DE SOUTENANCE

> Consignes reçues le 28/11/2026. Elles **priment sur `CLAUDE.md`** (prompt 1) pour l'architecture et l'organisation du code.
> Les fonctionnalités, le design, l'IA et la contrainte « 100 % gratuit » du prompt 1 restent valables.

- **Dossier de travail** : `C:\Users\yassi\OneDrive\Bureau\SafeWork\SafeWork`
- **Dépôt GitHub** : `https://github.com/Yas-sin-e/SafeWork` (privé)

## Résumé des consignes

1. **Garder** : objectif, rôles (Ouvrier, Responsable, Admin), enchaînement des écrans, fonctionnalités, design (navy `#0F2340`, orange `#FF7A00`, couleurs de gravité), IA (ML Kit + Gemini via Firebase AI Logic, suggestions modifiables), interface 100 % en français, projet 100 % gratuit (Firebase Spark, Cloudflare Worker gratuit, pas de Google Play).
2. **Interdit** : supprimer une fonctionnalité pour réduire le code, ajouter une fonctionnalité non demandée, écraser la version 1.
3. **Firebase uniquement** (Auth + Firestore). Pas de Supabase. Tout le code Firebase dans `config/FirebaseConfig`.
4. **Consignes du professeur** :
   - chaque interface = une Activity, **pas de Fragments**, pas de Navigation Component, **10 Activities maximum** ;
   - navigation par **Intent** (`putExtra` / `getStringExtra`) ;
   - layouts `LinearLayout`, `RelativeLayout`, `ConstraintLayout` ;
   - listes : `RecyclerView` + `Adapter` + `ViewHolder` + `LayoutManager`, `GridView`, `Spinner`.
5. **Simplification** : code minimal, pas de ViewModel / Repository / LiveData / `Resource<T>` / injection ; une Activity appelle directement `FirebaseConfig` et l'Adapter ; code partagé dans `utils/` ; noms français alignés sur l'UML ; commentaires en français ; aucun code mort.
6. **Organisation** : `activities/`, `adapters/`, `models/`, `config/` (FirebaseConfig, WorkerConfig), `ia/` (AIService), `utils/`, `worker/`, `firestore.rules`, `docs/`.
7. **Git** : tag `v1.0`, branche `version-2`, petits commits en français, push régulier, Pull Request `version-2` → `main` **sans fusion sans accord**, aucun secret poussé.
8. **Méthode** : analyse (`docs/01_ANALYSE_V1.md`) → plan (`docs/02_PLAN_V2.md`) → implémentation → vérification (`docs/03_TESTS_V2.md`, parcours A à E, ≤ 10 Activities dans le manifeste).
9. **Dossier de soutenance** `docs/SOUTENANCE_V2.md` : présentation, avant/après, contenu de chaque dossier et de chaque fichier avec ses relations, schémas Mermaid (navigation + dépendances), scénario de démonstration de 5 à 7 minutes avec les fichiers appelés dans l'ordre, 10 questions probables du professeur avec réponses.

## Liste des 10 Activities proposée

| # | Activity | Rôle |
|---|---|---|
| 1 | `ConnexionActivity` | Connexion, mot de passe oublié (SplashScreen via le thème) |
| 2 | `InscriptionActivity` | Créer un compte + rejoindre ou créer une entreprise |
| 3 | `AccueilActivity` | Accueil, « Signaler un danger », raccourcis, vue Responsable, barre du bas |
| 4 | `NouveauSignalementActivity` | Photo, analyse IA, formulaire, GPS, envoi |
| 5 | `ListeIncidentsActivity` | Liste, recherche, filtres |
| 6 | `DetailIncidentActivity` | Détail, historique, suggestion IA, action corrective, clôture |
| 7 | `TableauBordActivity` | Statistiques et résumé IA |
| 8 | `NotificationsActivity` | Liste des notifications |
| 9 | `ProfilActivity` | Profil, thème, suppression du compte, déconnexion |
| 10 | `AdminActivity` | Membres, codes d'invitation, zones |
