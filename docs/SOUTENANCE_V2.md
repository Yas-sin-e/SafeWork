# SafeWork — Dossier de soutenance (version 2)

*Binôme : Yassine Aounallah et Yassine Laribi — Mini-projet Développement mobile Android*

---

## 1. Présentation rapide

### SafeWork en 5 lignes
1. **Problème** : sur les chantiers et dans les usines, les dangers sont signalés à l'oral ou sur papier ; le responsable l'apprend trop tard et rien n'est tracé.
2. **Solution** : l'ouvrier signale un danger **en moins de 30 secondes** (photo, GPS, type, gravité, description) ; le responsable est **prévenu tout de suite**, assigne une **action corrective** et **clôture avec une photo de preuve**.
3. **Rôles** : **Ouvrier** (signale et suit), **Responsable sécurité** (traite les incidents), **Admin** (gère l'équipe, les zones et les codes d'invitation).
4. **IA** : ML Kit (sur le téléphone) propose un type de danger, Gemini (Firebase AI Logic) propose type, gravité, description et actions correctives — **l'humain valide toujours**.
5. **Technologies** : Java 17, vues XML Material 3, Firebase (Authentication + Firestore, plan **Spark gratuit**), Cloudflare Worker gratuit pour les notifications push, MPAndroidChart.

### Ce qui a changé entre la version 1 et la version 2

| | Version 1 (tag `v1.0`) | Version 2 (branche `version-2`) |
|---|---|---|
| Écrans | 1 écran de démonstration | **10 Activities** (une par écran) |
| Navigation | aucune | `Intent` + `putExtra` (ex. `incidentId`) |
| Architecture | Activity → ViewModel → Repository → LiveData → `Resource<T>` | Activity → `FirebaseConfig` (une seule classe) |
| Accès Firebase | 4 classes (`FirebaseProvider`, `FirestoreChemins`, 2 repositories) | 1 classe `config/FirebaseConfig` |
| Codes métier | 6 fichiers d'énumérations | 1 classe `utils/Constantes` + `res/values/arrays.xml` |
| Listes | aucune | `RecyclerView` (3 adapters), `GridView` (raccourcis), `Spinner` (11 listes) |
| Layouts | 2 | 21 (`LinearLayout`, `RelativeLayout`, `ConstraintLayout`) |
| Classes Java (hors tests) | 29 classes / ≈ 1 190 lignes, presque sans fonctionnalité | 32 classes / ≈ 4 040 lignes, **toutes les fonctionnalités** |
| Couches supprimées | — | ViewModel, Repository, LiveData, `Resource<T>`, vue `Canvas` du stepper |
| Supabase | aucune trace | aucune trace (Firebase uniquement) |
| Sécurité | aucune règle | `firestore.rules` + **37 tests** |
| Notifications push | — | Cloudflare Worker gratuit (`worker/`) |
| Tests | 16 tests unitaires | 16 tests unitaires + 37 tests de règles + parcours A à E sur émulateur |

---

## 2. Contenu de chaque dossier

Code Java : `app/src/main/java/com/safework/app/`.

### 2.1 Racine du code

| Fichier | Rôle | Relations |
|---|---|---|
| `SafeWorkApp.java` | Classe `Application` lancée avant tout écran : applique le thème, initialise Firebase, crée les canaux de notification et programme le rappel quotidien. | Utilise `UiUtils`, `FirebaseConfig`, `NotificationService`, `RappelWorker`. Déclarée dans `AndroidManifest.xml`. |

### 2.2 `activities/` — les 10 écrans

