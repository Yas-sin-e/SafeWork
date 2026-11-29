# SafeWork — Guide complet, de la création aux tests

*Ce guide explique toute l'application avec des mots simples, dans l'ordre où elle a été construite.
Pour le rôle de chaque fichier un par un, voir [SOUTENANCE_V2.md](SOUTENANCE_V2.md). Pour les
résultats détaillés de l'IA, voir [04_EVAL_IA.md](04_EVAL_IA.md).*

---

## Sommaire

1. [L'idée en une minute](#1-lidée-en-une-minute)
2. [Les outils choisis (tous gratuits)](#2-les-outils-choisis-tous-gratuits)
3. [La construction, étape par étape](#3-la-construction-étape-par-étape)
4. [Le voyage d'un signalement, de la photo à la résolution](#4-le-voyage-dun-signalement-de-la-photo-à-la-résolution)
5. [La base de données : ce qu'elle contient et comment la voir](#5-la-base-de-données--ce-quelle-contient-et-comment-la-voir)
6. [L'intelligence artificielle : ses 3 décisions, vérifiées](#6-lintelligence-artificielle--ses-3-décisions-vérifiées)
7. [La sécurité](#7-la-sécurité)
8. [Les tests : ce qui est vérifié et comment le refaire](#8-les-tests--ce-qui-est-vérifié-et-comment-le-refaire)
9. [Lancer l'application](#9-lancer-lapplication)
10. [Petit glossaire](#10-petit-glossaire)

---

## 1. L'idée en une minute

| | |
|---|---|
| **Le problème** | Sur un chantier ou dans une usine, un danger (câble à nu, fuite, issue bloquée…) est signalé à l'oral ou pas du tout. Le responsable sécurité l'apprend trop tard, et rien n'est tracé. |
| **La solution** | L'ouvrier prend une photo et signale le danger en moins de 30 secondes. Le responsable est prévenu tout de suite, assigne une action corrective avec une date limite et marque le danger comme résolu, avec une photo de preuve. |
| **Les 3 statuts** | **Ouvert** : danger signalé, personne ne s'en occupe encore. **En traitement** : une action corrective est assignée. **Résolu** : le danger est corrigé, la preuve est ajoutée et le dossier est fermé (on ne peut plus le modifier). Le sujet appelle ce dernier statut « Clos » ; l'application affiche « Résolu », plus clair. Le code enregistré dans la base reste `CLOS`. |
| **Les 3 rôles** | **Ouvrier** : signale et suit ses signalements. **Responsable** : traite les incidents. **Admin** : gère l'équipe, les zones et les codes d'invitation, et peut aussi traiter les incidents. |
| **SaaS** | Plusieurs entreprises utilisent la même application, chacune ne voit **que ses propres** données. |

---

## 2. Les outils choisis (tous gratuits)

Contrainte n°1 du projet : **zéro euro, aucune carte bancaire**.

| Besoin | Outil | Pourquoi celui-là |
|---|---|---|
| Écrire l'application | **Android Studio**, langage **Java 17** | Imposé par le sujet ; Java colle au diagramme de classes. |
| Interface | Vues **XML** + **Material 3** | Composants modernes (boutons, listes, cartes). |
| Comptes utilisateurs | **Firebase Authentication** (e-mail + mot de passe) | Gratuit, sécurisé, réinitialisation du mot de passe incluse. |
| Base de données | **Cloud Firestore** (plan **Spark** gratuit) | Temps réel : l'écran se met à jour seul. Fonctionne hors-ligne. |
| Photos | Stockées **dans Firestore** en texte (Base64), réduites à moins de 200 Ko | Cloud Storage est payant (plan Blaze) : on l'évite. |
| Notifications push | Un petit serveur **Cloudflare Worker** (gratuit) + **FCM** | Les Cloud Functions de Firebase sont payantes. |
| IA sur le téléphone | **ML Kit** (reconnaissance d'objets) | Gratuit, marche sans internet. |
| IA « qui comprend » | **Gemini** via **Firebase AI Logic** (niveau gratuit) | Aucune clé secrète dans l'application. |
| Graphiques | **MPAndroidChart** | Barres et camembert du tableau de bord. |

---

## 3. La construction, étape par étape

### Étape 1 — Le projet vide
- Création du projet dans Android Studio avec l'identifiant `com.safework.app`, puis réglages
  Gradle (`build.gradle.kts`, `gradle/libs.versions.toml` qui liste toutes les bibliothèques et
  leurs versions).
- Dépôt Git sur GitHub, avec des commits courts en français.

### Étape 2 — Le design
- `res/values/colors.xml` : bleu marine (fond) et orange sécurité (boutons), plus 4 couleurs de
  gravité (vert, jaune, orange, rouge).
- `themes.xml`, `styles.xml`, `dimens.xml` et `type.xml` : thème sombre et thème clair, tailles et
  styles de texte.
- `strings.xml` : **tous** les textes en français. Aucun texte n'est écrit en dur dans le code.
- Icône : bouclier orange avec un point d'exclamation, en icône adaptative Android.

### Étape 3 — Les données (dossier `models/`)
Une classe Java par type de donnée, alignée sur le diagramme de classes :

| Classe | Ce qu'elle représente |
|---|---|
| `Entreprise` | Le client (nom, secteur, plan GRATUIT, résumé IA du tableau de bord). |
| `Utilisateur` | Une personne : nom, e-mail, rôle, entreprise, actif ou non. |
| `Zone` | Un endroit du site, par exemple « Atelier A ». |
| `Incident` | Un danger signalé : type, gravité, description, photo, GPS, statut, réponse de l'IA… |
| `ActionCorrective` | Ce qu'il faut faire, par qui, avant quand, et la photo de preuve. |
| `HistoriqueStatut` | Une ligne de l'historique : qui est passé de quel statut à quel statut, et quand. |
| `Invitation` | Un code pour rejoindre une entreprise avec un rôle donné. |
| `Notification` | Un message affiché dans l'application. |

Les codes métier (types, gravités, statuts) sont dans `utils/Constantes.java`. Leurs libellés
français sont dans `res/values/arrays.xml`.

### Étape 4 — Une seule porte vers Firebase : `config/FirebaseConfig.java`
**Tout** le code qui parle à Firebase est dans cette classe : connexion, inscription, création
d'entreprise, lecture et écriture des incidents, photos, notifications…

Les écrans appellent une méthode et reçoivent la réponse de deux façons possibles :
`succes(valeur)` ou `echec(message en français)`. Avantage : on comprend vite où se trouve la logique,
et un écran ne contient jamais de code Firebase.

### Étape 5 — Les règles de sécurité : `firestore.rules`
Sans serveur payant, c'est **la base de données elle-même** qui refuse les actions interdites.
Les règles sont écrites puis testées : voir [section 7](#7-la-sécurité) et [section 8](#8-les-tests--ce-qui-est-vérifié-et-comment-le-refaire).

### Étape 6 — Les 10 écrans (dossier `activities/`)
On passe d'un écran à l'autre avec un `Intent`. Pour ouvrir le détail d'un incident, par exemple,
l'écran transmet `incidentId`.

```
ConnexionActivity ──► InscriptionActivity (créer / rejoindre une entreprise)
        │
        ▼
 AccueilActivity ──► NouveauSignalementActivity ──► ListeIncidentsActivity ──► DetailIncidentActivity
        │                                                    ▲
        ├──► TableauBordActivity ─── (clic sur une zone) ────┘
        ├──► NotificationsActivity ──► DetailIncidentActivity
        └──► ProfilActivity ──► AdminActivity (équipe, zones, codes)
```

Les **listes** (incidents, membres, notifications) utilisent un `RecyclerView` et un « adapter »
(dossier `adapters/`) qui transforme chaque donnée en carte à l'écran.

### Étape 7 — L'IA (dossier `ia/`, classe `AIService`)
Elle intervient à 3 endroits : voir [section 6](#6-lintelligence-artificielle--ses-3-décisions-vérifiées).

### Étape 8 — Les notifications
- **Dans l'application** : quand un incident est créé ou change de statut, l'appli écrit un
  document dans `notifications/{personne}/items`. La cloche l'affiche aussitôt, en temps réel.
- **Application fermée** : l'appli appelle le **Cloudflare Worker** (`worker/src/index.ts`,
  `config/WorkerConfig.java`). Le Worker vérifie qui appelle, cherche les destinataires et envoie
  la notification push avec FCM. La clé secrète reste dans le Worker, jamais dans l'APK.
- **Rappels d'échéance** : `utils/RappelWorker.java` vérifie une fois par jour, sur le téléphone du
  responsable, les actions en retard.

### Étape 9 — Le tableau de bord
L'appli lit les incidents de la période choisie et calcule elle-même :
- le temps moyen de résolution ;
- le pourcentage d'incidents résolus ;
- le nombre d'incidents ouverts et critiques ;
- la répartition par zone et par gravité.

Ces chiffres sont gardés en mémoire 5 minutes pour économiser le quota gratuit.

### Étape 10 — La version finale signée
- `proguard-rules.pro` : R8 réduit et protège le code. La règle `-keep` sur `models` est
  **indispensable** : sans elle, R8 renomme les champs et Firestore refuse d'enregistrer.
- Clé de signature `safework-release.jks` et mots de passe dans `keystore.properties`. Ces deux
  fichiers sont **hors de Git**, avec une copie dans `Bureau\SafeWork\SAUVEGARDE_IMPORTANTE`.
- Résultat : `SafeWork-final.apk`, à installer directement sur un téléphone, sans le Play Store.

### Étape 11 — Les tests
Voir [section 8](#8-les-tests--ce-qui-est-vérifié-et-comment-le-refaire).

---

## 4. Le voyage d'un signalement, de la photo à la résolution

Exemple réel, testé le 29/11/2026 : la photo d'une gerbe d'étincelles.

| # | Qui | Ce qui se passe | Où, dans le code |
|---|---|---|---|
| 1 | Ouvrier | Appuie sur « SIGNALER UN DANGER » et choisit la photo. | `AccueilActivity` → `NouveauSignalementActivity` |
| 2 | Téléphone | La photo est réduite à 1024 px, sans les données de position cachées (EXIF). | `ImageUtils` |
| 3 | ML Kit | Reconnaît des objets sur la photo et propose un type, sans internet. | `AIService.analyserPhotoLocale` |
| 4 | Gemini | Propose : AUTRE, FAIBLE, « Un travailleur utilise une meuleuse… ». | `AIService.analyserPhoto` |
| 5 | Ouvrier | **N'est pas d'accord** et corrige en INCENDIE, MOYENNE, puis envoie. | Les champs restent modifiables. |
| 6 | Firestore | Enregistre l'incident (statut OUVERT), la photo à part, et la réponse de l'IA dans `analyseIA`. | `FirebaseConfig.ajouterIncident` |
| 7 | Responsable | Reçoit la notification : la cloche passe à 3 non lues. | `notifications/…` + Worker |
| 8 | Gemini | Dans le détail, propose 3 actions : écrans pare-étincelles, dégager les matériaux inflammables sur 10 m avec un extincteur proche, permis de feu. | `AIService.suggererAction` |
| 9 | Responsable | Assigne l'action à un membre avec une échéance : le statut passe à « En traitement » et l'historique est écrit. | `DetailIncidentActivity`, `FirebaseConfig.enregistrerAction` |
| 10 | Responsable | Ajoute la photo de preuve (appareil photo ou galerie) et marque l'incident comme résolu : le statut passe à « Résolu » et la durée de résolution est calculée. | `FirebaseConfig.ajouterPreuve`, `cloturer` |
| 11 | Plus tard | La correction de l'étape 5 sert d'exemple : refaite, l'analyse de la même photo donne INCENDIE, MOYENNE. | `AIService.correctionsDepuis` |

### Exemple réel complet : de la photo du danger à la photo de la correction

Testé de bout en bout le 29/11/2026 dans l'application, sur le vrai Firebase, avec de vraies photos.

**Le danger.** Marc (Ouvrier) photographie un soudeur qui travaille **sans masque de soudure ni
gants**. L'IA propose « EPI manquant, Élevée » et une description, puis Marc envoie le signalement.

**La décision.** Chef Test (Responsable) ouvre l'incident. Gemini propose 3 actions correctives.
Le Responsable appuie sur « Utiliser cette suggestion », assigne l'action à Marc avec une échéance au
30/11/2026, puis enregistre. L'incident passe à **« En traitement »**.

| ① Action remplie avec la suggestion de l'IA | ② Statut « En traitement » |
|---|---|
| ![](captures/guide/exemple_2_action.jpg) | ![](captures/guide/exemple_3_en_traitement.jpg) |

**La correction et sa preuve.** Une fois le soudeur équipé, le Responsable ajoute la **photo de
preuve** : le soudeur porte un masque de soudure intégral, des gants et une veste de protection.
L'action passe à « Terminée ». Il marque ensuite l'incident comme résolu, avec le commentaire « Masque de soudure, gants et
veste fournis au soudeur ».

| ③ Photo de preuve de la correction | ④ Incident résolu (bandeau vert) | ⑤ Historique complet |
|---|---|---|
| ![](captures/guide/exemple_4_preuve.jpg) | ![](captures/guide/exemple_5_clos.jpg) | ![](captures/guide/exemple_6_historique.jpg) |

**Avant / après :**

| Avant : le danger signalé | Après : la preuve de la correction |
|---|---|
| ![](captures/eval-ia/P14.jpg) | ![](captures/guide/exemple_4_preuve.jpg) |

**Ce que la base de données a enregistré** (vérifié dans la console Firebase) :

| Où | Ce qu'on y lit |
|---|---|
| `incidents/{id}` | `statut` = CLOS, `dateCloture`, `dureeResolutionMinutes` = 295, `responsableId`, `echeanceAction` ; `analyseIA` garde la proposition de départ de l'IA. |
| `incidents/{id}/actions/principale` | Texte de l'action (suggestion de l'IA), `assigneNom` = Marc Ouvrier, `echeance`, `statut` = TERMINEE, `dateRealisation`, `preuvePhotoId` (lien vers la photo de preuve). |
| `incidents/{id}/historique` | 3 étapes : Ouvert (Marc), En traitement (Chef Test), Résolu (Chef Test, avec le commentaire). |
| `photos/{preuvePhotoId}` | La photo de preuve, lisible seulement par les membres de l'entreprise. |
| `notifications/{Marc}/items` | 3 notifications pour Marc : « Action corrective assignée », « En traitement », « Résolu : le danger a été traité ». |

![L'action corrective dans la console Firestore](captures/guide/exemple_7_base_action.jpg)

> **Photo de preuve : appareil photo OU galerie.** Au départ, la preuve ne pouvait être prise
> qu'avec l'appareil photo. On peut maintenant aussi la **choisir dans la galerie**. C'est utile sur
> le terrain : l'ouvrier qui a fait la correction prend la photo, et le responsable l'ajoute ensuite.
> Pour ce test, c'est la méthode utilisée, car l'appareil photo de l'émulateur ne filme qu'un décor
> de synthèse.
>
> *Les heures affichées par l'émulateur sont en heure UTC (une heure de moins qu'en France). Les
> dates enregistrées dans la base sont justes.*
>
> *Photo de preuve : « Shielded Metal Arc Welding », Wikimedia Commons, CC BY-SA 4.0.*

---

## 5. La base de données : ce qu'elle contient et comment la voir

### Organisation (Firestore = des « collections » qui contiennent des « documents »)

```
entreprises/{idEntreprise}          nom, secteur, plan, résumé IA
    zones/{idZone}                  « Atelier A »…
    incidents/{idIncident}          type, gravité, description, statut, analyseIA, suggestionIA…
        historique/{statut}         qui a changé le statut, et quand
        actions/principale          action corrective, assigné, échéance, preuve
    photos/{idPhoto}                la photo en Base64 (lisible seulement par l'entreprise)
utilisateurs/{uid}                  nom, e-mail, rôle, entreprise, actif
    tokens/{jeton}                  téléphones qui reçoivent les notifications
invitations/{code}                  codes pour rejoindre une entreprise
notifications/{uid}/items/{id}      notifications de chaque personne
```

### Voir la base, étape par étape
1. Sur ton PC, ouvre **https://console.firebase.google.com** et connecte-toi avec le compte Google
   du projet.
2. Clique sur le projet **SafeWork** (`safework-2500e`).
3. Dans le menu de gauche, ouvre **Firestore**, puis l'onglet **Data**.
4. Clique successivement sur `entreprises`, puis sur l'entreprise (« Chantier Test »), puis sur
   `incidents`, puis sur un incident.
5. À droite s'affichent tous ses champs. Les plus intéressants à montrer :
   - `analyseIA` : la proposition brute de Gemini ;
   - `type` et `gravite` : le choix final de l'humain ;
   - `valideParUtilisateur` : `true` = un humain a vérifié ;
   - `suggestionIA` : les actions correctives proposées par Gemini ;
   - `statut` : OUVERT, EN_TRAITEMENT ou CLOS.

La console se met à jour **en temps réel** : envoie un signalement depuis le téléphone, il apparaît
aussitôt.

![Un incident dans la console Firestore](captures/guide/firestore_incident.jpg)

*Sur cette capture, `analyseIA` contient « AUTRE / FAIBLE » (proposition de l'IA), alors que les
champs `type` et `gravite` valent INCENDIE / MOYENNE (correction de l'ouvrier).*

Les comptes, eux, se voient dans le menu **Authentication**.

> ⚠️ Dans la console, tu peux modifier ou supprimer des données à la main. Les règles de sécurité
> ne s'appliquent pas à la console : fais attention.

---

## 6. L'intelligence artificielle : ses 3 décisions, vérifiées

Principe : **l'IA propose, l'humain valide.** L'IA ne décide jamais seule et ne bloque jamais
l'envoi.

### Décision 1 — Analyser la photo d'un signalement
- **Entrée** : la photo réduite et les objets vus par ML Kit.
- **Sortie** : type, gravité, description et confiance, en JSON, qui pré-remplissent le formulaire.
- **Précision** : la consigne donne une échelle de gravité, 10 exemples de référence et les
  5 dernières corrections de l'équipe.
- **Vérification** : 16 vraies photos testées, **15 bonnes réponses, 1 discutable** (détail dans
  [04_EVAL_IA.md](04_EVAL_IA.md)).
- **Apprentissage vérifié en vrai** :
  - avant correction, la photo des étincelles donnait AUTRE / FAIBLE ;
  - l'ouvrier a corrigé en INCENDIE / MOYENNE ;
  - à la nouvelle analyse, l'IA a répondu INCENDIE / MOYENNE.

| Correction par l'ouvrier | L'IA a appris (nouvelle analyse) |
|---|---|
| ![](captures/guide/ia_correction_humaine.jpg) | ![](captures/guide/ia_apprentissage_correction.jpg) |

### Décision 2 — Proposer des actions correctives (écran Détail, Responsable)
- **Entrée** : type, gravité, zone, description et photo de l'incident.
- **Sortie** : 1 à 3 actions courtes, que le Responsable peut copier avec « Utiliser cette
  suggestion ».
- **Économie** : la suggestion est enregistrée (`suggestionIA`). Vérifié : à la réouverture,
  **0 nouvel appel** à Gemini. « Régénérer » est limité à 3 fois par incident.
- **Vérification sur 3 vrais incidents** :

| Incident | Actions proposées par l'IA | Verdict |
|---|---|---|
| Étincelles de meulage | écrans pare-étincelles ; dégager les matériaux inflammables sur 10 m et placer un extincteur ; permis de feu | ✅ conforme aux règles des travaux par point chaud |
| Issue de secours bloquée | dégager immédiatement les palettes **et le chariot** ; garder 1,20 m libre devant la porte ; marquage « interdiction de stocker » | ✅ l'IA a bien regardé la photo (le chariot y est) |
| Soudure sans masque ni gants | arrêter le travail et équiper l'opérateur (masque certifié, gants) ; rappel des consignes et vérification des EPI ; écrans de protection et affichage | ✅ |

![Suggestion d'actions, incident « étincelles »](captures/guide/ia_actions_incendie.jpg)

### Décision 3 — Résumer le tableau de bord
- **Entrée** : **seulement des chiffres**, sans nom ni photo. Exemple réellement envoyé :
  `4 incidents, 3 ouverts, 0 critiques non clos, 25 % résolus, temps moyen de résolution 5 min,
  incidents par zone {Atelier A=4}`.
- **Réponse** : « L'Atelier A a enregistré un total de 4 incidents, dont 25 % ont été résolus en un
  temps moyen de 5 minutes, ne laissant aucun cas critique ouvert. Actuellement, 3 incidents restent
  ouverts… »
- **Vérification** : chaque chiffre correspond à la base, sans aucune invention ✅.
- **Bug trouvé pendant ce test, et corrigé** : le résumé était gardé 24 h, même après l'arrivée de
  nouveaux incidents. Il affichait encore « L'unique incident… » alors qu'il y en avait 4.
  Maintenant, le résumé enregistré n'est montré que si **aucun incident n'a été créé ou modifié
  depuis**, et seulement pour la période « Toutes les dates ». Ce cas est couvert par 4 tests
  unitaires.

![Résumé IA du tableau de bord](captures/guide/ia_resume_tableau_bord.jpg)

### Ce qui protège le quota gratuit
- 20 analyses par jour et par téléphone.
- Cache des photos déjà analysées.
- Modèle de secours `gemini-3.8-flash`, avec son propre quota, si le premier est saturé.
- Suggestions et résumés enregistrés pour ne pas rappeler Gemini.
- Uniquement des chiffres envoyés pour le résumé.

---

## 7. La sécurité

| Risque | Protection |
|---|---|
| Un ouvrier se donne le rôle Admin | Le rôle vient du **code d'invitation**. Ensuite, seul un Admin peut changer un rôle : les règles le vérifient. |
| Une entreprise lit les données d'une autre | Chaque règle vérifie que `entrepriseId` de la personne = entreprise du document. |
| Un ouvrier marque un incident comme résolu | Seuls Responsable et Admin changent le statut, et uniquement dans l'ordre OUVERT → EN_TRAITEMENT → CLOS. |
| Résolution sans preuve | Refusée par les règles : il faut une action terminée avec une photo de preuve, et la durée de résolution. |
| Clé secrète volée dans l'APK | Il n'y en a aucune : Gemini passe par Firebase AI Logic, et la clé FCM est dans les secrets du Worker. |
| Fichiers secrets publiés sur GitHub | `google-services.json`, le `.jks` et `keystore.properties` sont dans `.gitignore`. |
| Photo qui révèle la position | Les données EXIF sont supprimées ; la position est enregistrée à part, uniquement si l'utilisateur l'autorise. |

---

## 8. Les tests : ce qui est vérifié et comment le refaire

| Type de test | Quoi | Résultat (29/11/2026) | Commande |
|---|---|---|---|
| Tests unitaires Java | Correspondance ML Kit → type, lecture du JSON de Gemini, corrections de l'équipe, modèle de secours, validité du résumé en cache, constantes et modèles | **23 / 23** ✅ | `./gradlew testDebugUnitTest` |
| Tests des règles de sécurité | Qui peut lire et écrire quoi, sur l'émulateur Firestore local | **37 / 37** ✅ | `cd tests-regles` puis `npm test` |
| Lint (qualité du code Android) | Erreurs Android courantes | 0 erreur | `./gradlew lintDebug` |
| Parcours A à E sur l'APK signé | Ouvrier, Responsable, résolution, pilotage, SaaS | ✅ (voir `03_TESTS_V2.md`) | à la main |
| IA sur 16 vraies photos | Type, gravité, description | 15 ✅, 1 discutable | voir `04_EVAL_IA.md` |
| Décisions de l'IA en vrai | Actions correctives (3 incidents), résumé, apprentissage par correction, cache | ✅ ; 1 bug trouvé et corrigé | ci-dessus |

**Pour voir ce que répond l'IA** pendant un test, branche le téléphone et lance sur le PC :
```
adb logcat -s AIService
```
On y lit le modèle utilisé, le temps de réponse et la réponse brute de Gemini.

---

## 9. Lancer l'application

| Où | Comment |
|---|---|
| Émulateur, avec le vrai Firebase | Android Studio → Device Manager → ▶ Pixel 7, puis bouton ▶ Run. Les 16 photos de test sont dans la galerie (album « SafeWork-Tests »). |
| Vrai téléphone | Copier `Bureau\SafeWork\SafeWork-final.apk` sur le téléphone, l'ouvrir et autoriser « installer des applis inconnues ». |
| Sans compte Firebase (démo locale) | `cd tests-regles` puis `npm run demo`, et lancer l'appli en debug avec `safework.useEmulators=true` (voir le README). |

Comptes de test du vrai Firebase : `chef.test@example.com` (Admin) et `ouvrier.test@example.com`.
Le mot de passe est dans `Bureau\SafeWork\SAUVEGARDE_IMPORTANTE\comptes-test.txt`.

---

## 10. Petit glossaire

| Mot | Explication simple |
|---|---|
| **Activity** | Un écran de l'application. |
| **Intent** | Le « message » qui ouvre un autre écran et peut lui transmettre une information. |
| **Layout (XML)** | Le plan de l'écran : où sont les boutons, les textes, les images. |
| **RecyclerView / Adapter** | Une liste qui défile, et la classe qui transforme chaque donnée en ligne à l'écran. |
| **Firestore** | La base de données en ligne de Google, organisée en collections et documents. |
| **Temps réel** | L'écran se met à jour seul quand la base change (`addSnapshotListener`). |
| **Règles Firestore** | Le « vigile » de la base : il accepte ou refuse chaque lecture et chaque écriture. |
| **Plan Spark** | L'offre gratuite de Firebase, sans carte bancaire. |
| **Base64** | Une façon d'écrire une image sous forme de texte, pour la ranger dans Firestore. |
| **ML Kit** | IA de Google qui tourne sur le téléphone, sans internet. |
| **Gemini** | IA générative de Google qui comprend une image et rédige du texte. |
| **Firebase AI Logic** | Le passage sécurisé entre l'appli et Gemini, sans clé secrète dans l'APK. |
| **Few-shot (exemples de référence)** | Donner à l'IA quelques exemples résolus pour qu'elle réponde de la même manière. |
| **Quota** | Le nombre d'utilisations gratuites autorisées par jour ou par minute. |
| **Cloudflare Worker** | Un mini-serveur gratuit dans le cloud, ici pour envoyer les notifications push. |
| **FCM** | Firebase Cloud Messaging : le service qui fait sonner le téléphone. |
| **APK signé** | Le fichier d'installation de l'application, « signé » avec notre clé pour prouver qu'il vient de nous. |
| **R8 / ProGuard** | L'outil qui réduit et protège le code de la version finale. |
| **EPI** | Équipement de protection individuelle : casque, gants, lunettes, masque… |
