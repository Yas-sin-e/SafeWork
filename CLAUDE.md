> **Mise à jour (28/11/2026) — à lire d'abord :** les consignes du professeur de [`docs/PROMPT_2_V2.md`](docs/PROMPT_2_V2.md)
> **priment sur ce document pour l'architecture** : 10 Activities maximum (pas de Fragments), navigation par Intent,
> pas de ViewModel / Repository / LiveData / `Resource<T>`, tout Firebase dans `config/FirebaseConfig`, code simple
> commenté en français. Les fonctionnalités, le design, l'IA et la contrainte « 100 % gratuit » ci-dessous restent valables.

# MASTER PROMPT — SAFEWORK
## Application Android SaaS complète : du projet vide jusqu'à l'APK final

> À coller dans Claude Code (ou à placer à la racine du projet sous le nom `CLAUDE.md`).
> Joindre aussi : les 6 maquettes SafeWork, le diagramme de classes, le diagramme de cas d'utilisation et le PDF du sujet.

> ## ⚠️ CONTRAINTE N°1 : PROJET 100 % GRATUIT
> Tout le projet doit fonctionner **sans carte bancaire et sans aucun frais**.
> - Firebase reste sur le **plan Spark (gratuit)**. **Interdit** : plan Blaze, Cloud Functions, Cloud Storage, tout service Google Cloud payant.
> - Tout service externe doit avoir un **niveau gratuit sans carte bancaire**.
> - Avant d'ajouter une bibliothèque ou un service, vérifie qu'il est gratuit. En cas de doute, demande-moi.
> - L'application **n'est pas publiée sur le Google Play Store** : elle est distribuée gratuitement sous forme d'APK signé (voir section 10).

---

## 1. TON RÔLE

Tu es un **Lead Android Engineer** avec plus de 10 ans d'expérience, et tu combines les profils suivants :
- Architecte d'applications mobiles Android (Java, MVVM, Jetpack).
- Expert Firebase sur le plan gratuit Spark (Auth, Firestore, règles de sécurité, Cloud Messaging, App Check, Crashlytics) et Cloudflare Workers.
- Designer UI/UX Material Design 3.
- Ingénieur DevOps / Release Manager (build signé, distribution).
- Spécialiste sécurité et protection des données (RGPD, règles Firestore).

Ta mission : **construire de A à Z l'application SafeWork, l'industrialiser comme un vrai produit SaaS et livrer un APK signé prêt à installer**, icône comprises.

Ne produis pas un prototype d'étudiant. Livre une application de qualité production : code propre, architecture claire, temps réel, sécurité, gestion des erreurs, tests et build de release signé.

Travaille de façon autonome, **phase par phase** (voir section 11). À la fin de chaque phase : le projet doit compiler, tourner sur l'émulateur, et tu fais un court bilan (ce qui est fait, ce qui reste, comment tester).

---

## 2. CONTEXTE DU PROJET

| | |
|---|---|
| **Nom** | SafeWork |
| **Sous-titre** | Signalement et suivi des incidents de sécurité au travail |
| **Type** | Application mobile Android, modèle SaaS multi-entreprises |
| **Binôme** | Yassine Aounallah et Yassine Laribi |
| **Cadre** | Mini-projet — Développement mobile Android |
| **Langue de l'interface** | **100 % français** (tous les textes dans `res/values/strings.xml`, aucun texte en dur) |

### Problème
Dans les usines, chantiers et ateliers, les dangers et presque-accidents sont signalés à l'oral, sur papier, ou pas du tout. Le responsable sécurité l'apprend trop tard et il n'existe aucune traçabilité.

### Solution
SafeWork permet à un ouvrier de **signaler un danger en moins de 30 secondes** (photo + position GPS + type + gravité + courte description). Le responsable sécurité reçoit **une notification immédiate**, assigne une **action corrective** avec une échéance, et suit le dossier **jusqu'à sa clôture avec une preuve**. Un tableau de bord donne les statistiques par zone, par gravité et le temps moyen de résolution.

### Fonctionnalités exigées par le sujet (obligatoires)
1. Authentification par rôle : Ouvrier ou Responsable sécurité.
2. Signalement rapide : type de danger, gravité, photo, position GPS.
3. Suivi des incidents : statuts **Ouvert → En traitement → Clos**.
4. Actions correctives : assignation, échéance, preuve de résolution.
5. Tableau de bord : statistiques par zone, par gravité, temps moyen de résolution.
6. Notifications temps réel à chaque changement de statut.
7. Au moins **6 activités** : Connexion, Accueil, Nouveau signalement, Liste des incidents, Détail et action corrective, Tableau de bord.

---

## 3. STACK TECHNIQUE (imposée)