| Fichier | Rôle | Relations |
|---|---|---|
| `ConnexionActivity` | Écran de démarrage (splash du thème), présentation en 3 messages au 1er lancement, connexion, mot de passe oublié, connexion automatique. | Layout `activity_connexion.xml`. Appelle `FirebaseConfig.connexion()`, `chargerProfil()`, `motDePasseOublie()`. Ouvre `AccueilActivity`, `InscriptionActivity` (extra `etape`) ou `DetailIncidentActivity` (extra `incidentId` venant d'une notification). |
| `InscriptionActivity` | Deux sections dans le même écran : créer le compte, puis rejoindre une entreprise avec un code **ou** créer son entreprise. | Layout `activity_inscription.xml`. Appelle `FirebaseConfig.inscription()`, `rejoindreEntreprise()`, `creerEntreprise()`. Ouvre `AccueilActivity`. |
| `AccueilActivity` | « Bonjour, prénom », gros bouton « SIGNALER UN DANGER », raccourcis en `GridView`, carte « Vue Responsable » en temps réel, cloche avec badge. | Layout `activity_accueil.xml` (+ `view_entete`, `view_kpi_mini`). Utilise `RaccourciAdapter`, `FirebaseConfig.ecouterNonLues()`, `ecouterIncidentsNonClos()`, `NotificationService`. Ouvre `NouveauSignalementActivity`, `ListeIncidentsActivity`, `NotificationsActivity`, `TableauBordActivity`, `ProfilActivity`. |
| `NouveauSignalementActivity` | Photo (caméra ou galerie), analyse IA, `Spinner` type / gravité / zone, dictée vocale, GPS + adresse, envoi (même hors-ligne). | Layout `activity_nouveau_signalement.xml`. Utilise `ImageUtils`, `AIService`, `Incident`, `Zone`, `FirebaseConfig.ajouterIncident()`. Ouvre `ListeIncidentsActivity` (extras `mesSignalements`, `message`). |
| `ListeIncidentsActivity` | Liste temps réel avec recherche, 6 `Spinner` de filtres et tri, « mes signalements », pagination par 20. | Layout `activity_liste_incidents.xml`. Utilise `IncidentAdapter` + `LinearLayoutManager`, `FirebaseConfig.ecouterIncidents()`, `ecouterZones()`. Reçoit `mesSignalements` / `zoneId`. Ouvre `DetailIncidentActivity` avec `incidentId`. |
| `DetailIncidentActivity` | Photo (agrandie au tap), stepper, informations, suggestion IA, historique, action corrective (assigné, échéance, preuve), clôture avec confirmation. | Layout `activity_detail_incident.xml` (+ `view_stepper`, `view_info`). Reçoit `incidentId`. Utilise `FirebaseConfig` (écoutes, `enregistrerAction`, `ajouterPreuve`, `cloturer`), `AIService.suggererAction()`, `ImageUtils`, `UiUtils`. |
| `TableauBordActivity` | KPI, barres par zone, donut par gravité, évolution, filtre de période, résumé IA, lien vers la liste filtrée par zone. | Layout `activity_tableau_bord.xml` (+ `view_kpi`). Utilise `FirebaseConfig.chargerIncidentsDepuis()`, MPAndroidChart, `AIService.resumerStatistiques()`. Ouvre `ListeIncidentsActivity` avec `zoneId`. |
| `NotificationsActivity` | Notifications en temps réel, non lues en gras, « Tout marquer comme lu ». | Layout `activity_notifications.xml`. Utilise `NotificationAdapter`, `FirebaseConfig.ecouterNotifications()`, `marquerLue()`. Ouvre `DetailIncidentActivity` avec `incidentId`. |
| `ProfilActivity` | Infos, thème clair/sombre, notifications on/off, confidentialité, CGU, version, déconnexion, suppression du compte. | Layout `activity_profil.xml`. Utilise `UiUtils` (préférences), `FirebaseConfig.deconnexion()`, `supprimerCompte()`. Ouvre `AdminActivity` (admin) ou `ConnexionActivity`. |
| `AdminActivity` | Génère et partage un code d'invitation, gère les membres (rôle, actif) et les zones. | Layout `activity_admin.xml`. Utilise `MembreAdapter`, `FirebaseConfig.creerInvitation()`, `ecouterMembres()`, `modifierMembre()`, `ajouterZone()`, `desactiverZone()`. |

### 2.3 `adapters/` — remplir les listes

| Fichier | Rôle | Relations |
|---|---|---|
| `IncidentAdapter` | `RecyclerView.Adapter` des incidents ; son `ViewHolder` garde les vues d'une carte (miniature, type, badges, zone, date). | Utilise `item_incident.xml`, `Incident`, `UiUtils`, `ImageUtils`, `DateUtils`. Utilisé par `ListeIncidentsActivity`. |
| `NotificationAdapter` | Adapter des notifications ; texte en gras et point orange si non lue. | Utilise `item_notification.xml`, `Notification`, `DateUtils`. Utilisé par `NotificationsActivity`. |
| `MembreAdapter` | Adapter des membres avec un `Spinner` de rôle et un interrupteur « Actif » par ligne. | Utilise `item_membre.xml`, `item_spinner.xml`, `Utilisateur`, `Constantes`. Utilisé par `AdminActivity`. |
| `RaccourciAdapter` | `BaseAdapter` du `GridView` de l'accueil (icône + titre). | Utilise `item_raccourci.xml`. Utilisé par `AccueilActivity`. |

### 2.4 `models/` — les données (alignées sur le diagramme de classes)

| Fichier | Rôle | Relations |
|---|---|---|
| `Entreprise` | Entreprise cliente (nom, secteur, plan GRATUIT, admin, résumé IA en cache). | Lue par `FirebaseConfig.chargerProfil()`, affichée par Accueil / Profil / Tableau de bord. |
| `Zone` | Zone d'une entreprise ; `toString()` donne le texte des `Spinner`. | Signalement, Liste, Tableau de bord, Admin. |
| `Invitation` | Code d'invitation (entreprise, rôle, expiration, utilisations) ; `estUtilisable()` = même règle que Firestore. | `FirebaseConfig.rejoindreEntreprise()` ; testée dans `ConstantesEtModelesTest`. |
| `Utilisateur` | Profil (nom, e-mail, rôle, entreprise, actif) ; `prenom()`, `initiale()`, `estGestionnaire()`, `estAdmin()`. | Gardé en mémoire dans `FirebaseConfig.utilisateur` ; utilisé par presque tous les écrans. |
| `Incident` | Signalement complet (type, gravité, photo, GPS, zone, statut, dates, durée, IA). | Créé par `NouveauSignalementActivity`, affiché par `IncidentAdapter` et `DetailIncidentActivity`, calculs du Tableau de bord. |
| `HistoriqueStatut` | Une ligne de la timeline ; l'identifiant du document = le nouveau statut. | Écrit par `FirebaseConfig` dans le même batch que le changement de statut ; affiché par le Détail. |
| `ActionCorrective` | Action à réaliser (description, assigné, échéance, preuve, statut) ; `permetCloture()`. | Écrite / lue par `FirebaseConfig`, affichée et modifiée dans le Détail. |
| `Notification` | Notification in-app (titre, message, incident, lue). | Écrite par `FirebaseConfig`, affichée par `NotificationAdapter`. |

### 2.5 `config/` — Firebase et notifications

| Fichier | Rôle | Relations |
|---|---|---|
| `FirebaseConfig` | **Tout le code Firebase** : initialisation (émulateur en debug), authentification, entreprise, zones, invitations, membres, incidents, photos Base64, historique, actions, clôture, notifications, traduction des erreurs en français. Les résultats arrivent dans `Resultat<T>` (`succes` / `echec`). | Utilisée par les 10 Activities, `RappelWorker`, `NotificationService`. Appelle `WorkerConfig.notifier()`. Utilise tous les `models/`. |
| `WorkerConfig` | Appelle le Cloudflare Worker (`POST /notifier`) avec le jeton Firebase de l'utilisateur pour envoyer le push. | Appelée par `FirebaseConfig` ; adresse lue dans `gradle.properties` (`safework.workerUrl`). |
| `NotificationService` | Service FCM : enregistre le jeton de l'appareil, reçoit les push, crée les 3 canaux et affiche la notification (le tap ouvre le Détail). | Déclaré dans le manifeste ; appelé par `SafeWorkApp`, `AccueilActivity`, `FirebaseConfig`, `RappelWorker`. |

### 2.6 `ia/` — intelligence artificielle

| Fichier | Rôle | Relations |
|---|---|---|
| `AIService` | ML Kit (étiquettes → type de danger, hors-ligne) ; Gemini via Firebase AI Logic : analyse de photo en JSON, actions correctives, résumé des statistiques. Limite de 20 appels / jour, délai de 30 s, aucune clé API dans l'APK. | Utilisé par `NouveauSignalementActivity`, `DetailIncidentActivity`, `TableauBordActivity`. Testé par `AIServiceTest`. |

### 2.7 `utils/` — code partagé

| Fichier | Rôle | Relations |
|---|---|---|
| `Constantes` | Codes Firestore (rôles, types, gravités, statuts), clés des `Intent`, couleurs, statut suivant. | Utilisée partout ; même ordre que `arrays.xml`. |
| `DateUtils` | Dates en français (« il y a 2 h », « 13,5 h »). | Adapters, Détail, Tableau de bord. |
| `ImageUtils` | Réduction, rotation, compression JPEG ≤ 200 Ko, miniature ≤ 20 Ko, Base64 ↔ image (supprime l'EXIF). | Signalement, Détail, `IncidentAdapter`, `AIService`. |
| `UiUtils` | Badges colorés, stepper, barre du bas selon le rôle, marges edge-to-edge, `Spinner`, messages, thème et préférences, vérification de session. | Toutes les Activities et `IncidentAdapter`. |
| `RappelWorker` | Tâche WorkManager quotidienne : notifie le responsable des actions en retard. | Programmée par `SafeWorkApp`, utilise `FirebaseConfig` et `NotificationService`. |

### 2.8 `res/layout/` — 21 layouts

| Fichiers | Rôle |
|---|---|
| `activity_connexion.xml` (ConstraintLayout), `activity_inscription.xml` (LinearLayout), `activity_accueil.xml` (LinearLayout + RelativeLayout + GridView), `activity_nouveau_signalement.xml` (LinearLayout + RelativeLayout), `activity_liste_incidents.xml` (ConstraintLayout + RecyclerView), `activity_detail_incident.xml` (LinearLayout), `activity_tableau_bord.xml` (LinearLayout + graphiques), `activity_notifications.xml` (RelativeLayout + RecyclerView), `activity_profil.xml` (LinearLayout), `activity_admin.xml` (LinearLayout + RecyclerView) | Un layout par Activity, même nom. |
| `item_incident.xml` (ConstraintLayout), `item_notification.xml`, `item_membre.xml` (RelativeLayout), `item_raccourci.xml`, `item_spinner.xml` | Une ligne de liste (utilisée par un Adapter ou un `Spinner`). |
| `view_entete.xml` (RelativeLayout : retour, logo, cloche), `view_stepper.xml` (ConstraintLayout), `view_info.xml`, `view_kpi.xml`, `view_kpi_mini.xml`, `view_etat_vide.xml` | Morceaux réutilisés avec `<include>`. |

### 2.9 `res/values/` et autres ressources

| Fichier | Rôle |
|---|---|
| `strings.xml` | **Tous les textes en français** (aucun texte en dur), dont les consignes envoyées à Gemini. |
| `arrays.xml` | Libellés des `Spinner` (types, gravités, statuts, rôles, filtres) dans le même ordre que `Constantes`. |
| `colors.xml` (+ `values-night/colors.xml`) | Palette (navy `#0F2340`, orange `#FF7A00`, gravités, statuts) et couleurs claires / sombres. |
| `themes.xml`, `styles.xml`, `type.xml`, `dimens.xml` | Thème Material 3, styles des boutons / cartes / champs / Spinner / badges, typographie, espacements. |
| `menu/barre_ouvrier.xml`, `menu/barre_responsable.xml` | Les 2 barres du bas (différentes selon le rôle). |
| `drawable/` | Logo bouclier, icône adaptative + monochrome, icônes Material, formes (badges, champs). |
| `xml/file_paths.xml`, `xml/network_security_config.xml` (+ version debug), `xml/data_extraction_rules.xml` | Partage du fichier photo, HTTP autorisé uniquement vers l'émulateur local en debug, pas de sauvegarde cloud. |

### 2.10 Fichiers à la racine

| Fichier | Rôle |
|---|---|
| `AndroidManifest.xml` | Les 10 Activities, le service FCM, le FileProvider, les permissions minimales (réseau, position pendant l'utilisation, notifications ; pas de permission caméra). |
| `app/build.gradle.kts` | Configuration Android (minSdk 26, targetSdk 36, Java 17) et dépendances ; applique Google Services seulement si `google-services.json` existe. |
| `gradle/libs.versions.toml` | Catalogue des versions de toutes les bibliothèques (gratuites). |
| `firestore.rules` | Règles de sécurité : notre « serveur » (isolation des entreprises, droits par rôle, cycle des statuts, preuve obligatoire). |
| `firebase.json`, `.firebaserc`, `firestore.indexes.json` | Configuration de la Firebase Local Emulator Suite et du projet. |
| `tests-regles/regles.test.js` | 37 tests des règles sur l'émulateur. |
| `worker/src/index.ts`, `worker/wrangler.toml` | Cloudflare Worker : vérifie le jeton Firebase, trouve les destinataires, envoie le push FCM. |
| `app/src/test/…` | `ConstantesEtModelesTest` (10 tests) et `AIServiceTest` (6 tests). |

---

## 3. Schémas des relations

### 3.1 Navigation entre les 10 Activities

```mermaid
flowchart TD
    C[1. ConnexionActivity] -->|compte sans entreprise<br/>etape=entreprise| I[2. InscriptionActivity]
    C -->|Créer un compte| I
    C -->|connecté| A[3. AccueilActivity]
    C -->|notification push<br/>incidentId| D
    I -->|entreprise créée / rejointe| A
    A -->|Signaler un danger| N[4. NouveauSignalementActivity]
    A -->|mesSignalements| L[5. ListeIncidentsActivity]
    A -->|cloche| NO[8. NotificationsActivity]
    A -->|Vue Responsable| T[7. TableauBordActivity]
    A -->|barre du bas| P[9. ProfilActivity]
    N -->|mesSignalements=true, message| L
    L -->|incidentId| D[6. DetailIncidentActivity]
    NO -->|incidentId| D
    T -->|zoneId| L
    P -->|Admin| AD[10. AdminActivity]
    P -->|déconnexion / suppression| C
```

### 3.2 Dépendances entre les couches

```mermaid
flowchart LR
    subgraph Ecrans["activities/ (10 écrans)"]
        ACT[Activities]
    end
    subgraph Listes["adapters/"]
        AD[IncidentAdapter<br/>NotificationAdapter<br/>MembreAdapter<br/>RaccourciAdapter]
    end
    MOD[models/<br/>Incident, Utilisateur,<br/>ActionCorrective…]
    FC[config/FirebaseConfig]
    WC[config/WorkerConfig]
    NS[config/NotificationService]
    IA[ia/AIService]
    UT[utils/<br/>ImageUtils, DateUtils,<br/>UiUtils, Constantes]

    ACT --> AD --> MOD
    ACT --> FC
    ACT --> IA
    ACT --> UT
    FC --> MOD
    FC --> WC
    FC --> FB[(Firebase<br/>Auth + Firestore)]
    IA --> MLK[ML Kit<br/>sur le téléphone]
    IA --> GEM[Gemini<br/>Firebase AI Logic]
    WC --> CW[Cloudflare Worker]
    CW --> FB
    CW --> FCM[FCM]
    FCM --> NS
```

---

## 4. Scénario de démonstration (≈ 6 minutes)

> Préparation : 2 téléphones (ou 1 téléphone + 1 émulateur) — l'un connecté en **ouvrier** (`marc@…`), l'autre en **responsable** (`chef@…`).

**Étape 1 — Connexion (30 s)**
- Action : ouvrir SafeWork, saisir e-mail et mot de passe, « Se connecter ».
- Ce qui se passe : l'écran de démarrage affiche le bouclier, Firebase vérifie le compte, puis le profil (rôle, entreprise) est lu dans Firestore.
- Fichiers appelés : `SafeWorkApp` → `ConnexionActivity` + `activity_connexion.xml` → `FirebaseConfig.connexion()` → Firebase Authentication → `FirebaseConfig.chargerProfil()` → `Utilisateur`, `Entreprise` (models) → Firestore → (Intent) → `AccueilActivity`.

**Étape 2 — Accueil selon le rôle (30 s)**
- Action : montrer l'accueil de l'ouvrier puis celui du responsable.
- Ce qui se passe : l'ouvrier voit ses raccourcis et l'onglet Notifications ; le responsable voit en plus la « Vue Responsable » (chiffres en temps réel) et le Tableau de bord.
- Fichiers appelés : `AccueilActivity` + `activity_accueil.xml` → `RaccourciAdapter` (GridView) → `UiUtils.configurerBarreDuBas()` (menu `barre_ouvrier` ou `barre_responsable`) → `FirebaseConfig.ecouterIncidentsNonClos()` / `ecouterNonLues()` → Firestore (temps réel).

**Étape 3 — L'ouvrier signale un danger avec l'IA (1 min 30)**
- Action : « SIGNALER UN DANGER » → photo → l'IA pré-remplit → vérifier → « Envoyer le signalement ».
- Ce qui se passe : ML Kit reconnaît des objets sur le téléphone, Gemini propose type, gravité et description (modifiables), le GPS donne l'adresse ; l'incident, sa photo (Base64) et l'historique sont enregistrés en un seul batch ; les responsables reçoivent une notification.
- Fichiers appelés : `AccueilActivity` → (Intent) → `NouveauSignalementActivity` + `activity_nouveau_signalement.xml` → `ImageUtils.charger()` → `AIService.analyserPhotoLocale()` (ML Kit) → `AIService.analyserPhoto()` (Gemini) → `Incident` (model) → `ImageUtils.versBase64()` / `miniatureBase64()` → `FirebaseConfig.ajouterIncident()` → Firestore → `WorkerConfig.notifier()` → Cloudflare Worker → FCM → (Intent) → `ListeIncidentsActivity`.

**Étape 4 — Liste et filtres (45 s)**
- Action : le responsable ouvre « Incidents », tape une recherche, change le filtre de gravité.
- Ce qui se passe : la liste se met à jour toute seule ; les filtres sont appliqués sur les incidents reçus.
- Fichiers appelés : `ListeIncidentsActivity` + `activity_liste_incidents.xml` → `UiUtils.remplirSpinner()` (`arrays.xml`) → `FirebaseConfig.ecouterIncidents()` → Firestore → `IncidentAdapter` + `item_incident.xml` → `UiUtils.badgeGravite()`.

**Étape 5 — Notification, détail et action corrective (1 min)**
- Action : le responsable touche la notification, ouvre le détail, lit la suggestion IA, assigne l'action à Marc avec une échéance, « Enregistrer l'action ».
- Ce qui se passe : l'incident passe « En traitement » avec sa ligne d'historique (les règles Firestore l'exigent) ; l'ouvrier et la personne assignée sont prévenus.
- Fichiers appelés : `NotificationsActivity` + `NotificationAdapter` → (Intent `incidentId`) → `DetailIncidentActivity` + `activity_detail_incident.xml` → `FirebaseConfig.ecouterIncident()` / `ecouterHistorique()` / `ecouterAction()` → `AIService.suggererAction()` → `ActionCorrective` (model) → `FirebaseConfig.enregistrerAction()` → Firestore (+ `firestore.rules`) → `WorkerConfig.notifier()`.

**Étape 6 — Clôture avec preuve (45 s)**
- Action : « Ajouter la photo de preuve » → « Clôturer l'incident » → confirmer.
- Ce qui se passe : sans preuve, la résolution est refusée ; avec la preuve, l'incident passe « Résolu » avec la durée de résolution ; l'ouvrier est notifié.
- Fichiers appelés : `DetailIncidentActivity` → `ImageUtils` → `FirebaseConfig.ajouterPreuve()` → `FirebaseConfig.cloturer()` → `HistoriqueStatut` (model) → Firestore → `UiUtils.afficherStepper()`.

**Étape 7 — Notification de l'ouvrier (20 s)**
- Action : sur le téléphone de l'ouvrier, ouvrir Notifications.
- Ce qui se passe : 3 notifications (En traitement, Action assignée, Résolu) en temps réel, la non lue est en gras.
- Fichiers appelés : `NotificationsActivity` + `activity_notifications.xml` → `FirebaseConfig.ecouterNotifications()` → `NotificationAdapter` + `item_notification.xml` → `Notification` (model). En push : `NotificationService.onMessageReceived()`.

**Étape 8 — Tableau de bord et résumé IA (45 s)**
- Action : le responsable ouvre le Tableau de bord, change la période, choisit une zone → « Voir les incidents de la zone », puis « Générer le résumé ».
- Ce qui se passe : les indicateurs sont calculés à partir des incidents de la période (mis en cache 5 min) ; Gemini reçoit **uniquement des chiffres** et écrit 2 phrases.
- Fichiers appelés : `TableauBordActivity` + `activity_tableau_bord.xml` → `FirebaseConfig.chargerIncidentsDepuis()` → `Incident` → MPAndroidChart (`BarChart`, `PieChart`) → `AIService.resumerStatistiques()` → `FirebaseConfig.enregistrerResumeIA()` → (Intent `zoneId`) → `ListeIncidentsActivity`.

**Étape 9 — Profil et déconnexion (20 s)**
- Action : Profil → thème clair / sombre → « Se déconnecter ».
- Ce qui se passe : le thème change tout de suite ; à la déconnexion, le jeton de notification de l'appareil est supprimé.
- Fichiers appelés : `ProfilActivity` + `activity_profil.xml` → `UiUtils.choisirThemeSombre()` → `FirebaseConfig.deconnexion()` → `NotificationService` → (Intent, pile vidée) → `ConnexionActivity`.

---

## 5. Questions probables du professeur

1. **Pourquoi 10 Activities ?**
   La consigne demande une Activity par écran et au maximum 10. Nous avons regroupé ce qui va ensemble (inscription + choix de l'entreprise dans le même écran, splash et présentation dans la connexion) pour couvrir toutes les fonctionnalités en 10 écrans.

2. **Comment les données passent-elles d'un écran à l'autre ?**
   Par l'`Intent` : `putExtra(Constantes.EXTRA_INCIDENT_ID, incident.id)` puis `getIntent().getStringExtra(...)` dans `DetailIncidentActivity`. On ne passe que des identifiants ; l'écran relit les données à jour dans Firestore.

3. **Comment fonctionne un RecyclerView ?**
   Le `LayoutManager` place les lignes (liste verticale), l'`Adapter` crée une vue par ligne (`onCreateViewHolder`) et la remplit (`onBindViewHolder`), le `ViewHolder` garde les vues pour les réutiliser pendant le défilement au lieu d'en créer de nouvelles.

4. **Où utilisez-vous GridView et Spinner ?**
   `GridView` pour les 4 raccourcis de l'accueil (`RaccourciAdapter`). `Spinner` pour le type, la gravité, la zone, l'assignation, le rôle et les filtres ; ils sont remplis depuis `arrays.xml` avec `ArrayAdapter`.

5. **Pourquoi Firebase ?**
   Il donne l'authentification, une base de données temps réel qui fonctionne hors-ligne et les notifications, sans écrire de serveur, et le plan Spark est gratuit (50 000 lectures et 20 000 écritures par jour).

6. **Comment la sécurité est-elle assurée sans serveur ?**
   Par les **règles Firestore** (`firestore.rules`), vérifiées par Google à chaque lecture / écriture : chaque utilisateur ne voit que son entreprise, le rôle vient du code d'invitation et ne peut pas être modifié par l'utilisateur, le statut ne peut avancer que d'une étape avec son historique, et la clôture exige une preuve. 37 tests automatiques le prouvent.

7. **Comment l'IA est-elle utilisée et contrôlée ?**
   ML Kit propose un type sur le téléphone, Gemini propose type, gravité, description et actions correctives. Ce sont des **suggestions modifiables**, marquées « Suggestion de l'IA — à vérifier » ; l'utilisateur valide (`valideParUtilisateur`). Si l'IA échoue, le formulaire reste utilisable. Les appels sont limités (20 / jour) et aucune clé API n'est dans l'APK.

8. **Pourquoi le projet est-il gratuit ?**
   Firebase plan Spark (sans carte bancaire), photos stockées en Base64 dans Firestore au lieu de Cloud Storage (payant), notifications push via un Cloudflare Worker gratuit au lieu de Cloud Functions (payantes), ML Kit gratuit, niveau gratuit de Gemini, distribution en APK sans Google Play.

9. **Que se passe-t-il sans réseau ?**
   Firestore garde un cache sur le téléphone : la liste reste lisible et un signalement envoyé hors-ligne est mis en attente (« en attente d'envoi ») puis envoyé automatiquement au retour du réseau. Nous l'avons testé en mode avion.

10. **Qu'avez-vous simplifié entre la version 1 et la version 2 ?**
    Nous avons supprimé les couches ViewModel / Repository / LiveData / `Resource<T>` et regroupé tout Firebase dans `FirebaseConfig`. Une Activity appelle directement une méthode comme `FirebaseConfig.ajouterIncident()` et reçoit le résultat dans `succes` ou `echec`. Le code est plus court à lire et à expliquer, sans retirer de fonctionnalité.

11. **Le sujet dit « Clos ». Pourquoi l'application affiche-t-elle « Résolu » ?**
    C'est le même statut : le danger est corrigé, la preuve est ajoutée et le dossier est fermé, on ne peut plus le modifier. « Résolu » est plus clair pour un ouvrier que « Clos ». Seul le texte affiché change (`strings.xml`, `arrays.xml`) ; le code enregistré dans Firestore et vérifié par les règles de sécurité reste `CLOS`. Le cycle exigé, Ouvert → En traitement → Clos, est donc bien respecté.
