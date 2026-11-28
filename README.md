# SafeWork – Projet Android (Kotlin + SQLite + API Gemini)

Application de signalement d'incidents de sécurité, 6 écrans identiques aux maquettes.
**100 % local** : SQLite pour les données, aucune Firebase/Supabase.
**IA** : API Gemini (Google AI Studio) pour analyser une photo et pré-remplir le signalement
(+ suggestion d'action corrective et résumé du dashboard, avec texte de secours si l'IA est indisponible).

## Installation (10 minutes)

1. Android Studio > **New Project > Empty Views Activity**
   Name `SafeWork`, **Package name `com.safework`**, Language Kotlin, **Minimum SDK API 26**.
2. Supprimez `MainActivity.kt` et `res/layout/activity_main.xml`.
   Supprimez aussi le dossier `res/values-night/` (thème sombre du modèle).
3. Copiez le contenu de `app/src/main/` de cette archive dans le vôtre (acceptez de remplacer
   `AndroidManifest.xml`, `colors.xml`, `themes.xml`).
4. Appliquez les 5 petites modifications de `app_build_gradle_ajouts.txt`, puis **Sync**.
5. Clé IA gratuite : https://aistudio.google.com/apikey -> « Create API key »,
   à coller dans `local.properties` : `GEMINI_API_KEY=...`
6. Lancez sur un émulateur (Pixel, API 34+) ou un téléphone.

## Comptes de démonstration (16 incidents d'exemple déjà en base)

| Rôle | Email | Mot de passe |
|---|---|---|
| Ouvrier | marc@safework.com | 1234 |
| Responsable | chef@safework.com | 1234 |

## Scénario de démo

1. Connexion **ouvrier** > « Signaler un danger » > Prendre une photo > **Analyser avec l'IA** > Envoyer.
2. Déconnexion (Profil) > connexion **responsable** > liste, filtres > ouvrir l'incident.
3. Suggestion IA > choisir l'assigné + échéance > « Enregistrer l'action » (statut « En cours »).
4. Charger la photo de preuve > « Clôturer l'incident » (statut « Clos »).
5. Dashboard : statistiques et résumé IA.

## Structure

| Fichier | Rôle |
|---|---|
| `SafeWorkDb.kt` | Toute la base SQLite (utilisateurs, incidents, stats) + données de démo |
| `AiService.kt` | Appels HTTP à Gemini (photo -> JSON, texte libre) |
| `LoginActivity` ... `DashboardActivity` | Un écran = une Activity |
| `Ui.kt` | Barre de navigation, frise des statuts, graphiques dessinés à la main (sans librairie) |
| `Models.kt` | Enums (types, gravités, statuts) et classes de données |

## Notes

- Si l'IA répond 404, le nom du modèle a changé : modifiez `MODEL` dans `AiService.kt`.
- La clé API est dans l'APK (acceptable pour un mini-projet, pas en production).
- Pas de permission caméra à demander : la photo passe par l'appli Appareil photo du téléphone.
- Dans l'émulateur : Extended controls > Location pour simuler le GPS.

## Tests

- Tests unitaires (sans téléphone) : `.\gradlew testDebugUnitTest`
- Tests sur émulateur/téléphone branché (base de données + parcours des écrans) : `.\gradlew connectedDebugAndroidTest`
