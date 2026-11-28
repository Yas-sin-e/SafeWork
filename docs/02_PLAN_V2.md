# 02 — Plan de la version 2

## 1. Les 10 Activities

| # | Activity | Rôle | Qui |
|---|---|---|---|
| 1 | `ConnexionActivity` | Écran de démarrage (SplashScreen via le thème), présentation au 1er lancement (3 courts messages), connexion, mot de passe oublié, connexion automatique | Tous |
| 2 | `InscriptionActivity` | Section 1 : créer le compte (nom, e-mail, mot de passe, confirmation). Section 2 : rejoindre une entreprise avec un code d'invitation **ou** créer son entreprise | Nouvel inscrit |
| 3 | `AccueilActivity` | « Bonjour, prénom » + rôle + entreprise, gros bouton « SIGNALER UN DANGER », raccourcis (`GridView`), carte « Vue Responsable » temps réel, cloche + badge, barre du bas | Tous |
| 4 | `NouveauSignalementActivity` | Photo (caméra ou galerie), analyse ML Kit puis Gemini, `Spinner` type / gravité / zone, description + dictée vocale, GPS + adresse + carte, envoi (hors-ligne possible) | Tous |
| 5 | `ListeIncidentsActivity` | `RecyclerView` temps réel, recherche, filtres `Spinner` (statut, gravité, zone, type, période), tri, « Mes signalements », pagination par 20 | Tous |
| 6 | `DetailIncidentActivity` | Photo (agrandie au tap), stepper, infos, suggestion IA, historique, action corrective (assigné `Spinner`, échéance, preuve), changement de statut, clôture avec confirmation | Tous (actions : Responsable / Admin) |
| 7 | `TableauBordActivity` | KPI, barres « par zone », donut « par gravité », évolution, filtre de période, résumé IA, accès à la liste filtrée par zone | Responsable / Admin |
| 8 | `NotificationsActivity` | `RecyclerView` temps réel, non lues en gras, tap → détail, « Tout marquer comme lu » | Tous |
| 9 | `ProfilActivity` | Infos, entreprise, thème clair/sombre, notifications on/off, confidentialité, CGU, version, suppression du compte, déconnexion | Tous |
| 10 | `AdminActivity` | Membres (`RecyclerView` : rôle, actif), génération et partage d'un code d'invitation, zones | Admin |

Pas de Fragment, pas de Navigation Component. Le service `NotificationService` (réception FCM) et le `RappelWorker` (rappels d'échéance) ne sont **pas** des Activities.

## 2. Organisation des fichiers

```
app/src/main/java/com/safework/app/
    SafeWorkApp.java              initialisation (thème, Firebase, canaux de notification, rappel quotidien)
    activities/                   les 10 Activities
    adapters/                     IncidentAdapter, NotificationAdapter, MembreAdapter, RaccourciAdapter (GridView)
    models/                       Entreprise, Zone, Invitation, Utilisateur, Incident,
                                  HistoriqueStatut, ActionCorrective, Notification
    config/                       FirebaseConfig      (Auth + toutes les lectures/écritures Firestore)
                                  WorkerConfig        (appel du Cloudflare Worker → push FCM)
                                  NotificationService (réception des push + jeton FCM)
    ia/                           AIService (ML Kit Image Labeling + Gemini via Firebase AI Logic)
    utils/                        Constantes, ImageUtils, DateUtils, UiUtils, RappelWorker
app/src/main/res/
    layout/                       activity_*.xml, item_*.xml, view_*.xml
    menu/                         barre du bas (ouvrier / responsable)
    values/                       strings.xml, arrays.xml, colors.xml, themes.xml, styles.xml, dimens.xml, type.xml
worker/                           Cloudflare Worker TypeScript (POST /notifier)
firestore.rules, firestore.indexes.json, firebase.json
tests-regles/                     tests des règles Firestore (émulateur local)
docs/                             analyse, plan, tests, soutenance
```

## 3. Navigation (Intent)

| Départ | Arrivée | Données (`putExtra`) |
|---|---|---|
| `ConnexionActivity` | `AccueilActivity` | — (utilisateur relu dans Firestore) |
| `ConnexionActivity` | `InscriptionActivity` | `etape` = `"entreprise"` si le compte existe sans entreprise |
| `InscriptionActivity` | `AccueilActivity` | — |
| `AccueilActivity` | `NouveauSignalementActivity` | — |
| `AccueilActivity` | `ListeIncidentsActivity` | `mesSignalements` (boolean) |
| `AccueilActivity` | `NotificationsActivity` | — (cloche) |
| `AccueilActivity` | `TableauBordActivity` | — (carte « Vue Responsable ») |
| `AccueilActivity` / barre du bas | `ListeIncidentsActivity`, `TableauBordActivity`, `NotificationsActivity`, `ProfilActivity` | `mesSignalements` pour l'ouvrier |
| `NouveauSignalementActivity` | `ListeIncidentsActivity` | `mesSignalements = true` (après l'envoi) |
| `ListeIncidentsActivity` | `DetailIncidentActivity` | `incidentId` |
| `NotificationsActivity` | `DetailIncidentActivity` | `incidentId` |
| Notification push (système) | `DetailIncidentActivity` | `incidentId` |
| `TableauBordActivity` | `ListeIncidentsActivity` | `zoneId` (liste filtrée) |
| `ProfilActivity` | `AdminActivity` | — (Admin seulement) |
| `ProfilActivity` | `ConnexionActivity` | — (déconnexion / suppression, pile vidée) |

Le bouton retour système revient à l'écran précédent ; depuis l'accueil il quitte l'application.

## 4. Choix de simplification (sans retirer de fonctionnalité)

| Avant (v1 / prompt 1) | Après (v2) | Pourquoi |
|---|---|---|
| ViewModel → Repository → LiveData → `Resource<T>` | Activity → `FirebaseConfig` avec un callback `Resultat<T>` (`succes` / `echec`) | 1 classe à expliquer au lieu de 5 |
| 6 énumérations | `Constantes` + `string-array` | les `Spinner` utilisent directement les tableaux français |
| `entreprises/{eid}/invitations/{code}` | `invitations/{code}` (champ `entrepriseId`) | le nouvel inscrit ne connaît que le code : lecture directe par identifiant, sans recherche |
| Plusieurs actions correctives par incident | une action corrective par incident (`actions/principale`) | correspond aux maquettes (un seul bloc « Action corrective ») |
| Statistiques par requêtes d'agrégation | une lecture des incidents de la période (cache 5 min), calculs en Java | code simple, filtre de période sans index composites |
| Vue `Canvas` pour le stepper | layout XML + `UiUtils.afficherStepper()` | notions du cours |
| Glide | `BitmapFactory` + `Base64` | une dépendance de moins (photos déjà en Base64) |

## 5. Tests prévus

- Tests unitaires JVM (`Constantes`, `DateUtils`, modèles, analyse du JSON Gemini, correspondance ML Kit → type).
- Tests des règles Firestore sur l'émulateur local (`tests-regles/`).
- Parcours A à E joués sur l'émulateur Android relié à la Firebase Local Emulator Suite (projet de démonstration `demo-safework`, gratuit et sans compte).