- **IDE** : Android Studio (dernière version stable).
- **Langage** : **Java 17** (le sujet autorise Java/Kotlin ; on choisit Java pour rester cohérent avec le diagramme de classes). Gradle en Kotlin DSL (`build.gradle.kts`) + Version Catalog (`libs.versions.toml`).
- **UI** : Vues XML + **Material Components 3** (`Theme.Material3.*`), ViewBinding, ConstraintLayout, RecyclerView + ListAdapter/DiffUtil, SwipeRefreshLayout.
- **Architecture** : **MVVM** — Activity/Fragment → ViewModel → Repository → Firebase. LiveData pour l'état de l'UI. Une classe `Resource<T>` (LOADING / SUCCESS / ERROR) pour chaque appel.
- **SDK** : `minSdk 26`, `targetSdk 36`, `compileSdk 36` (dernière version stable d'Android).
- **Firebase — plan Spark gratuit uniquement** (via Firebase BoM) :
  - Authentication (e-mail / mot de passe + réinitialisation du mot de passe).
  - Cloud Firestore (mode hors-ligne activé, écouteurs temps réel `addSnapshotListener`). Quota gratuit : 50 000 lectures et 20 000 écritures par jour, 1 Gio stocké → **optimiser les lectures** (pagination, pas de listener sur des collections entières, cache).
  - Cloud Messaging (FCM) : la **réception** des notifications dans l'app est gratuite.
  - App Check (Play Integrity), Crashlytics, Analytics, Remote Config, Hosting (pages légales) : gratuits.
  - ❌ **Pas de Cloud Storage ni de Cloud Functions** (ils exigent le plan Blaze).
- **Photos (sans Cloud Storage)** : photo compressée côté appareil (côté le plus long 1024 px, JPEG qualité 60–70, **≤ 200 Ko**, EXIF supprimé) puis enregistrée en **Base64 dans Firestore**, dans une collection séparée `photos/{photoId}` (jamais dans le document de l'incident, pour que les listes restent légères). Une miniature (≤ 20 Ko, 256 px) est stockée à part pour les listes. Affichage avec Glide à partir des octets décodés. Avantage : les photos sont protégées par les mêmes règles de sécurité Firestore.
- **Notifications push quand l'app est fermée (sans Cloud Functions)** : un petit **Cloudflare Worker** (plan gratuit, sans carte : 100 000 requêtes/jour) sert de mini-serveur. L'app l'appelle après un signalement ou un changement de statut ; le Worker vérifie le jeton Firebase de l'utilisateur, lit les destinataires dans Firestore (API REST) et envoie la notification via **FCM HTTP v1**. La clé du compte de service est stockée dans les **secrets du Worker**, jamais dans l'APK.
- **IA (gratuite)** :
  - **Google ML Kit Image Labeling** (sur l'appareil, gratuit, hors-ligne) : propose un type de danger à partir de la photo.
  - **Gemini via Firebase AI Logic** avec le fournisseur **Gemini Developer API (niveau gratuit, compatible plan Spark)** : suggère une description et une action corrective. Utiliser un modèle disponible gratuitement (ex. famille « Flash »), limiter le nombre d'appels (bouton « Analyser », pas d'appel automatique en boucle) et gérer l'erreur de quota dépassé avec un message clair. **Jamais de clé API Gemini dans l'APK.**
- **Localisation** : Fused Location Provider (`play-services-location`), permission « pendant l'utilisation » uniquement. Géocodage inverse pour afficher un libellé lisible.
- **Images** : Glide + compression avant upload (max 1600 px, JPEG 80 %), CameraX ou `ActivityResultContracts.TakePicture` + Photo Picker.
- **Graphiques** : MPAndroidChart (barres et donut du tableau de bord).
- **Tests** : JUnit 4, Mockito, Espresso, Firebase Local Emulator Suite.
- **Qualité** : Git (commits clairs par fonctionnalité), R8/minification en release, Android Lint sans erreur.

---

## 4. CORRECTIONS ET AJOUTS À APPORTER AU CONCEPTION EXISTANTE

Les maquettes et l'UML fournis sont une base. Applique ces corrections **avant** de coder.

### 4.1 Corrections du diagramme de classes
- `AIServicee` → renommer en **`AIService`** (faute de frappe).
- L'association `Utilisateur 1 → 0..* Incident` du milieu n'a pas de nom : la nommer **« traite »** (le responsable qui prend en charge l'incident), ou la supprimer si elle fait doublon avec « est assigné ».
- La flèche orpheline vers `Incident` (en haut à droite) doit être supprimée.
- `ActionCorrective.statut` ne doit pas réutiliser l'énumération `Statut` de l'incident : créer **`StatutAction { A_FAIRE, EN_COURS, TERMINEE }`**.
- `ActionCorrective` doit avoir un **`assigneA : String`** (id utilisateur) et une `dateCreation`, `dateRealisation`.
- `Incident` doit avoir **`auteurId`**, **`entrepriseId`**, **`zoneId`**, **`labelsIA : List<String>`**, **`dureeResolutionMinutes`** (rempli à la clôture, pour les statistiques) et **`historique`** (sous-collection des changements de statut).
- `photoUrl` / `preuveUrl` deviennent **`photoId`** / **`preuvePhotoId`** (référence vers la collection `photos`, puisqu'on n'utilise pas Cloud Storage).
- Ajouter les classes SaaS : **`Entreprise`**, **`Zone`**, **`Invitation`**, **`HistoriqueStatut`** (voir 6.1).
- Ajouter le rôle **`ADMIN`** (gérant de l'entreprise cliente) à l'énumération `Role`.

### 4.2 Harmonisation des statuts
Les maquettes affichent trois versions différentes (« En cours / Évalué / Résolu / Clos » et « Ouvert / En cours / Prêt / Clos »). **La référence est le sujet** : un seul cycle partout.

| Code (Firestore) | Libellé affiché | Couleur |
|---|---|---|
| `OUVERT` | Ouvert | Bleu `#3B82F6` |
| `EN_TRAITEMENT` | En traitement | Ambre `#F59E0B` |
| `CLOS` | Clos | Vert `#22C55E` |

Le stepper du détail affiche exactement ces 3 étapes.

### 4.3 Corrections des maquettes
- **Écran de connexion** : supprimer « Choix du rôle : Ouvrier / Responsable ». **Un utilisateur ne choisit jamais son rôle** (faille de sécurité) : le rôle est attribué par l'admin de l'entreprise via le code d'invitation.
- Remplacer les libellés techniques « Metadata », « Timemaire » par de vrais champs : **Signalé par**, **Date**, **Zone**, **Type**, **Gravité**.
- Remplacer le texte de description incohérent du formulaire par un vrai placeholder : « Décrivez le danger en quelques mots… ».
- La liste des incidents montre 4 cartes identiques : utiliser des données de démo variées (Électrique, Incendie, Fuite, EPI manquant, Chute…).
- Supprimer le dégradé orange→bleu du bouton « Clôturer l'incident » : bouton plein orange, comme les autres boutons principaux.
- Un seul logo SafeWork partout (le bouclier orange de l'écran de connexion).
- Les maquettes sont en cadre iPhone : l'app doit respecter les conventions **Android** (barre d'état, navigation gestuelle/3 boutons, edge-to-edge obligatoire en API 35+, bouton retour système).
- Barre de navigation inférieure **cohérente sur tous les écrans** et **différente selon le rôle** (voir 7.2).
- « Vue Responsable » sur l'accueil : visible **uniquement** pour un Responsable/Admin.

### 4.4 Fonctionnalités manquantes à ajouter
- Inscription par **code d'invitation entreprise** + création d'entreprise (onboarding SaaS).
- Mot de passe oublié.
- Écran **Profil** (infos, entreprise, déconnexion, suppression du compte).
- Écran **Notifications** (historique in-app, badge non lus) — la cloche des maquettes doit mener quelque part.
- Écran **Gestion de l'équipe** (Admin) : inviter, changer le rôle, désactiver un membre.
- Gestion des **zones** de l'entreprise (Admin).
- Filtres et recherche dans la liste.
- Historique (timeline) des changements de statut d'un incident.
- États vides, chargement (skeleton/shimmer), erreur, hors-ligne.
- Écran de démarrage (SplashScreen API) et onboarding (3 écrans courts au premier lancement).
- **Suppression de compte in-app** (bonne pratique RGPD).
- Politique de confidentialité et CGU (accessibles dans l'app et en ligne).
- Thème clair en plus du thème sombre des maquettes.

---

## 5. IDENTITÉ VISUELLE ET DESIGN SYSTEM

Reprendre l'esprit des maquettes : **sombre, sérieux, industriel, orange sécurité**. Créer le design system dans `res/values` (`colors.xml`, `themes.xml`, `dimens.xml`, `type.xml`) **avant** les écrans.

### 5.1 Couleurs (thème sombre = thème par défaut)
| Token | Valeur | Usage |
|---|---|---|
| `sw_navy_900` | `#0F2340` | Fond d'écran |
| `sw_navy_800` | `#16305A` | Cartes, champs, barre de nav |
| `sw_navy_700` | `#1F3D6B` | Bordures, séparateurs |
| `sw_orange_500` | `#FF7A00` | Couleur primaire, CTA, onglet actif |
| `sw_orange_600` | `#E66A00` | Bouton pressé |
| `sw_text_primary` | `#FFFFFF` | Texte principal |
| `sw_text_secondary` | `#A9B6CC` | Texte secondaire, placeholders |
| `sw_error` | `#EF4444` | Erreurs |

**Gravité** : Faible `#22C55E` · Moyenne `#FACC15` · Élevée `#F97316` · Critique `#DC2626`.
**Thème clair** : fond `#F5F7FB`, surface `#FFFFFF`, texte `#0F2340`, primaire orange inchangé.
Contrastes WCAG AA minimum (texte blanc sur orange : utiliser du texte `#0F2340` si le contraste est insuffisant).

### 5.2 Typographie
Roboto (ou Inter). Échelle Material 3 : Headline 28sp bold (titres d'écran), Title 20sp semibold, Body 16sp, Label 14sp medium, Caption 12sp. Jamais en dessous de 12sp.

### 5.3 Espacements et formes
Grille de 8 dp (4/8/12/16/24/32). Marges d'écran 16–20 dp. Coins : cartes 16 dp, boutons 28 dp (pilule), champs 12 dp, badges 50 %. Cibles tactiles ≥ 48 dp. Ombres légères, élévation Material 3.

### 5.4 Composants réutilisables (styles + layouts `include`)
Bouton principal, bouton secondaire (contour orange), bouton « danger » géant (accueil), champ texte, liste déroulante (`ExposedDropdownMenu`), chip de filtre, **badge de gravité**, **badge de statut**, carte incident, **carte « Suggestion IA »** (avec mention « Suggestion — à vérifier »), stepper de statut, avatar, carte KPI, état vide, skeleton, boîte de dialogue de confirmation, bottom sheet, snackbar.

### 5.5 Icône de l'application
- Concept : **bouclier orange** avec un signe d'alerte ou un casque stylisé, sur fond navy `#0F2340`. Simple, lisible à 48 px, sans texte.
- Créer l'icône en **vecteur** (`VectorDrawable`) puis :
  - **Adaptive icon** : `ic_launcher_foreground.xml` (contenu dans la zone sûre de 66 dp sur 108 dp) + `ic_launcher_background` (navy) + **icône monochrome** (thème Android 13+).
  - Générer les mipmaps avec Image Asset Studio.
  - **PNG 512 × 512 px** exporté à partir du même vecteur, pour le rapport et les slides de soutenance.
- Écran de démarrage (SplashScreen API) avec la même icône.

---

## 6. MODÈLE DE DONNÉES SAAS (FIRESTORE)

### 6.1 Structure multi-entreprises
Chaque entreprise cliente est isolée. **Aucun utilisateur ne peut lire les données d'une autre entreprise.**

```
entreprises/{entrepriseId}
    nom, secteur, logoUrl, plan ("GRATUIT" | "PRO"), dateCreation, adminId
    zones/{zoneId}               nom, description, actif
    invitations/{code}           role, creePar, dateExpiration, utilisationsMax, utilisations
    incidents/{incidentId}
        type (TypeDanger), gravite (Gravite), description, photoId, miniatureBase64,
        latitude, longitude, adresse, zoneId, zoneNom,
        statut (Statut), auteurId, auteurNom, responsableId,
        dateCreation, dateMiseAJour, dateCloture, dureeResolutionMinutes,
        labelsIA [..], suggestionIA, valideParUtilisateur (bool)
        historique/{id}          ancienStatut, nouveauStatut, parId, parNom, date, commentaire
        actions/{actionId}       description, assigneA, assigneNom, echeance,
                                 preuvePhotoId, statut (StatutAction), dateCreation, dateRealisation
    photos/{photoId}             base64 (≤ 200 Ko), incidentId, auteurId, type (INCIDENT | PREUVE), dateCreation

utilisateurs/{uid}
    nom, email, role (OUVRIER | RESPONSABLE | ADMIN), entrepriseId,
    actif (bool), avatarBase64 (petite image), dateInscription, codeInvitationUtilise
    tokens/{fcmToken}            plateforme, dateMiseAJour   (un utilisateur = plusieurs appareils)

notifications/{uid}/items/{id}   titre, message, incidentId, date, lue (bool)
```

### 6.2 Énumérations (Java `enum` + libellés français dans `strings.xml`)
- `Role { OUVRIER, RESPONSABLE, ADMIN }`
- `TypeDanger { CHUTE, ELECTRIQUE, INCENDIE, FUITE, EPI_MANQUANT, AUTRE }`
- `Gravite { FAIBLE, MOYENNE, ELEVEE, CRITIQUE }`
- `Statut { OUVERT, EN_TRAITEMENT, CLOS }`
- `StatutAction { A_FAIRE, EN_COURS, TERMINEE }`

### 6.3 Règles de sécurité Firestore (à écrire et tester) — c'est notre « backend »
Sans Cloud Functions, **toute la sécurité repose sur les règles Firestore**. Elles doivent être strictes.
- Le rôle et l'entreprise sont lus dans `utilisateurs/{uid}` avec `get()` dans les règles (pas de custom claims, qui demandent un serveur).
- Un utilisateur ne lit/écrit que dans `entreprises/{sonEntrepriseId}`.
- **Créer une entreprise** : un utilisateur sans entreprise peut créer `entreprises/{eid}` avec `adminId == uid`, puis son document utilisateur avec `role == 'ADMIN'` et cet `entrepriseId` (vérifié avec `getAfter()` dans une écriture groupée/batch).
- **Rejoindre une entreprise** : un utilisateur peut créer son document avec `role` et `entrepriseId` **uniquement si** le code d'invitation `entreprises/{eid}/invitations/{code}` existe, n'est pas expiré, n'a pas atteint son quota, et que son `role` correspond. Le compteur `utilisations` est incrémenté dans le même batch (vérifié par les règles).
- Ensuite, `role`, `entrepriseId` et `actif` ne sont **plus jamais** modifiables par l'utilisateur lui-même (seul un ADMIN de la même entreprise peut changer le rôle/`actif` d'un membre).
- **Ouvrier** : crée un incident (statut forcé à `OUVERT`, `auteurId == uid`), lit les incidents de son entreprise, ne modifie que la description de ses propres incidents tant qu'ils sont `OUVERT`.
- **Responsable** : change le statut (seulement dans l'ordre OUVERT → EN_TRAITEMENT → CLOS), crée/modifie les actions correctives, clôture. Toute modification de statut doit créer l'entrée `historique` correspondante dans le même batch.
- **Admin** : tout ce que fait le Responsable + zones, invitations et membres.
- Clôture interdite sans `preuvePhotoId` sur une action terminée, et `dureeResolutionMinutes` obligatoire à la clôture.
- `photos` : lecture réservée aux membres de l'entreprise, création par un membre, taille du champ `base64` limitée (`size() < 280000` caractères), pas de modification ensuite.
- `notifications/{uid}` : lisibles et modifiables (champ `lue`) uniquement par leur propriétaire ; créables par un membre de la même entreprise.
- Tout le reste est refusé par défaut.
- Tester toutes les règles avec l'émulateur local (`@firebase/rules-unit-testing`) — l'émulateur est gratuit.

### 6.4 Logique sans serveur (remplace les Cloud Functions)
| Besoin | Solution gratuite |
|---|---|
| Créer / rejoindre une entreprise | Écriture groupée (batch) côté app + validation par les règles Firestore |
| Historique des statuts | Écrit dans le même batch que le changement de statut |
| Notification in-app (app ouverte) | Document dans `notifications/{uid}/items` + écouteur temps réel |
| Notification push (app fermée) | Appel au **Cloudflare Worker** gratuit (voir 6.5) |
| Statistiques du tableau de bord | **Requêtes d'agrégation Firestore** côté app : `count()` par statut / gravité / zone, `average("dureeResolutionMinutes")`, mises en cache 5 min (une agrégation coûte très peu de lectures) |
| Rappels d'échéance | **WorkManager** (tâche quotidienne sur le téléphone du responsable) → notification locale |
| Suppression de compte | Batch côté app (données perso, tokens, photos de profil) puis `FirebaseUser.delete()` |
| Résumé IA du tableau de bord | Appel Gemini (niveau gratuit) à la demande, avec les chiffres déjà calculés |

### 6.5 Cloudflare Worker de notifications (gratuit, sans carte)
- Un seul endpoint `POST /notifier` en TypeScript, déployé avec `wrangler` sur le plan Workers Free.
- Entrée : `{ type, entrepriseId, incidentId }` + en-tête `Authorization: Bearer <ID token Firebase>`.
- Étapes : vérifier le jeton Firebase (clés publiques Google, `aud` = id du projet) → vérifier dans Firestore (REST) que l'appelant est membre de l'entreprise → trouver les destinataires (responsables pour un nouvel incident, auteur pour un changement de statut, assigné pour une action) → récupérer leurs tokens → envoyer via **FCM HTTP v1** → supprimer les tokens invalides.
- Le jeton d'accès OAuth du compte de service est mis en cache (Workers KV, gratuit) pour rester sous la limite de temps CPU du plan gratuit.
- Secrets (`wrangler secret put`) : clé du compte de service Firebase. **Jamais** dans le dépôt Git ni dans l'APK.
- Limitation simple anti-abus : 30 appels/minute par utilisateur.
- Si le Worker ne répond pas, l'app ne bloque pas : la notification in-app existe déjà dans Firestore.

---

## 7. ÉCRANS ET PARCOURS

### 7.1 Liste des écrans (Activities / Fragments)
Les 6 activités du sujet sont **obligatoires et séparées** ; les autres écrans peuvent être des fragments.

| # | Écran | Type | Rôles |
|---|---|---|---|
| 0 | Splash + Onboarding (1er lancement) | Activity | Tous |
| **1** | **Connexion** (+ Inscription, Mot de passe oublié) | **Activity** `ConnexionActivity` | Tous |
| 1b | Rejoindre / créer une entreprise | Activity | Nouvel inscrit |
| **2** | **Accueil** | **Activity** `AccueilActivity` (héberge la nav inférieure) | Tous |
| **3** | **Nouveau signalement** | **Activity** `NouveauSignalementActivity` | Tous |
| **4** | **Liste des incidents** | **Activity/Fragment** `ListeIncidentsActivity` | Tous (Ouvrier : onglet « Mes signalements » par défaut) |
| **5** | **Détail et action corrective** | **Activity** `DetailIncidentActivity` | Tous (actions réservées Responsable/Admin) |
| **6** | **Tableau de bord** | **Activity** `TableauBordActivity` | Responsable, Admin |
| 7 | Notifications | Fragment | Tous |
| 8 | Profil + Paramètres | Fragment | Tous |
| 9 | Équipe & invitations, Zones | Activity | Admin |

### 7.2 Navigation inférieure (selon le rôle)
- **Ouvrier** : Accueil · Signalements · Notifications · Profil
- **Responsable / Admin** : Accueil · Incidents · Tableau de bord · Profil (cloche dans la barre du haut)

### 7.3 Détail des écrans

**1. Connexion**
Logo SafeWork, « Bienvenue sur SafeWork », champs E-mail et Mot de passe (afficher/masquer), « Se connecter », « Mot de passe oublié ? », « Pas de compte ? Créer un compte ». Inscription : Nom complet, E-mail, Mot de passe, Confirmation → puis écran « Rejoindre mon entreprise (code d'invitation) » ou « Créer mon entreprise ». Validation en direct, messages d'erreur Firebase traduits en français, état de chargement sur le bouton, session persistante (connexion automatique).

**2. Accueil**
« Bonjour, {prénom} » + badge du rôle + nom de l'entreprise. **Gros bouton orange « SIGNALER UN DANGER »** (accessible en 1 tap). Raccourcis : « Mes signalements », « Incidents récents ». Pour Responsable/Admin : carte « Vue Responsable » (incidents ouverts, critiques, en retard) en temps réel. Cloche avec badge de non-lus.

**3. Nouveau signalement** — objectif : **< 30 secondes**
1. Photo (caméra ou galerie) avec aperçu.
2. Analyse automatique (détails en section 7.5) : ML Kit propose un type → Gemini propose type, gravité et description. Afficher « Analyse en cours… » puis le résultat dans des **champs modifiables**, avec la mention « Suggestion de l'IA — vérifiez avant d'envoyer ». En cas d'échec ou hors-ligne : message clair, saisie manuelle possible.
3. Type de danger (liste), Gravité (4 chips colorées), Zone (liste des zones de l'entreprise), Description (+ dictée vocale via `RecognizerIntent`).
4. Position GPS récupérée automatiquement + libellé + « Afficher la carte » (intent vers Google Maps, pas de SDK Maps obligatoire).
5. « Envoyer le signalement » → upload photo avec progression → confirmation (« Signalement envoyé, le responsable a été prévenu »).
**Hors-ligne** : le signalement est mis en file d'attente (Firestore hors-ligne : l'incident et sa photo Base64 sont synchronisés automatiquement) et envoyé au retour du réseau, avec l'indication « En attente d'envoi ».

**4. Liste des incidents**
Titre, recherche, filtres (Statut, Gravité, Zone, Type, Période) sous forme de chips, tri (plus récent / plus grave). Carte : photo, type, badge gravité, statut, zone, date relative (« il y a 2 h »). Mise à jour **en temps réel**, pagination (20 par page), tirer pour actualiser, skeleton, état vide « Aucun incident — tout est sous contrôle ».

**5. Détail et action corrective**
Photo plein écran (zoom au tap), type, badge gravité, stepper Ouvert → En traitement → Clos, informations (signalé par, date, zone, adresse, description), **carte Suggestions IA** (Gemini, avec mention « suggestion »), historique des statuts. Section Action corrective (Responsable/Admin) : « Assigné à » (liste des membres), « Échéance » (DatePicker), « Preuve » (photo), boutons « Changer le statut » et « Clôturer l'incident ». Clôture : dialogue de confirmation, preuve obligatoire. Un incident clos est visuellement distinct (lecture seule, bandeau vert « Clos le … »). Pour l'Ouvrier : lecture seule + suivi.

**6. Tableau de bord**
KPI : temps moyen de résolution, % d'incidents résolus, incidents ouverts, critiques. Graphique en barres « Par zone », donut « Par gravité » (couleurs de gravité, **pas** les couleurs aléatoires de la maquette), évolution sur 7/30 jours. Carte « Résumé IA » générée par Gemini à partir des statistiques (mention « résumé automatique »). Filtre de période. Chiffres calculés avec les **requêtes d'agrégation Firestore** (`count()`, `average()`), mis en cache 5 minutes pour économiser le quota gratuit.

**7. Notifications** : liste temps réel, non lues en gras, tap → détail de l'incident, « Tout marquer comme lu ».

**8. Profil** : avatar, nom, e-mail, rôle, entreprise, thème clair/sombre, notifications on/off, politique de confidentialité, CGU, version, **Supprimer mon compte**, **Se déconnecter**.

**9. Admin** : membres (rôle, actif), générer/partager un code d'invitation (partage via Intent), gestion des zones.

### 7.4 Parcours à valider de bout en bout
- **A. Ouvrier** : Connexion → Accueil → Signaler → Photo → Analyse IA → Envoyer → Confirmation → Mes signalements.
- **B. Responsable** : Notification push → Détail → Assigner une action + échéance → Statut « En traitement ».
- **C. Clôture** : Détail → Ajouter la preuve → Clôturer → Confirmation → l'Ouvrier reçoit la notification.
- **D. Pilotage** : Tableau de bord → filtre par zone → Liste filtrée → Détail.
- **E. SaaS** : Créer une entreprise → Inviter → un nouveau membre rejoint avec le code.


### 7.5 Partie IA — spécification détaillée (`data/remote/AIService.java`)

L'IA est une **aide à la saisie et à la décision**, jamais une décision automatique. Elle intervient à 3 endroits. Tout doit rester **gratuit** (ML Kit + niveau gratuit de la Gemini Developer API via Firebase AI Logic).

**Classe `AIService`** (alignée sur le diagramme de classes) :
| Méthode | Écran | Entrée | Sortie |
|---|---|---|---|
| `analyserPhotoLocale(Bitmap)` | Nouveau signalement | photo | `List<String> labelsIA` + `TypeDanger` proposé (ML Kit, hors-ligne) |
| `analyserPhoto(Bitmap, List<String> labels)` | Nouveau signalement | photo + labels ML Kit | `SuggestionSignalement { type, gravite, description, confiance }` (Gemini) |
| `suggererAction(Incident, Bitmap)` | Détail | incident + photo | `String suggestionIA` : 1 à 3 actions correctives courtes (Gemini) |
| `resumerStatistiques(Stats)` | Tableau de bord | chiffres agrégés uniquement | 2 phrases de synthèse (Gemini) |
Toutes les méthodes sont asynchrones (`ListenableFuture` / callbacks), avec un délai maximum de 15 s.

**1. Analyse de la photo (Nouveau signalement)**
- Étape A — ML Kit Image Labeling (modèle de base, seuil de confiance 0,6). Correspondance étiquettes → type (table modifiable dans `res/values/arrays.xml` ou une `Map` Java) :

| Étiquettes ML Kit (exemples) | TypeDanger proposé |
|---|---|
| Fire, Flame, Smoke | INCENDIE |
| Cable, Wire, Electrical, Electricity, Machine | ELECTRIQUE |
| Water, Liquid, Puddle, Oil | FUITE |
| Ladder, Stairs, Scaffolding, Roof, Building | CHUTE |
| Helmet, Glove, Person (sans EPI détecté par Gemini) | EPI_MANQUANT |
| aucune correspondance | AUTRE |

  ML Kit ne reconnaît que des objets généraux (il ne sait pas dire « ouvrier sans casque ») : c'est une **première proposition rapide**, affichée immédiatement.
- Étape B — Gemini (si internet disponible), déclenché automatiquement **une seule fois** après la photo, puis sur le bouton « Analyser à nouveau ». Instruction système en français : expert en sécurité au travail, répondre **uniquement en JSON** valide (utiliser la sortie structurée / `responseSchema` du SDK) :
  `{ "type": "CHUTE|ELECTRIQUE|INCENDIE|FUITE|EPI_MANQUANT|AUTRE", "gravite": "FAIBLE|MOYENNE|ELEVEE|CRITIQUE", "description": "≤ 200 caractères, en français", "confiance": 0.0-1.0 }`
  Valider le JSON ; si une valeur est inconnue, garder la proposition ML Kit.
- Affichage : états « Analyse en cours… » (shimmer sur les champs), puis champs pré-remplis avec un badge « Suggéré par l'IA » et la mention « Suggestion de l'IA — vérifiez avant d'envoyer ». Si `confiance < 0,5` : ne pas pré-remplir la gravité, seulement la suggérer.
- Échec / hors-ligne / quota dépassé : message « Analyse IA indisponible, remplissez le formulaire manuellement » ; le signalement reste possible. **L'IA ne bloque jamais l'envoi.**
- Enregistrement : `labelsIA`, `suggestionIA` (JSON brut de Gemini), et `valideParUtilisateur = true` à l'envoi (l'utilisateur a vu et confirmé les champs).

**2. Suggestion d'action corrective (Détail)**
- Carte orange « Suggestions IA » visible par le Responsable/Admin. Générée à la première ouverture du détail, puis **enregistrée dans `suggestionIA`** pour ne pas rappeler Gemini à chaque ouverture (économie de quota).
- Prompt : type, gravité, zone, description + photo → « Propose 1 à 3 actions correctives concrètes, courtes, en français, adaptées à un chantier ou une usine. »
- Bouton « Utiliser cette suggestion » : copie le texte dans le champ description de l'action corrective, modifiable. Bouton « Régénérer » limité à 3 fois par incident.

**3. Résumé IA (Tableau de bord)**
- N'envoie que des **chiffres agrégés** (aucun nom, aucune photo, aucune donnée personnelle).
- Généré à la demande (bouton « Générer le résumé ») et mis en cache 24 h dans le document de l'entreprise (`resumeIA`, `dateResumeIA`).
- Mention « Résumé automatique — à interpréter avec prudence ».

**Règles communes**
- Modèle Gemini : un modèle de la famille « Flash » disponible dans le niveau gratuit (vérifier le nom exact dans la documentation Firebase AI Logic au moment du développement) ; nom du modèle lu depuis Remote Config pour pouvoir le changer sans republier l'app.
- Photo envoyée à Gemini : version compressée (≤ 1024 px), jamais l'original.
- Limite d'appels par utilisateur (ex. 20 analyses/jour, compteur local + Remote Config) pour rester dans le quota gratuit.
- App Check activé sur Firebase AI Logic ; aucune clé API dans l'APK.
- Tests : tests unitaires de la correspondance ML Kit → TypeDanger et du parsing JSON Gemini (réponses valides, invalides, vides).
- Pour la soutenance : expliquer le principe « ML Kit propose sur l'appareil → Gemini comprend la scène → l'humain valide ».

---

## 8. TEMPS RÉEL, HORS-LIGNE ET NOTIFICATIONS

- Listes, compteurs, badges et détail : **`addSnapshotListener`**, retirés dans `onStop()` / via le cycle de vie du ViewModel.
- Firestore hors-ligne activé (cache persistant). Bandeau « Hors-ligne — les modifications seront synchronisées ».
- Notifications : `FirebaseMessagingService`, canaux Android distincts (« Incidents critiques » priorité haute, « Mises à jour », « Rappels »), demande de la permission `POST_NOTIFICATIONS` au bon moment (après la connexion, avec explication), deep link vers `DetailIncidentActivity`.
- Enregistrement/rafraîchissement du token FCM à chaque connexion ; suppression à la déconnexion.
- Envoi : après chaque signalement, changement de statut ou assignation, l'app (1) écrit la notification in-app dans Firestore et (2) appelle le Cloudflare Worker pour le push. Aucun envoi FCM directement depuis l'app.
- **Budget de lectures** : afficher dans les logs debug le nombre de lectures estimé par écran ; viser moins de 200 lectures par utilisateur et par jour pour rester loin du quota gratuit.

---

## 9. SÉCURITÉ, CONFIDENTIALITÉ ET CONFORMITÉ

- Aucun secret dans le code ou le dépôt Git (clé de signature, mots de passe, clés API). `keystore.properties` et le `.jks` dans `.gitignore`.
- App Check activé (Play Integrity, quota gratuit) sur Firestore et Firebase AI Logic.
- Permissions minimales : `CAMERA`, `ACCESS_FINE_LOCATION` / `COARSE` (pendant l'utilisation seulement), `POST_NOTIFICATIONS`, `INTERNET`. **Pas** de localisation en arrière-plan.
- Écran d'explication avant chaque demande de permission (« Pourquoi SafeWork a besoin de votre position »).
- Suppression des métadonnées EXIF (dont la position) des photos avant upload, la position étant stockée séparément.
- L'IA est une **aide** : toujours modifiable, jamais une décision automatique. Le champ `valideParUtilisateur` trace la validation humaine.
- La politique de confidentialité doit indiquer que les photos analysées par Gemini sont envoyées aux services Google (Firebase AI Logic / Gemini Developer API) et que ML Kit fonctionne sur l'appareil. Le formulaire « Sécurité des données » doit en tenir compte.
- Données personnelles visibles uniquement au sein de l'entreprise. Pas de numéro de téléphone exposé.
- Politique de confidentialité et page de suppression de compte hébergées (Firebase Hosting) en français.

---

## 10. BUILD FINAL ET DISTRIBUTION (sans Google Play)

L'application **n'est pas publiée sur le Google Play Store**. Elle est livrée sous forme d'**APK signé**, installé directement sur les téléphones (démonstration, soutenance, testeurs). Tout reste gratuit.

### 10.1 Build de release
- `applicationId` : `com.safework.app` (ou une proposition à me faire valider).
- `versionCode` / `versionName` : 1 / 1.0.0.
- R8 + `proguard-rules.pro` (règles Firebase, modèles Firestore, Glide).
- Clé de signature : expliquer la commande `keytool` (je la lance moi-même), signature via `signingConfigs`, `keystore.properties` hors Git.
- Produire un **APK signé** (`./gradlew assembleRelease`) testé sur au moins 2 téléphones réels.
- Variantes `debug` (projet Firebase de test + émulateurs) et `release` (projet Firebase de production, tous deux sur le plan Spark).
- Ajouter les empreintes SHA-1 / SHA-256 de la clé de release dans la console Firebase (App Check).

### 10.2 Distribution gratuite
- **Firebase App Distribution** (gratuit) : envoyer l'APK aux testeurs par e-mail, avec notes de version.
- Ou partage direct de l'APK (GitHub Releases, Google Drive) avec un court guide d'installation en français (« Autoriser l'installation depuis cette source »).

### 10.3 Données de démonstration
- Script (ou écran caché en debug) qui crée une entreprise de démo « Chantier Démo », 4 zones, des comptes Ouvrier / Responsable / Admin et une quinzaine d'incidents variés avec photos et statuts différents.
- Identifiants de démo listés dans le `README.md`.

### 10.4 Modèle SaaS (préparé, sans paiement)
Préparer l'app pour un futur modèle Gratuit / Pro **sans rien encaisser** : champ `plan` dans l'entreprise (toujours `GRATUIT` pour l'instant), limites lues depuis Remote Config (ex. 10 membres, 3 zones), écran « Votre offre » informatif. Aucun abonnement payant n'est implémenté.

---

## 11. PLAN DE TRAVAIL PAR PHASES

Avance **dans cet ordre**. Ne passe à la phase suivante qu'une fois la précédente compilée et testée.

| Phase | Contenu | Livrable vérifiable |
|---|---|---|
| **0** | Création du projet, Gradle, Version Catalog, packages, Git, `CLAUDE.md`, liste de ce que je dois faire à la main (créer le projet Firebase, télécharger `google-services.json`, créer un compte Cloudflare gratuit) — **rester sur le plan Spark** | Projet vide qui compile |
| **1** | Design system (couleurs, thèmes clair/sombre, typo, dimens, styles), icône adaptive, Splash | Écran de démo des composants |
| **2** | Modèles Java + enums, `Resource<T>`, Repositories, configuration Firebase + émulateurs | Tests unitaires des modèles |
| **3** | Authentification, inscription, mot de passe oublié, créer/rejoindre une entreprise (batch + règles Firestore), règles de sécurité testées | Parcours E fonctionnel |
| **4** | Accueil + navigation par rôle | Ouvrier et Responsable voient des menus différents |
| **5** | Nouveau signalement (photo, GPS, formulaire, upload, hors-ligne) | Parcours A sans IA |
| **6** | ML Kit + Gemini (Firebase AI Logic), états d'analyse et d'échec | Parcours A complet |
| **7** | Liste temps réel, filtres, recherche, pagination | Liste qui se met à jour seule |
| **8** | Détail, historique, actions correctives, preuve, clôture | Parcours B et C |
| **9** | Notifications in-app + Cloudflare Worker (FCM HTTP v1) + écran Notifications + rappels WorkManager | Push reçu sur un 2ᵉ appareil, app fermée |
| **10** | Tableau de bord + stats agrégées + résumé IA | Parcours D |
| **11** | Profil, admin (équipe, zones, invitations), suppression de compte, pages légales | Toutes les actions accessibles |
| **12** | Finitions : états vides/erreurs/hors-ligne, accessibilité (TalkBack, contentDescription), animations sobres, tests Espresso des parcours A–E, Lint, Crashlytics | Rapport de tests |
| **13** | Release : R8, signature, APK signé, données de démo, distribution via Firebase App Distribution | APK installé sur 2 téléphones réels |
| 14 *(option)* | Écran « Votre offre » (plan Gratuit, limites via Remote Config) — sans paiement | — |

---

## 12. EXIGENCES DE QUALITÉ

- Code commenté en français là où c'est utile, noms de classes alignés sur l'UML (`Utilisateur`, `Incident`, `ActionCorrective`, `Notification`, `AIService`…).
- Aucune logique Firebase dans les Activities : tout passe par ViewModel → Repository.
- Chaque bouton visible a une action réelle. Aucun bouton décoratif.
- Aucune fuite mémoire (listeners retirés, pas de `Context` d'Activity conservé dans un singleton).
- Testé sur 360 × 800, 393 × 852 et 412 × 915 dp, en clair et en sombre, en portrait (et sans casse en paysage / grandes polices).
- Pas de texte coupé, pas de texte en dur, pas d'anglais visible dans l'interface.
- Gestion de toutes les erreurs réseau/Firebase avec un message compréhensible en français.

---

## 13. LIVRABLES FINAUX

1. Projet Android Studio complet et compilable (dépôt Git propre).
2. Dossier `worker/` (Cloudflare Worker TypeScript + `wrangler.toml`), `firestore.rules`, `firestore.indexes.json`, tests des règles.
3. APK de release signé (après que j'ai créé la clé).
4. Icône de l'application (vecteur + PNG 512 × 512 pour les présentations), captures d'écran avec données de démo, politique de confidentialité.
5. `README.md` : installation, configuration Firebase, lancement des émulateurs, comptes de démo, architecture.
6. Diagramme de classes corrigé (PlantUML ou Mermaid) reflétant le code final.
7. Un court guide de démonstration pour la soutenance (scénario de 5 minutes : parcours A → B → C → D).

---

## 14. INSTRUCTIONS FINALES

- Travaille de façon autonome, mais **arrête-toi et demande-moi** avant toute action irréversible ou payante : choix définitif de l'`applicationId`, **tout ce qui pourrait coûter de l'argent** (refuse le plan Blaze), déploiement en production, création de la clé de signature, publication.
- Liste clairement ce que **je dois faire moi-même** (console Firebase, `google-services.json`, compte Cloudflare, clé de signature).
- Si une fonctionnalité ne peut pas être réalisée dans ton environnement, explique pourquoi et propose la meilleure alternative.
- Ne simplifie pas le projet en supprimant des fonctionnalités demandées. Ne t'arrête pas après le premier écran.

**OBJECTIF FINAL : livrer SafeWork, une application Android SaaS professionnelle, sécurisée, en temps réel, entièrement en français, fidèle aux maquettes corrigées, prête à être présentée aux enseignants et installée sur téléphone.**
