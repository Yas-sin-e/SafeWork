# Guide de soutenance — SafeWork V2 (de la création aux tests)

*Binôme : Yassine Aounallah et Yassine Laribi — Mini-projet Développement mobile Android*

Ce guide explique **toute** l'application, dossier par dossier et fichier par fichier. Pour chaque
fichier, il montre **un vrai morceau du code** (copié du projet), **ce que j'utilise** et **comment je l'ai
fait**. Il se termine par le scénario de démonstration et les questions probables du professeur.

Abréviations utilisées dans ce document :

- **J** = `app/src/main/java/com/safework/app/`
- **R** = `app/src/main/res/`
- **RÈGLES** = `firestore.rules` (sécurité de la base)
- **W** = `worker/src/index.ts` (mini-serveur des notifications)

Dans les extraits de code, `// …` signifie que des lignes ont été retirées pour garder l'essentiel.

---

## Sommaire

1. [Vue d'ensemble : qui appelle qui ?](#1-vue-densemble--qui-appelle-qui-)
2. [Les outils choisis (tous gratuits)](#2-les-outils-choisis-tous-gratuits)
3. [Les fichiers, dossier par dossier, avec le code](#3-les-fichiers-dossier-par-dossier-avec-le-code)
4. [Scénario d'exécution pour la soutenance](#4-scénario-dexécution-pour-la-soutenance)
5. [La base de données : ce qu'elle contient et comment la voir](#5-la-base-de-données--ce-quelle-contient-et-comment-la-voir)
6. [L'intelligence artificielle : ses 3 décisions, vérifiées](#6-lintelligence-artificielle--ses-3-décisions-vérifiées)
7. [La sécurité](#7-la-sécurité)
8. [Les tests : ce qui est vérifié et comment le refaire](#8-les-tests--ce-qui-est-vérifié-et-comment-le-refaire)
9. [Lancer l'application](#9-lancer-lapplication)
10. [Questions probables et réponses courtes](#10-questions-probables-et-réponses-courtes)
11. [Petit glossaire](#11-petit-glossaire)

---

## 1. Vue d'ensemble : qui appelle qui ?

```
            ┌──────────────┐   Intent    ┌──────────────┐
  Écran  →  │  activities/ │ ──────────▶ │  activities/ │   (une Activity ouvre la suivante)
            └──────┬───────┘             └──────────────┘
                   │ utilise
     ┌─────────────┼────────────────┬───────────────┬──────────────┐
     ▼             ▼                ▼               ▼              ▼
 adapters/   config/FirebaseConfig  ia/AIService   utils/      config/WorkerConfig
 (listes)    (TOUT Firebase)        (ML Kit +      (outils)    (appel du Worker)
     │             │                 Gemini)                         │
     ▼             ▼                    │                            ▼
  models/  ◀── Firestore + Auth ◀───────┘                  Cloudflare Worker (W)
 (données)    (règles = RÈGLES)                                  │ FCM
                   ▲                                             ▼
                   └──── config/NotificationService ◀──── notification push
```

**Règle à retenir** :
1. Une **Activity** affiche un écran, c'est-à-dire un layout XML de **R**.
2. Elle demande les données à **une seule classe** : `config/FirebaseConfig`.
3. `FirebaseConfig` parle à Firebase et renvoie la réponse par un `Resultat` :
   `succes(valeur)` ou `echec(message en français)`.
4. Les documents Firestore deviennent des objets Java de `models/`.
5. Les listes sont affichées par un **Adapter** (`adapters/`) dans une `RecyclerView`.
6. La base refuse elle-même tout ce qui est interdit, grâce aux **RÈGLES**.

Il n'y a ni ViewModel, ni Repository, ni LiveData : c'est une consigne du professeur
(`docs/PROMPT_2_V2.md`), pour un code plus simple à suivre.

---

## 2. Les outils choisis (tous gratuits)

Contrainte n°1 du projet : **zéro euro, aucune carte bancaire**.

| Besoin | Outil | Pourquoi celui-là |
|---|---|---|
| Écrire l'application | **Android Studio**, **Java 17**, Gradle en Kotlin DSL | Imposé par le sujet ; Java colle au diagramme de classes. |
| Interface | Vues **XML** + **Material 3** + **ViewBinding** | Composants modernes ; ViewBinding évite les `findViewById`. |
| Comptes | **Firebase Authentication** (e-mail + mot de passe) | Gratuit, sécurisé, réinitialisation du mot de passe incluse. |
| Base de données | **Cloud Firestore** (plan **Spark** gratuit) | Temps réel, mode hors-ligne, règles de sécurité. |
| Photos | **Base64 dans Firestore** (≤ 200 Ko) | Cloud Storage demande le plan payant Blaze. |
| Notifications push | **Cloudflare Worker** gratuit + **FCM** | Les Cloud Functions de Firebase sont payantes. |
| IA sur le téléphone | **ML Kit Image Labeling** | Gratuit, hors-ligne. |
| IA « qui comprend » | **Gemini** via **Firebase AI Logic** | Niveau gratuit, aucune clé secrète dans l'APK. |
| GPS | **Fused Location Provider** (`play-services-location`) | Position précise, permission « pendant l'utilisation ». |
| Graphiques | **MPAndroidChart** 3.1.0 | Barres et donut du tableau de bord. |
| Tâche quotidienne | **WorkManager** | Rappel des actions en retard, même appli fermée. |

---

## 3. Les fichiers, dossier par dossier, avec le code

### 3.1 Racine du code (J)

| Fichier | Contenu | Relations |
|---|---|---|
| `SafeWorkApp.java` | S'exécute **avant** tous les écrans : thème, Firebase, canaux de notification, rappel quotidien. | Déclaré dans `AndroidManifest.xml` (`android:name=".SafeWorkApp"`). Appelle `UiUtils`, `FirebaseConfig`, `NotificationService`, `RappelWorker`. |

**Comment je l'ai fait** — J `SafeWorkApp.java` :
```java
public class SafeWorkApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        UiUtils.appliquerTheme(this);              // thème clair ou sombre choisi dans le profil
        FirebaseConfig.initialiser(this);          // Firebase (vrai projet ou émulateur local)
        NotificationService.creerCanaux(this);     // 3 canaux de notification (Android 8+)
        // Une fois par jour : rappel des actions correctives en retard (responsables)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("rappel_echeances",
                ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(RappelWorker.class, 1, TimeUnit.DAYS).build());
    }
}
```
**J'utilise** : la classe `Application` d'Android, et `WorkManager` avec `PeriodicWorkRequest` pour
une tâche répétée chaque jour.

---

### 3.2 `activities/` — les 10 écrans

| Fichier | Contenu | Layout (R) | Relations |
|---|---|---|---|
| `ConnexionActivity` | **Lanceur.** Splash, présentation en 3 messages au 1ᵉʳ lancement, connexion, mot de passe oublié, connexion automatique. | `activity_connexion` | `FirebaseConfig.connexion()`, `chargerProfil()`. Ouvre `AccueilActivity`, `InscriptionActivity`, ou `DetailIncidentActivity` (depuis une notification). |
| `InscriptionActivity` | 2 sections : créer le compte, puis **rejoindre** une entreprise avec un code **ou créer** son entreprise. | `activity_inscription` | `FirebaseConfig.inscription()`, `rejoindreEntreprise()`, `creerEntreprise()`. Ouvre `AccueilActivity`. |
| `AccueilActivity` | « Bonjour, prénom », gros bouton SIGNALER, raccourcis (`GridView`), carte « Vue Responsable » en temps réel, cloche avec badge. | `activity_accueil` (+ `view_entete`, `view_kpi_mini`) | `RaccourciAdapter`, `FirebaseConfig.ecouterNonLues()`, `ecouterIncidentsNonClos()`. Ouvre presque tous les écrans. |
| `NouveauSignalementActivity` | Photo (appareil photo ou galerie), **analyse IA**, `Spinner` type / gravité / zone, dictée vocale, GPS + adresse, envoi (même hors-ligne). | `activity_nouveau_signalement` | `ImageUtils`, `AIService`, `FirebaseConfig.ajouterIncident()`. Ouvre `ListeIncidentsActivity`. |
| `ListeIncidentsActivity` | Liste **temps réel**, recherche, 6 `Spinner` (filtres et tri), « mes signalements », pagination par 20. | `activity_liste_incidents` | `IncidentAdapter`, `FirebaseConfig.ecouterIncidents()`. Ouvre `DetailIncidentActivity` avec `incidentId`. |
| `DetailIncidentActivity` | Photo (agrandie au toucher), stepper, infos, **suggestion IA**, historique, action corrective (assigné, échéance, preuve), clôture. | `activity_detail_incident` (+ `view_stepper`, `view_info`) | Reçoit `incidentId`. `FirebaseConfig` (écoutes, `enregistrerAction`, `ajouterPreuve`, `cloturer`), `AIService.suggererAction()`. |
| `TableauBordActivity` | Indicateurs (KPI), barres par zone, donut par gravité, évolution, période, **résumé IA**, lien vers la liste filtrée. | `activity_tableau_bord` (+ `view_kpi`) | `FirebaseConfig.chargerIncidentsDepuis()`, MPAndroidChart, `AIService.resumerStatistiques()`. Ouvre `ListeIncidentsActivity` avec `zoneId`. |
| `NotificationsActivity` | Notifications en temps réel, non lues en gras, « Tout marquer comme lu ». | `activity_notifications` | `NotificationAdapter`, `FirebaseConfig.ecouterNotifications()`. Ouvre `DetailIncidentActivity`. |
| `ProfilActivity` | Infos, thème clair/sombre, notifications on/off, confidentialité, CGU, version, déconnexion, suppression du compte. | `activity_profil` | `FirebaseConfig.deconnexion()`, `supprimerCompte()`. Ouvre `AdminActivity` (admin) ou `ConnexionActivity`. |
| `AdminActivity` | Crée et partage un code d'invitation, gère les membres (rôle, actif) et les zones. | `activity_admin` | `MembreAdapter`, `FirebaseConfig.creerInvitation()`, `modifierMembre()`, `ajouterZone()`. |

**Le même squelette dans chaque Activity** (exemple J `activities/AccueilActivity.java`) :
```java
@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (!UiUtils.verifierSession(this)) return;          // profil perdu ? retour à la connexion
    EdgeToEdge.enable(this);                             // plein écran (obligatoire Android 15+)
    vue = ActivityAccueilBinding.inflate(getLayoutInflater());   // ViewBinding du layout
    setContentView(vue.getRoot());
    UiUtils.appliquerMarges(vue.racine);                 // pas de texte sous la barre d'état
    // … boutons :
    vue.btnSignaler.setOnClickListener(v -> startActivity(new Intent(this, NouveauSignalementActivity.class)));
}

/** Les écouteurs temps réel ne tournent que quand l'écran est visible (économie de lectures). */
@Override
protected void onStart() {
    super.onStart();
    ecouteCloche = FirebaseConfig.ecouterNonLues(new FirebaseConfig.Resultat<Integer>() {
        @Override public void succes(Integer n) { afficherBadge(n); }
        @Override public void echec(String message) { }
    });
}

@Override
protected void onStop() {
    super.onStop();
    if (ecouteCloche != null) ecouteCloche.remove();     // on arrête d'écouter : pas de fuite mémoire
}
```
**J'utilise** :
- le cycle de vie : `onCreate` construit l'écran, `onStart`/`onStop` ouvrent et ferment les écoutes ;
- **ViewBinding** : `ActivityAccueilBinding` est généré à partir de `activity_accueil.xml` ;
- `Intent` pour ouvrir un autre écran ;
- `ListenerRegistration.remove()` pour arrêter le temps réel.

#### `ConnexionActivity` — connexion et connexion automatique
```java
SplashScreen.installSplashScreen(this).setKeepOnScreenCondition(() -> verificationEnCours);
// …
// Connexion automatique : la session Firebase est gardée sur le téléphone
if (FirebaseConfig.uid() != null) {
    ouvrirApplication();
} else {
    verificationEnCours = false;
    if (UiUtils.premierLancement(this)) afficherIntro();
}

private void seConnecter() {
    String email = UiUtils.texte(vue.saisieEmail.getText());
    String motDePasse = UiUtils.texte(vue.saisieMotDePasse.getText());
    vue.champEmail.setError(Patterns.EMAIL_ADDRESS.matcher(email).matches() ? null : getString(R.string.erreur_email_invalide));
    // …
    FirebaseConfig.connexion(email, motDePasse, new FirebaseConfig.Resultat<Void>() {
        @Override public void succes(Void v) { ouvrirApplication(); }
        @Override public void echec(String message) { chargement(false); UiUtils.message(ConnexionActivity.this, message); }
    });
}
```
Ouverture depuis une notification : on empile l'accueil **puis** le détail, pour que « Retour »
ramène à l'accueil.
```java
startActivities(new Intent[]{accueil, new Intent(ConnexionActivity.this, DetailIncidentActivity.class)
        .putExtra(Constantes.EXTRA_INCIDENT_ID, incidentId)});
```
**J'utilise** :
- l'API **SplashScreen** d'AndroidX ;
- `Patterns.EMAIL_ADDRESS` pour vérifier l'e-mail ;
- `TextInputLayout.setError()` pour afficher l'erreur sous le champ ;
- `startActivities()` pour ouvrir deux écrans d'un coup.

#### `InscriptionActivity` — créer le compte, puis l'entreprise
```java
vue.champMotDePasse.setError(mdp.length() < 6 ? getString(R.string.erreur_mdp_court) : null);
vue.champConfirmation.setError(mdp.equals(confirmation) ? null : getString(R.string.erreur_mdp_different));
// …
FirebaseConfig.inscription(nom, email, mdp, new FirebaseConfig.Resultat<Void>() {
    @Override public void succes(Void v) { chargement(false); afficherSectionEntreprise(); }
    // …
});

/** Section 2a : rejoindre avec un code d'invitation. */
private void rejoindre() {
    String code = UiUtils.texte(vue.saisieCode.getText());
    vue.champCode.setError(code.length() < 8 ? getString(R.string.erreur_code_invalide) : null);
    if (vue.champCode.getError() != null) return;
    FirebaseConfig.rejoindreEntreprise(code, finEtape());
}
```
Après l'inscription, on vide la pile des écrans pour qu'un retour ne revienne pas à l'inscription :
```java
startActivity(new Intent(InscriptionActivity.this, AccueilActivity.class)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
```
**J'utilise** : 2 sections dans un même layout, affichées tour à tour avec
`setVisibility(View.GONE / VISIBLE)`, plutôt que 2 Activities ; et les flags `CLEAR_TASK`.

#### `AccueilActivity` — raccourcis et « Vue Responsable »
```java
vue.grilleRaccourcis.setAdapter(new RaccourciAdapter(icones, titres));      // GridView
vue.grilleRaccourcis.setOnItemClickListener((parent, v, position, id) -> {
    Intent intent;
    if (position == 0) {
        intent = new Intent(this, ListeIncidentsActivity.class).putExtra(Constantes.EXTRA_MES_SIGNALEMENTS, true);
    } // …
    startActivity(intent);
});

/** Compte les incidents ouverts, critiques et en retard (calcul sur la liste reçue en temps réel). */
private void afficherVueResponsable(List<Incident> nonClos) {
    int ouverts = 0, critiques = 0, enRetard = 0;
    Date maintenant = new Date();
    for (Incident i : nonClos) {
        if (Constantes.STATUT_OUVERT.equals(i.statut)) ouverts++;
        if ("CRITIQUE".equals(i.gravite)) critiques++;
        if (i.estEnRetard(maintenant)) enRetard++;
    }
    vue.kpiOuverts.valeur.setText(String.valueOf(ouverts));
    // …
}
```
La carte n'est visible que pour un Responsable ou un Admin :
```java
vue.carteResponsable.setVisibility(moi.estGestionnaire() ? View.VISIBLE : View.GONE);
```
**J'utilise** :
- un `GridView` avec un `BaseAdapter` (`RaccourciAdapter`) ;
- un écouteur temps réel sur les incidents non clos ;
- une demande de la permission `POST_NOTIFICATIONS` (Android 13+), expliquée avant d'être affichée.

#### `NouveauSignalementActivity` — photo, IA, GPS, dictée, envoi
Les écrans système (appareil photo, galerie, dictée, permission) renvoient leur résultat ici :
```java
private final ActivityResultLauncher<Uri> appareilPhoto =
        registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> { if (ok) photoChoisie(uriPhoto); });

private final ActivityResultLauncher<PickVisualMediaRequest> galerie =
        registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> { if (uri != null) photoChoisie(uri); });
```
Photo reçue : affichage, puis ML Kit (immédiat), puis Gemini :
```java
private void photoChoisie(Uri uri) {
    photo = ImageUtils.charger(this, uri, ImageUtils.TAILLE_PHOTO);   // réduite et remise à l'endroit
    geminiDejaAppele = false;                                          // nouvelle photo = nouvelle analyse
    vue.apercu.setImageBitmap(photo);
    etatIA(true, getString(R.string.signalement_analyse_en_cours));
    ia.analyserPhotoLocale(photo, new FirebaseConfig.Resultat<List<String>>() {
        @Override public void succes(List<String> etiquettes) {
            etiquettesIA = etiquettes;
            String type = AIService.typeDepuisEtiquettes(etiquettes);  // 1ʳᵉ proposition (ML Kit)
            if (!"AUTRE".equals(type)) vue.spinnerType.setSelection(Constantes.position(Constantes.TYPES, type));
            if (!geminiDejaAppele) analyserAvecGemini(false);         // puis Gemini
        }
        // …
    });
}
```
Gemini pré-remplit les champs. Sous 0,5 de confiance, la gravité est seulement suggérée, et un texte
tapé par l'utilisateur n'est jamais écrasé :
```java
if (s.type != null) vue.spinnerType.setSelection(Constantes.position(Constantes.TYPES, s.type));
if (s.gravite != null && s.confiance >= 0.5) {
    vue.spinnerGravite.setSelection(Constantes.position(Constantes.GRAVITES, s.gravite));
} else if (s.gravite != null) {
    vue.graviteSuggeree.setText(getString(R.string.signalement_ia_gravite_suggeree, /* libellé */ …));
    vue.graviteSuggeree.setVisibility(View.VISIBLE);
}
String actuelle = UiUtils.texte(vue.saisieDescription.getText());
if (!s.description.isEmpty() && (actuelle.isEmpty() || actuelle.equals(derniereDescriptionIA))) {
    vue.saisieDescription.setText(s.description);
    derniereDescriptionIA = s.description;
}
```
GPS : on explique d'abord, puis on demande la permission, puis on lit la position et l'adresse :
```java
LocationServices.getFusedLocationProviderClient(this)
        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnSuccessListener(position -> {
            latitude = position.getLatitude();
            longitude = position.getLongitude();
            chercherAdresse();          // Geocoder : coordonnées → adresse lisible (dans un Thread)
        });
```
Dictée vocale et carte, avec des **Intent implicites** (Android choisit l'application) :
```java
Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR");
dictee.launch(i);
// …
Uri geo = Uri.parse("geo:" + latitude + "," + longitude + "?q=" + latitude + "," + longitude);
startActivity(new Intent(Intent.ACTION_VIEW, geo));
```
Envoi. L'IA ne bloque jamais l'envoi, et le signalement fonctionne même hors-ligne :
```java
Incident incident = new Incident();
incident.type = Constantes.TYPES[vue.spinnerType.getSelectedItemPosition()];
incident.gravite = Constantes.GRAVITES[vue.spinnerGravite.getSelectedItemPosition()];
incident.description = description;
incident.labelsIA = etiquettesIA;
incident.analyseIA = reponseIA;                 // proposition brute de Gemini (traçabilité)
incident.valideParUtilisateur = true;           // l'humain a vu et confirmé
String photoBase64 = null;
if (photo != null) {                            // la photo est facultative
    photoBase64 = ImageUtils.versBase64(photo);
    incident.miniatureBase64 = ImageUtils.miniatureBase64(photo);
}
FirebaseConfig.ajouterIncident(incident, photoBase64);
```
**J'utilise** :
- l'**Activity Result API** (`registerForActivityResult`) avec `TakePicture`, `PickVisualMedia`
  (sélecteur de photos) et `RequestMultiplePermissions` ;
- ML Kit et Gemini (`AIService`) ;
- `FusedLocationProviderClient` et `Geocoder` ;
- `RecognizerIntent` (dictée) ;
- `Spinner` remplis avec `R.array.*`.

#### `ListeIncidentsActivity` — liste temps réel, filtres, recherche, pages
```java
// RecyclerView = LayoutManager (liste verticale) + Adapter
adapter = new IncidentAdapter(incident -> startActivity(new Intent(this, DetailIncidentActivity.class)
        .putExtra(Constantes.EXTRA_INCIDENT_ID, incident.id)));
vue.listeIncidents.setLayoutManager(new LinearLayoutManager(this));
vue.listeIncidents.setAdapter(adapter);
// …
vue.btnPlus.setOnClickListener(v -> { limite += PAGE; ecouterIncidents(); });   // page suivante (+20)
```
Les filtres sont appliqués **dans l'application**, sur les incidents reçus. On évite ainsi de créer
des index composites Firestore :
```java
for (Incident i : tous) {
    if (mes && !FirebaseConfig.uid().equals(i.auteurId)) continue;
    if (statut > 0 && !Constantes.STATUTS[statut - 1].equals(i.statut)) continue;
    if (gravite > 0 && !Constantes.GRAVITES[gravite - 1].equals(i.gravite)) continue;
    // … type, zone, période, recherche
    resultat.add(i);
}
if (vue.tri.getSelectedItemPosition() == 1) {        // « plus graves d'abord »
    resultat.sort((a, b) -> Constantes.position(Constantes.GRAVITES, b.gravite)
            - Constantes.position(Constantes.GRAVITES, a.gravite));
}
adapter.setIncidents(resultat);
```
**J'utilise** :
- `RecyclerView` avec `LinearLayoutManager` et `IncidentAdapter` ;
- `Spinner` avec `OnItemSelectedListener` ;
- `TextWatcher` pour la recherche en direct ;
- un écouteur temps réel avec `limit(20, 40, …)` pour la pagination.

#### `DetailIncidentActivity` — détail, action corrective, preuve, clôture
On reçoit l'identifiant envoyé par l'écran précédent :
```java
incidentId = getIntent().getStringExtra(Constantes.EXTRA_INCIDENT_ID);
if (incidentId == null) { finish(); return; }
```
3 écoutes temps réel (incident, historique, action), plus les membres pour le Responsable :
```java
ecoutes.add(FirebaseConfig.ecouterIncident(incidentId, new FirebaseConfig.Resultat<Incident>() {
    @Override public void succes(Incident i) { incident = i; afficherIncident(); }
    // …
}));
```
Ce que l'on voit dépend du rôle et du statut :
```java
vue.sectionAction.setVisibility(moi.estGestionnaire() && !clos ? View.VISIBLE : View.GONE);
vue.lectureSeule.setVisibility(moi.estGestionnaire() ? View.GONE : View.VISIBLE);
vue.carteIA.setVisibility(moi.estGestionnaire() && (!clos || suggestionEnregistree) ? View.VISIBLE : View.GONE);
```
Clôture : la preuve est obligatoire, puis une boîte de confirmation s'affiche :
```java
private void confirmerCloture() {
    if (action == null || !action.permetCloture()) {
        UiUtils.message(this, R.string.detail_preuve_requise);
        return;
    }
    new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.detail_cloture_titre)
            .setView(cadre)                                     // champ « commentaire » facultatif
            .setNegativeButton(R.string.action_annuler, null)
            .setPositiveButton(R.string.action_confirmer, (d, w) ->
                    FirebaseConfig.cloturer(incident, UiUtils.texte(commentaire.getText()), /* Resultat */ …))
            .show();
}
```
**J'utilise** :
- `getIntent().getStringExtra()` ;
- plusieurs `ListenerRegistration` ;
- `MaterialAlertDialogBuilder` ;
- `DatePickerDialog` pour l'échéance ;
- un `Spinner` de membres (`Utilisateur.toString()` affiche le nom) ;
- un `Dialog` plein écran pour agrandir la photo.

#### `TableauBordActivity` — indicateurs, graphiques, résumé IA
```java
for (Incident i : incidents) {
    if (i.estClos()) {
        clos++;
        if (i.dureeResolutionMinutes != null) totalMinutes += i.dureeResolutionMinutes;
    } else {
        if (Constantes.STATUT_OUVERT.equals(i.statut)) ouverts++;
        if ("CRITIQUE".equals(i.gravite)) critiques++;
    }
    parZone.put(zone, n == null ? 1 : n + 1);
    parGravite[Constantes.position(Constantes.GRAVITES, i.gravite)]++;
}
double moyenne = clos == 0 ? 0 : (double) totalMinutes / clos;
int pourcentage = total == 0 ? 0 : clos * 100 / total;
// Seuls des chiffres sont envoyés à l'IA (aucun nom, aucune photo)
chiffresPourIA = total + " incidents, " + ouverts + " ouverts, " + critiques + " critiques non clos, " /* … */;
```
Donut par gravité avec MPAndroidChart, aux couleurs des gravités :
```java
parts.add(new PieEntry(parGravite[i], libelles[i]));
couleurs.add(ContextCompat.getColor(this, Constantes.couleurGravite(Constantes.GRAVITES[i])));
PieDataSet donnees = new PieDataSet(parts, "");
donnees.setColors(couleurs);
vue.graphiqueGravites.setData(new PieData(donnees));
```
Le résumé IA enregistré n'est montré que s'il est encore vrai (bug trouvé en test et corrigé) :
```java
public static boolean resumeEncoreValable(String resume, Date dateResume, Date derniereModif, int periode, long maintenant) {
    if (resume == null || dateResume == null || periode != 0) return false;
    if (maintenant - dateResume.getTime() >= JOUR) return false;          // plus de 24 h
    return derniereModif == null || !derniereModif.after(dateResume);      // aucun incident depuis
}
```
**J'utilise** :
- MPAndroidChart : `BarChart`, `PieChart`, `BarEntry`, `PieEntry` ;
- un cache de 5 min sur les incidents chargés ;
- `AIService.resumerStatistiques()`.

#### `NotificationsActivity`, `ProfilActivity`, `AdminActivity`
```java
// NotificationsActivity : toucher une notification la marque lue et ouvre l'incident
adapter = new NotificationAdapter(n -> {
    if (!n.lue) FirebaseConfig.marquerLue(n.id);
    if (n.incidentId != null) {
        startActivity(new Intent(this, DetailIncidentActivity.class).putExtra(Constantes.EXTRA_INCIDENT_ID, n.incidentId));
    }
});

// ProfilActivity : déconnexion, puis retour à la connexion en vidant la pile
vue.btnDeconnexion.setOnClickListener(v -> { FirebaseConfig.deconnexion(); retourConnexion(); });
vue.btnAdmin.setVisibility(moi.estAdmin() ? View.VISIBLE : View.GONE);

// AdminActivity : partager le code d'invitation (Intent implicite de partage)
Intent partage = new Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.admin_partage_texte, dernierCode, role));
startActivity(Intent.createChooser(partage, getString(R.string.admin_partager)));
```
**J'utilise** :
- `DividerItemDecoration` (séparateurs de la liste) ;
- `MaterialSwitch` (interrupteurs du profil et des membres) ;
- `ACTION_SEND` et `createChooser` (SMS, e-mail, WhatsApp…) ;
- une vérification du rôle à l'ouverture d'`AdminActivity` :
  `if (!FirebaseConfig.utilisateur.estAdmin()) { finish(); return; }`.

---

### 3.3 `adapters/` — les listes

Chaque Adapter de `RecyclerView` contient un **ViewHolder**, qui garde les vues d'une ligne pour les
réutiliser pendant le défilement.

| Fichier | Liste affichée | Layout d'une ligne (R) | Utilisé par |
|---|---|---|---|
| `IncidentAdapter` | Cartes d'incident : miniature, type, badges gravité et statut, zone, « il y a 2 h » | `item_incident` | `ListeIncidentsActivity` |
| `NotificationAdapter` | Notifications (non lues en gras) | `item_notification` | `NotificationsActivity` |
| `MembreAdapter` | Membres : `Spinner` du rôle et interrupteur `MaterialSwitch` « actif » | `item_membre` | `AdminActivity` |
| `RaccourciAdapter` | Les 4 cases de l'accueil (**`BaseAdapter`** pour un `GridView`) | `item_raccourci` | `AccueilActivity` |

**Comment je l'ai fait** — J `adapters/IncidentAdapter.java` :
```java
public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.ViewHolder> {
    public interface OnClic { void ouvrir(Incident incident); }      // ce qui se passe au toucher

    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_incident, parent, false);
        return new ViewHolder(v);                                    // créé une seule fois par ligne visible
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Incident i = incidents.get(position);                        // rempli à chaque défilement
        h.type.setText(types[Constantes.position(Constantes.TYPES, i.type)]);
        UiUtils.badgeGravite(h.gravite, i.gravite);
        UiUtils.badgeStatut(h.statut, i.statut);
        h.zoneDate.setText(/* « Atelier A · il y a 1 h » */ …);
        Bitmap mini = ImageUtils.depuisBase64(i.miniatureBase64);
        if (mini != null) h.miniature.setImageBitmap(mini); else h.miniature.setImageResource(R.drawable.ic_image);
        h.itemView.setOnClickListener(v -> onClic.ouvrir(i));
    }

    /** Garde les vues d'une carte pour ne pas les rechercher à chaque défilement. */
    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView miniature;
        final TextView type, gravite, statut, zoneDate;
        ViewHolder(View v) { super(v); miniature = v.findViewById(R.id.miniature); /* … */ }
    }
}
```
Et pour le `GridView`, J `adapters/RaccourciAdapter.java` réutilise la vue si elle existe déjà :
```java
public View getView(int position, View vue, ViewGroup parent) {
    if (vue == null) vue = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_raccourci, parent, false);
    ((ImageView) vue.findViewById(R.id.icone)).setImageResource(icones[position]);
    ((TextView) vue.findViewById(R.id.titre)).setText(titres[position]);
    return vue;
}
```
**J'utilise** :
- `RecyclerView.Adapter` + `ViewHolder` ;
- `BaseAdapter` pour le `GridView` ;
- une **interface de rappel** (`OnClic`) : l'Adapter ne sait pas ouvrir un écran, c'est l'Activity
  qui décide.

---

### 3.4 `models/` — les données (alignées sur le diagramme de classes)

| Fichier | Contenu | Document Firestore |
|---|---|---|
| `Entreprise` | Nom, secteur, plan GRATUIT, adminId, résumé IA du tableau de bord. | `entreprises/{id}` |
| `Utilisateur` | Nom, e-mail, rôle, entreprise, actif. Méthodes `prenom()`, `initiale()`, `estGestionnaire()`, `estAdmin()`. | `utilisateurs/{uid}` |
| `Zone` | Nom d'un endroit du site. `toString()` = nom, pour le `Spinner`. | `entreprises/{id}/zones/{id}` |
| `Incident` | Type, gravité, description, photo, GPS, statut, auteur, dates, `analyseIA`, `suggestionIA`… Méthodes `estClos()`, `estEnRetard()`, `dureeMinutes()`. | `…/incidents/{id}` |
| `ActionCorrective` | Description, assigné, échéance, preuve, statut. Méthode `permetCloture()`. | `…/incidents/{id}/actions/principale` |
| `HistoriqueStatut` | Ancien statut, nouveau statut, qui, quand, commentaire. | `…/incidents/{id}/historique/{statut}` |
| `Invitation` | Code, entreprise, **rôle**, expiration, utilisations. Méthode `estUtilisable()`. | `invitations/{code}` |
| `Notification` | Titre, message, incident, date, lue. | `notifications/{uid}/items/{id}` |

**Comment je l'ai fait** — J `models/Utilisateur.java` :
```java
public class Utilisateur {
    @DocumentId public String uid;     // rempli automatiquement avec l'identifiant du document
    public String nom;
    public String email;
    public String role;                // OUVRIER, RESPONSABLE ou ADMIN
    public String entrepriseId;
    public boolean actif = true;
    @ServerTimestamp public Date dateInscription;   // date donnée par le serveur, pas par le téléphone

    public Utilisateur() { }           // constructeur vide OBLIGATOIRE pour Firestore

    @Exclude                           // calculé : pas enregistré dans la base
    public boolean estGestionnaire() { return Constantes.peutGerer(role); }

    @Override
    public String toString() { return nom; }        // texte affiché par le Spinner « Assigné à »
}
```
J `models/Invitation.java` reprend **la même condition** que les règles de sécurité :
```java
@Exclude
public boolean estUtilisable(Date maintenant) {
    return dateExpiration != null && maintenant.before(dateExpiration) && utilisations < utilisationsMax;
}
```
**J'utilise** les annotations Firestore :
- `@DocumentId` : identifiant du document ;
- `@ServerTimestamp` : date du serveur ;
- `@Exclude` : méthode non enregistrée.

Firestore remplit ces objets tout seul : `doc.toObject(Utilisateur.class)`,
`snap.toObjects(Incident.class)`.

> ⚠️ Comme Firestore lit ces classes « par réflexion », `app/proguard-rules.pro` contient
> `-keep class com.safework.app.models.** { *; }`. Sans cette règle, la version finale renomme les
> champs et Firestore refuse d'enregistrer (bug trouvé et corrigé en test).

---

### 3.5 `config/` — Firebase et notifications

| Fichier | Contenu | Relations |
|---|---|---|
| `FirebaseConfig` | **Tout** le code Firebase : Auth, profil, entreprise, invitations, zones, incidents, photos, actions, clôture, notifications, erreurs en français. | Utilisé par toutes les Activities. Garde `utilisateur` et `entreprise` en mémoire. |
| `NotificationService` | Reçoit les notifications push (FCM), crée les 3 canaux, affiche la notification et ouvre le détail au toucher. | Déclaré comme `<service>` dans le Manifest. |
| `WorkerConfig` | Appelle le Cloudflare Worker (`POST /notifier`) avec le jeton Firebase de l'utilisateur. | Appelé par `FirebaseConfig` après un signalement, un changement de statut ou une assignation. |

#### `FirebaseConfig` — la seule porte vers Firebase
Une interface pour toutes les réponses :
```java
public interface Resultat<T> {
    void succes(T valeur);
    void echec(String message);
}
```
Démarrage : avec le vrai projet (`google-services.json`), sinon avec l'émulateur local gratuit :
```java
public static void initialiser(Context context) {
    if (FirebaseApp.getApps(context).isEmpty()) {
        // Pas de google-services.json : projet de démonstration pour l'émulateur local
        FirebaseApp.initializeApp(context, new FirebaseOptions.Builder().setProjectId(PROJET_DEMO) /* … */ .build());
    }
    if (BuildConfig.USE_EMULATORS) {
        db().useEmulator(HOTE_EMULATEUR, 8080);     // 10.0.2.2 = le PC vu depuis l'émulateur Android
        auth().useEmulator(HOTE_EMULATEUR, 9099);
    }
    auth().setLanguageCode("fr");                   // e-mails Firebase en français
}
```
Connexion (Firebase Authentication) :
```java
public static void connexion(String email, String motDePasse, Resultat<Void> r) {
    auth().signInWithEmailAndPassword(email.trim(), motDePasse)
            .addOnSuccessListener(x -> r.succes(null))
            .addOnFailureListener(e -> r.echec(messageErreur(e)));
}
```
Créer une entreprise : l'entreprise et le profil ADMIN sont écrits **dans une seule écriture groupée**
(`WriteBatch`). Soit tout passe, soit rien ne passe :
```java
DocumentReference refEntreprise = db().collection("entreprises").document();
WriteBatch batch = db().batch();
batch.set(refEntreprise, e);                                    // nom, secteur, plan GRATUIT, adminId
batch.set(docUtilisateur(compte.getUid()), profil(compte, Constantes.ROLE_ADMIN, refEntreprise.getId(), null));
batch.commit()
        .onSuccessTask(x -> zones(refEntreprise.getId()).add(new Zone(appContext.getString(R.string.zone_par_defaut))))
        .addOnSuccessListener(x -> r.succes(null))
        .addOnFailureListener(ex -> r.echec(messageErreur(ex)));
```
Rejoindre avec un code : **le rôle vient du code**, jamais de l'utilisateur :
```java
Invitation inv = doc.toObject(Invitation.class);
if (inv == null || !inv.estUtilisable(new Date())) { r.echec(/* code invalide */ …); return; }
WriteBatch batch = db().batch();
batch.set(docUtilisateur(compte.getUid()), profil(compte, inv.role, inv.entrepriseId, codePropre));
batch.update(refCode, "utilisations", inv.utilisations + 1);   // compteur, vérifié par les règles
batch.commit() /* … */;
```
Code d'invitation de 8 caractères, tiré au hasard de façon sûre :
```java
String lettres = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";       // sans 0/O ni 1/I, faciles à lire
SecureRandom alea = new SecureRandom();
for (int i = 0; i < 8; i++) sb.append(lettres.charAt(alea.nextInt(lettres.length())));
```
Ajouter un incident : photo, incident et 1ʳᵉ ligne d'historique dans le même batch.
`commit()` marche même **hors-ligne** : Firestore garde l'écriture et l'envoie au retour du réseau :
```java
DocumentReference ref = incidents(eid()).document();
WriteBatch batch = db().batch();
if (photoBase64 != null) {
    DocumentReference refPhoto = photos(eid()).document();
    batch.set(refPhoto, photo(photoBase64, ref.getId(), "INCIDENT"));
    incident.photoId = refPhoto.getId();
}
incident.statut = Constantes.STATUT_OUVERT;
incident.auteurId = uid();
batch.set(ref, incident);
batch.set(docHistorique(eid(), ref.getId(), Constantes.STATUT_OUVERT),
        new HistoriqueStatut(null, Constantes.STATUT_OUVERT, uid(), utilisateur.nom, null));
batch.commit().addOnFailureListener(e -> Log.e(TAG, "Signalement refusé", e));
notifierResponsables(ref.getId(), /* titre */ …, /* message */ …);
```
Écouter en temps réel, ici les 20 incidents les plus récents :
```java
return incidents(eid()).orderBy("dateCreation", Query.Direction.DESCENDING).limit(limite)
        .addSnapshotListener((snap, e) -> {
            if (e != null) r.echec(messageErreur(e));
            else if (snap != null) r.succes(snap.toObjects(Incident.class));
        });
```
Clôturer : statut CLOS, date, durée de résolution et historique, dans un seul batch :
```java
maj.put("statut", Constantes.STATUT_CLOS);
maj.put("dateCloture", maintenant);
maj.put("dureeResolutionMinutes", Incident.dureeMinutes(incident.dateCreation, maintenant));
WriteBatch batch = db().batch();
batch.update(incidents(eid()).document(incident.id), maj);
batch.set(docHistorique(eid(), incident.id, Constantes.STATUT_CLOS),
        new HistoriqueStatut(incident.statut, Constantes.STATUT_CLOS, uid(), utilisateur.nom, commentaire));
```
Notifications : un document in-app pour chaque responsable, plus un appel au Worker pour le push :
```java
db().collection("utilisateurs").whereEqualTo("entrepriseId", eid())
        .whereIn("role", Arrays.asList(Constantes.ROLE_RESPONSABLE, Constantes.ROLE_ADMIN))
        .get().addOnSuccessListener(s -> {
            for (QueryDocumentSnapshot d : s) {
                if (!d.getId().equals(uid())) notifierUtilisateur(d.getId(), titre, message, incidentId);
            }
        });
WorkerConfig.notifier("NOUVEL_INCIDENT", eid(), incidentId);
```
Erreurs traduites en français :
```java
if (e instanceof FirebaseNetworkException) res = R.string.erreur_reseau;
else if (e instanceof FirebaseAuthException) res = messageAuth(((FirebaseAuthException) e).getErrorCode());
else if (e instanceof FirebaseFirestoreException) {
    switch (((FirebaseFirestoreException) e).getCode()) {
        case PERMISSION_DENIED:
        case UNAUTHENTICATED: res = R.string.erreur_permission; break;
        case RESOURCE_EXHAUSTED: res = R.string.erreur_quota; break;
        // …
    }
}
```
**J'utilise** :
- Firebase Auth : `signInWithEmailAndPassword`, `createUserWithEmailAndPassword`,
  `sendPasswordResetEmail` ;
- Firestore : `collection`/`document`, `get`, `addSnapshotListener`, `WriteBatch`, `whereEqualTo`,
  `whereIn`, `orderBy`, `limit`, `FieldValue.serverTimestamp()`, `SetOptions.merge()` ;
- les **Tasks** de Google : `addOnSuccessListener`, `onSuccessTask`, `continueWithTask`.

#### `NotificationService` — recevoir et afficher un push
```java
public class NotificationService extends FirebaseMessagingService {
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        if (!UiUtils.notificationsActives(this)) return;            // l'utilisateur les a coupées
        Map<String, String> data = message.getData();
        afficher(this, "CRITIQUE".equals(data.get("gravite")) ? CANAL_CRITIQUE : CANAL_MAJ,
                titre, texte, data.get(Constantes.EXTRA_INCIDENT_ID));
    }

    public static void afficher(Context context, String canal, String titre, String texte, String incidentId) {
        Intent ouvrir = new Intent(context, DetailIncidentActivity.class)
                .putExtra(Constantes.EXTRA_INCIDENT_ID, incidentId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, incidentId == null ? 0 : incidentId.hashCode(),
                ouvrir, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder n = new NotificationCompat.Builder(context, canal)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(titre)
                .setContentText(texte)
                .setAutoCancel(true)
                .setContentIntent(incidentId == null ? null : pi);
        NotificationManagerCompat.from(context).notify((int) System.currentTimeMillis(), n.build());
    }
}
```
**J'utilise** :
- `FirebaseMessagingService` ;
- `NotificationChannel` (3 canaux : critiques, mises à jour, rappels) ;
- `PendingIntent` : le toucher ouvre le détail de l'incident (*deep link*) ;
- `onNewToken` : enregistre le jeton de l'appareil.

#### `WorkerConfig` — appeler le mini-serveur
```java
compte.getIdToken(false).addOnSuccessListener(jeton -> new Thread(() -> {
    JSONObject corps = new JSONObject().put("type", type).put("entrepriseId", entrepriseId).put("incidentId", incidentId);
    HttpURLConnection c = (HttpURLConnection) new URL(URL_WORKER + "/notifier").openConnection();
    c.setRequestMethod("POST");
    c.setRequestProperty("Content-Type", "application/json");
    c.setRequestProperty("Authorization", "Bearer " + jeton.getToken());   // prouve qui appelle
    // … écrit le JSON, lit la réponse
}).start());
```
**J'utilise** :
- `HttpURLConnection`, dans un `Thread`, car Android interdit le réseau sur le fil principal ;
- `JSONObject` ;
- le **jeton d'identité Firebase** (`getIdToken`).

Si le Worker ne répond pas, rien ne bloque : la notification in-app est déjà dans Firestore.

---

### 3.6 `ia/` — l'intelligence artificielle

| Fichier | Contenu | Relations |
|---|---|---|
| `AIService` | ML Kit (sur le téléphone) + Gemini (Firebase AI Logic) : analyse de photo, actions correctives, résumé ; limite de 20 analyses par jour, cache, modèle de secours, corrections de l'équipe. | `NouveauSignalementActivity`, `DetailIncidentActivity`, `TableauBordActivity`. Testé par `AIServiceTest`. |

**Comment je l'ai fait** — J `ia/AIService.java`.

1) ML Kit, sur le téléphone, sans internet :
```java
public void analyserPhotoLocale(Bitmap photo, Resultat<List<String>> r) {
    ImageLabeling.getClient(new ImageLabelerOptions.Builder().setConfidenceThreshold(0.6f).build())
            .process(InputImage.fromBitmap(photo, 0))
            .addOnSuccessListener(etiquettes -> {
                List<String> noms = new ArrayList<>();
                for (ImageLabel e : etiquettes) noms.add(e.getText());
                r.succes(noms);
            })
            .addOnFailureListener(e -> r.echec(context.getString(R.string.ia_indisponible)));
}

public static String typeDepuisEtiquettes(List<String> etiquettes) {
    for (String e : etiquettes) {
        switch (e.toLowerCase(Locale.ROOT)) {
            case "fire": case "flame": case "smoke": return "INCENDIE";
            case "cable": case "wire": case "electrical": case "electricity": case "machine": return "ELECTRIQUE";
            // … eau → FUITE, échelle → CHUTE, casque → EPI_MANQUANT
        }
    }
    return "AUTRE";
}
```
2) Gemini, avec un modèle de secours (chacun a son propre quota gratuit) :
```java
public static final String[] MODELES = {
        "gemini-3.5-flash-lite",   // rapide (≈ 6 s mesurées)
        "gemini-3.8-flash"         // secours : plus lent, quota séparé
};
// …
GenerationConfig.Builder config = new GenerationConfig.Builder();
if (json) config.setResponseMimeType("application/json");          // réponse en JSON
GenerativeModel modele = FirebaseAI.getInstance(GenerativeBackend.googleAI())
        .generativeModel(nom, config.build());
ListenableFuture<GenerateContentResponse> reponse = GenerativeModelFutures.from(modele).generateContent(requete);
// …
if (estErreurTemporaire(message) && index + 1 < MODELES.length) {
    essayerModele(index + 1, requete, json, termine, debut, r);    // 429 / 503 : on essaie le suivant
}
```
3) La requête : consigne + exemples de référence + corrections de l'équipe + photo réduite :
```java
StringBuilder consigne = new StringBuilder(context.getString(R.string.ia_consigne_analyse, String.join(", ", etiquettes)));
consigne.append("\n\n").append(context.getString(R.string.ia_exemples_reference));
if (corrections != null && !corrections.isEmpty()) {
    consigne.append("\n\n").append(context.getString(R.string.ia_corrections_equipe, String.join("\n", corrections)));
}
Content requete = new Content.Builder().addText(consigne.toString()).addImage(reduite).build();
```
4) « Apprendre » des corrections de l'équipe, sans entraînement payant :
```java
for (Incident i : incidents) {
    Suggestion ia = lireSuggestion(i.analyseIA);                       // ce que Gemini avait proposé
    if (ia == null || ia.type == null || ia.gravite == null) continue;
    if (ia.type.equals(i.type) && ia.gravite.equals(i.gravite)) continue;   // l'IA avait raison
    lignes.add("- \"" + d + "\" : proposé " + ia.type + "/" + ia.gravite
            + ", corrigé par l'équipe en " + i.type + "/" + i.gravite);
}
```
5) Protéger le quota : 20 analyses par jour et par téléphone, plus un délai maximum de 30 s :
```java
private boolean compterAppel() {
    SharedPreferences p = context.getSharedPreferences("ia", Context.MODE_PRIVATE);
    String jour = new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
    int n = jour.equals(p.getString("jour", "")) ? p.getInt("appels", 0) : 0;
    if (n >= MAX_APPELS_PAR_JOUR) return false;
    p.edit().putString("jour", jour).putInt("appels", n + 1).apply();
    return true;
}
```
6) Lire le JSON de Gemini. Une valeur inconnue devient `null`, et on garde alors la proposition de
ML Kit :
```java
JSONObject o = new JSONObject(texte.substring(debut, fin + 1));
s.type = Constantes.normaliser(Constantes.TYPES, o.optString("type", null));
s.gravite = Constantes.normaliser(Constantes.GRAVITES, o.optString("gravite", null));
s.confiance = Math.max(0, Math.min(1, o.optDouble("confiance", 0)));   // bornée entre 0 et 1
```
**J'utilise** :
- **ML Kit Image Labeling** ;
- **Firebase AI Logic** : `FirebaseAI`, `GenerativeModel`, `Content`, `GenerationConfig` ;
- `ListenableFuture` (réponse asynchrone) ;
- `Handler.postDelayed` pour le délai de 30 s ;
- `SharedPreferences` (compteur du jour) ;
- `LinkedHashMap` (cache de 20 photos) ;
- `org.json`.

Les consignes de l'IA sont dans R `values/strings.xml` : `ia_consigne_analyse`,
`ia_exemples_reference`, `ia_corrections_equipe`, `ia_consigne_action`, `ia_consigne_resume`.

---

### 3.7 `utils/` — outils réutilisables

| Fichier | Rôle |
|---|---|
| `Constantes` | Codes métier (rôles, types, gravités, statuts), clés des `Intent` (`EXTRA_INCIDENT_ID`…), couleurs par gravité et par statut. |
| `UiUtils` | Badges colorés, stepper, barre du bas selon le rôle, marges plein écran, remplissage des `Spinner`, vérification de session, messages, thème, préférences. |
| `ImageUtils` | Charger, réduire, redresser, compresser une photo en Base64 (≤ 200 Ko), miniature (≤ 20 Ko), fichier pour l'appareil photo. |
| `DateUtils` | Dates en français (« il y a 2 h », « 29/11/2026 »), durées (« 5 min »). |
| `RappelWorker` | Tâche quotidienne (`WorkManager`) : notifie le responsable des actions en retard. |

**Comment je l'ai fait** — J `utils/Constantes.java` : les codes Firestore et leur ordre.
```java
public static final String[] TYPES = {"CHUTE", "ELECTRIQUE", "INCENDIE", "FUITE", "EPI_MANQUANT", "AUTRE"};
public static final String[] GRAVITES = {"FAIBLE", "MOYENNE", "ELEVEE", "CRITIQUE"};   // de la moins à la plus grave
public static final String[] STATUTS = {STATUT_OUVERT, STATUT_EN_TRAITEMENT, STATUT_CLOS};
public static final String EXTRA_INCIDENT_ID = "incidentId";        // clé passée dans les Intent

/** Position d'un code dans un tableau (0 si inconnu), pour sélectionner la bonne ligne d'un Spinner. */
public static int position(String[] codes, String code) { /* … */ }
```
Le **même ordre** sert dans R `values/arrays.xml` pour les libellés français : la ligne 2 du `Spinner`
« Gravité » = `GRAVITES[2]` = `"ELEVEE"` = « Élevée ».

J `utils/UiUtils.java` : badge coloré lisible, et barre du bas différente selon le rôle.
```java
badge.setBackgroundTintList(ColorStateList.valueOf(fond));
// texte blanc ou bleu marine : celui qui contraste le mieux avec le fond (accessibilité)
badge.setTextColor(ColorUtils.calculateContrast(blanc, fond) >= ColorUtils.calculateContrast(navy, fond) ? blanc : navy);

barre.inflateMenu(gestionnaire ? R.menu.barre_responsable : R.menu.barre_ouvrier);
// … au toucher d'un onglet :
intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION);
activity.startActivity(intent);
if (!(activity instanceof AccueilActivity)) activity.finish();     // on n'empile pas les écrans
```
Remplir un `Spinner` :
```java
public static void remplirSpinner(Spinner spinner, int tableauRes) {
    ArrayAdapter<CharSequence> a = ArrayAdapter.createFromResource(spinner.getContext(), tableauRes, R.layout.item_spinner);
    a.setDropDownViewResource(R.layout.item_spinner);
    spinner.setAdapter(a);
}
```
J `utils/ImageUtils.java` : réduire la photo, puis la compresser jusqu'à tenir sous 200 Ko.
```java
options.inSampleSize = Math.max(1, Math.max(taille.outWidth, taille.outHeight) / tailleMax);   // lecture déjà réduite
// … rotation lue dans l'EXIF, puis :
private static String compresser(Bitmap image, int qualite, int maxOctets) {
    byte[] octets;
    do {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        image.compress(Bitmap.CompressFormat.JPEG, qualite, sortie);
        octets = sortie.toByteArray();
        qualite -= 10;                                  // on baisse la qualité tant que c'est trop lourd
    } while (octets.length > maxOctets && qualite >= 20);
    return Base64.encodeToString(octets, Base64.NO_WRAP);
}
```
Comme la photo est **recompressée** à partir des pixels, les données cachées EXIF (dont la position
GPS) disparaissent. La position est enregistrée à part, seulement si l'utilisateur l'a autorisée.

J `utils/RappelWorker.java` :
```java
public Result doWork() {
    FirebaseConfig.chargerProfil(/* … si responsable : */
        FirebaseConfig.chargerEcheancesDepassees(/* … */ prevenir(enRetard)));
    fini.await(30, TimeUnit.SECONDS);                   // on attend la réponse de Firestore (max 30 s)
    return Result.success();
}
```
**J'utilise** :
- `ArrayAdapter` ;
- `ColorUtils.calculateContrast` ;
- `BitmapFactory` (`inSampleSize`), `ExifInterface`, `Bitmap.compress`, `Base64` ;
- `FileProvider` (fichier partagé avec l'appareil photo) ;
- `WorkManager` (`Worker`, `doWork`) et `CountDownLatch`.

---

### 3.8 Ressources (R) et fichiers de configuration

| Fichier / dossier | Contenu |
|---|---|
| `layout/activity_*.xml` | Le layout de chacune des 10 Activities. |
| `layout/item_*.xml` | Une ligne de liste : `item_incident`, `item_notification`, `item_membre`, `item_raccourci`, `item_spinner`. |
| `layout/view_*.xml` | Morceaux réutilisés avec `<include>` : `view_entete` (logo, retour, cloche), `view_stepper`, `view_info`, `view_kpi`, `view_kpi_mini`, `view_etat_vide`. |
| `values/colors.xml` + `values-night/colors.xml` | Couleurs des thèmes clair et sombre : bleu marine, orange sécurité, 4 couleurs de gravité, 3 de statut. |
| `values/themes.xml`, `styles.xml`, `type.xml`, `dimens.xml` | Thème Material 3, styles des boutons et badges, tailles de texte, espacements (grille de 8 dp). |
| `values/strings.xml` | **Tous** les textes en français, y compris les consignes de l'IA. |
| `values/arrays.xml` | Libellés des `Spinner` : types, gravités, statuts, rôles, filtres, tris. |
| `menu/barre_ouvrier.xml`, `barre_responsable.xml` | Les 2 barres du bas : Accueil, Signalements, Notifications, Profil pour l'Ouvrier ; Accueil, Incidents, Tableau de bord, Profil pour le Responsable. |
| `xml/file_paths.xml` | Dossier partagé avec l'appareil photo (`FileProvider`). |
| `xml/network_security_config.xml` | Interdit le HTTP non chiffré (autorisé seulement vers l'émulateur local en debug). |
| `AndroidManifest.xml` | Les 10 Activities, le lanceur, les permissions, le service de notifications, le `FileProvider`. |
| `app/build.gradle.kts` | Bibliothèques, `BuildConfig` (`USE_EMULATORS`, `WORKER_URL`), signature, R8. |
| `gradle/libs.versions.toml` | La liste des bibliothèques et de leurs versions (*Version Catalog*). |
| `firestore.rules`, `firestore.indexes.json`, `firebase.json` | Règles de sécurité, index, configuration de l'émulateur. |
| `worker/` | Le Cloudflare Worker (TypeScript) et `wrangler.toml`. |
| `tests-regles/` | Les 37 tests des règles de sécurité. |

**Les layouts utilisés** (3 types demandés par le sujet) :

| Type | Où |
|---|---|
| `LinearLayout` | Presque tous les écrans (empilement vertical), `item_notification`, `view_kpi` |
| `RelativeLayout` | `view_entete` (logo à gauche, cloche à droite), `item_membre`, `activity_accueil` |
| `ConstraintLayout` | `activity_connexion`, `activity_liste_incidents`, `item_incident`, `view_stepper` |
| Autres | `ScrollView` (écrans longs), `GridView` (raccourcis), `RecyclerView` (listes) |

**Comment je l'ai fait** — R `AndroidManifest.xml` :
```xml
<application android:name=".SafeWorkApp" … >
    <activity android:name=".activities.ConnexionActivity" android:exported="true" …>
        <intent-filter>                                       <!-- l'icône du téléphone lance cet écran -->
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
    </activity>
    <activity android:name=".activities.AccueilActivity" android:exported="false" android:launchMode="singleTop" />
    <!-- … les 8 autres Activities … -->
    <service android:name=".config.NotificationService" android:exported="false">
        <intent-filter><action android:name="com.google.firebase.MESSAGING_EVENT" /></intent-filter>
    </service>
    <provider android:name="androidx.core.content.FileProvider"
        android:authorities="${applicationId}.fileprovider" android:exported="false" … />
</application>
```
Permissions demandées : `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION`,
`ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS`. **Pas de permission `CAMERA`** : la photo passe par
l'application Appareil photo du téléphone, grâce à un Intent.

`app/build.gradle.kts` :
```kotlin
applicationId = "com.safework.app"
minSdk = 26
targetSdk = 36
versionName = "2.0.0"
buildConfigField("String", "WORKER_URL", "\"${reglage("safework.workerUrl", "")}\"")
// …
release {
    buildConfigField("boolean", "USE_EMULATORS", "false")
    isMinifyEnabled = true                                            // R8
    if (fichierCle.exists()) signingConfig = signingConfigs.getByName("release")
}
buildFeatures { viewBinding = true; buildConfig = true }
```

---

### 3.9 Les règles de sécurité (RÈGLES)

Sans serveur payant, **la base elle-même** refuse ce qui est interdit. Chaque lecture et chaque
écriture passe par ces règles.

**Comment je l'ai fait** — fonctions de base :
```
function moi() { return get(/databases/$(database)/documents/utilisateurs/$(request.auth.uid)).data; }
// Membre actif de l'entreprise eid
function membre(eid) { return connecte() && aUnProfil() && moi().entrepriseId == eid && moi().actif == true; }
// Responsable ou Admin de l'entreprise eid
function gestionnaire(eid) { return membre(eid) && moi().role in ['RESPONSABLE', 'ADMIN']; }
// La modification ne touche QUE les champs listés
function seulement(champs) { return request.resource.data.diff(resource.data).affectedKeys().hasOnly(champs); }
```
Un nouvel incident est **forcément** OUVERT, signé par son auteur, avec son historique :
```
allow create: if membre(eid)
              && request.resource.data.auteurId == request.auth.uid
              && request.resource.data.statut == 'OUVERT'
              && request.resource.data.gravite in ['FAIBLE', 'MOYENNE', 'ELEVEE', 'CRITIQUE']
              && existsAfter(/databases/$(database)/documents/entreprises/$(eid)/incidents/$(id)/historique/OUVERT);
```
Le statut n'avance que d'une étape, et seul un Responsable ou un Admin peut le faire :
```
|| (gestionnaire(eid)
    && request.resource.data.statut == suivant(resource.data.statut)     // OUVERT → EN_TRAITEMENT → CLOS
    && existsAfter(…/historique/$(request.resource.data.statut))
    && (request.resource.data.statut != 'CLOS' || clotureValide()));
```
Rejoindre une entreprise : le rôle **doit** être celui du code, et le compteur doit augmenter de 1 :
```
function creationAvecCode() {
  let inv = get(/databases/$(database)/documents/invitations/$(code)).data;
  return inv.entrepriseId == request.resource.data.entrepriseId
    && inv.role == request.resource.data.role
    && inv.dateExpiration > request.time
    && inv.utilisations < inv.utilisationsMax
    && getAfter(/databases/$(database)/documents/invitations/$(code)).data.utilisations == inv.utilisations + 1;
}
```
**J'utilise** :
- `get()` pour lire le profil de l'appelant ;
- `getAfter()` / `existsAfter()` pour vérifier le résultat **final** d'un batch ;
- `diff().affectedKeys().hasOnly()` pour limiter les champs modifiables ;
- `request.time` pour la date du serveur.

---

### 3.10 Le Cloudflare Worker (W)

**Comment je l'ai fait** — les 5 étapes de `POST /notifier` :
```ts
// 1. Qui appelle ? (vérifie la signature du jeton Firebase avec les clés publiques de Google)
const uid = await verifierJetonFirebase(jeton, env.FIREBASE_PROJECT_ID);
if (!uid) return json({ erreur: "Jeton invalide" }, 401);
// 2. Anti-abus : 30 appels / minute / utilisateur (compteur dans Workers KV)
if (!(await sousLaLimite(env, uid))) return json({ erreur: "Trop de demandes" }, 429);
// 3. L'appelant est-il membre actif de cette entreprise ?
const appelant = await fs.lire(`utilisateurs/${uid}`);
if (!appelant || appelant.entrepriseId !== demande.entrepriseId || appelant.actif !== true) {
  return json({ erreur: "Accès refusé" }, 403);
}
// 4. Destinataires : responsables (nouvel incident), auteur (statut), assigné (action)
const { destinataires, titre, message } = await choisirDestinataires(fs, demande, incident);
// 5. Envoi FCM à chaque appareil ; les jetons invalides sont supprimés
const ok = await envoyerFcm(env.FIREBASE_PROJECT_ID, acces, jetonAppareil, titre, message, {
  incidentId: demande.incidentId,
  gravite: String(incident.gravite || ""),
});
if (ok === "invalide") await fs.supprimer(`utilisateurs/${dest}/tokens/${jetonAppareil}`);
```
**J'utilise** :
- TypeScript, l'API `fetch` ;
- l'**API REST de Firestore** et **FCM HTTP v1** ;
- Workers KV (compteur anti-abus, et jeton Google gardé 50 min) ;
- la clé du compte de service dans les **secrets** du Worker (`wrangler secret put`), jamais dans le
  code ni dans l'APK.

---

## 4. Scénario d'exécution pour la soutenance

Compter environ 8 minutes. Comptes : un Ouvrier et un Responsable/Admin (voir [section 9](#9-lancer-lapplication)).

### Étape 1 — Lancer l'application
**À l'écran** : toucher l'icône. Le splash s'affiche, puis la connexion, ou directement l'accueil si
une session existe.

| Fichier | Rôle |
|---|---|
| `AndroidManifest.xml` | `intent-filter` MAIN + LAUNCHER : désigne `ConnexionActivity` |
| J `SafeWorkApp.java` | S'exécute en premier : thème, `FirebaseConfig.initialiser()`, canaux, rappel |
| J `config/FirebaseConfig.java` | `initialiser()` : vrai projet (`google-services.json`) ou émulateur |
| J `activities/ConnexionActivity.java` | `onCreate()` : `uid() != null` ? → `ouvrirApplication()`, sinon formulaire |
| R `layout/activity_connexion.xml` | `ConstraintLayout` + `ScrollView` |

**À dire** : « Le lanceur Android démarre ConnexionActivity grâce à l'intent-filter du Manifest.
Avant lui, SafeWorkApp initialise Firebase. »

### Étape 2 — Créer un compte et une entreprise
**À l'écran** : « Créer un compte », puis nom, e-mail et mot de passe, puis « Créer mon entreprise ».

| Fichier | Rôle |
|---|---|
| J `activities/InscriptionActivity.java` | `creerCompte()`, puis `creerEntreprise()` ou `rejoindre()` |
| J `config/FirebaseConfig.java` | `inscription()` (Auth), `creerEntreprise()` (batch entreprise + profil ADMIN + 1ʳᵉ zone) |
| RÈGLES `match /entreprises/{eid}` + `creationAdmin()` | L'entreprise n'est acceptée que si le profil ADMIN est écrit dans le même batch |

**BDD** : `entreprises/{id}`, `utilisateurs/{uid}` (role ADMIN), `entreprises/{id}/zones/{id}`.

**À dire** : « L'utilisateur ne choisit jamais son rôle : il devient Admin en créant son entreprise,
ou il reçoit le rôle inscrit dans le code d'invitation. »

### Étape 3 — Inviter un membre (Admin)
**À l'écran** : Profil → « Gérer l'équipe et les zones » → choisir le rôle → « Générer un code » → « Partager ».

| Fichier | Rôle |
|---|---|
| J `activities/ProfilActivity.java` | Bouton visible seulement si `moi.estAdmin()` |
| J `activities/AdminActivity.java` | `genererCode()`, `partagerCode()` (Intent `ACTION_SEND`) |
| J `config/FirebaseConfig.java` | `creerInvitation()` : 8 caractères, valable 7 jours, 5 utilisations |
| J `adapters/MembreAdapter.java` | Liste des membres : rôle et interrupteur « actif » |

**BDD** : `invitations/{CODE}`. Le nouveau membre saisit le code dans `InscriptionActivity` →
`rejoindreEntreprise()` → RÈGLES `creationAvecCode()`.

### Étape 4 — Se connecter (Ouvrier)
| Fichier | Rôle |
|---|---|
| J `activities/ConnexionActivity.java` | `seConnecter()` vérifie les champs |
| J `config/FirebaseConfig.java` | `connexion()` puis `chargerProfil()` (profil + entreprise en mémoire) |
| J `utils/UiUtils.java` | `message()` affiche l'erreur traduite (`messageErreur()`) |

**À dire** : « Après la connexion, on lit le profil pour connaître le rôle et l'entreprise. Toute la
suite de l'application en dépend. »

### Étape 5 — L'accueil
**À l'écran** : « Bonjour, Marc », badge du rôle, gros bouton orange, raccourcis, cloche.

| Fichier | Rôle |
|---|---|
| J `activities/AccueilActivity.java` | `afficherEnTete()`, `configurerRaccourcis()`, écoute de la cloche |
| J `adapters/RaccourciAdapter.java` + R `item_raccourci.xml` | Les 4 cases du `GridView` |
| J `utils/UiUtils.java` | `configurerBarreDuBas()` : menu Ouvrier ou Responsable |

### Étape 6 — Signaler un danger : la photo et l'IA
**À l'écran** : « SIGNALER UN DANGER » → Galerie → photo des étincelles → « Analyse en cours… »
→ champs pré-remplis avec « Suggéré par l'IA ».

| Fichier | Rôle |
|---|---|
| J `activities/NouveauSignalementActivity.java` | Lanceurs `TakePicture` / `PickVisualMedia`, `photoChoisie()`, `analyserAvecGemini()` |
| J `utils/ImageUtils.java` | `charger()` : réduite à 1024 px et redressée |
| J `ia/AIService.java` | `analyserPhotoLocale()` (ML Kit), puis `analyserPhoto()` (Gemini) |
| R `values/strings.xml` | `ia_consigne_analyse`, `ia_exemples_reference`, `ia_corrections_equipe` |

**À dire** : « ML Kit propose tout de suite un type, sur le téléphone et sans internet. Gemini comprend
ensuite la scène et propose le type, la gravité et la description. L'humain peut tout modifier :
l'IA propose, l'humain valide. »

### Étape 7 — Compléter et envoyer
**À l'écran** : corriger la gravité si besoin, choisir la zone, dicter la description, voir la position
GPS, puis « Envoyer le signalement ».

| Fichier | Rôle |
|---|---|
| J `activities/NouveauSignalementActivity.java` | `demanderPosition()`, `chercherAdresse()`, `lancerDictee()`, `envoyer()` |
| J `utils/ImageUtils.java` | `versBase64()` (≤ 200 Ko) et `miniatureBase64()` (≤ 20 Ko) |
| J `config/FirebaseConfig.java` | `ajouterIncident()` : batch photo + incident + historique, puis notifications |
| J `config/WorkerConfig.java` | `notifier("NOUVEL_INCIDENT", …)` |

**BDD** : `…/photos/{id}`, `…/incidents/{id}` (statut OUVERT, `analyseIA`, `valideParUtilisateur`),
`…/historique/OUVERT`, `notifications/{responsable}/items/{id}`.

**À dire (hors-ligne)** : « Sans réseau, Firestore garde l'écriture sur le téléphone et l'envoie
seule au retour du réseau. L'écran affiche alors : "Hors-ligne : signalement en attente d'envoi,
il partira au retour du réseau". »

### Étape 8 — La liste des incidents
**À l'écran** : la nouvelle carte apparaît **toute seule**. Chercher un mot, filtrer par gravité,
trier par « plus graves ».

| Fichier | Rôle |
|---|---|
| J `activities/ListeIncidentsActivity.java` | `ecouterIncidents()` (temps réel), `afficher()` (filtres, tri, recherche) |
| J `adapters/IncidentAdapter.java` + R `item_incident.xml` | Une carte par incident (ViewHolder) |
| J `utils/DateUtils.java` | « il y a 2 min » |

### Étape 9 — Le Responsable reçoit la notification
**À l'écran** (téléphone du Responsable) : notification push, ou badge sur la cloche → toucher.

| Fichier | Rôle |
|---|---|
| W `worker/src/index.ts` | Vérifie le jeton, trouve les responsables, envoie via FCM |
| J `config/NotificationService.java` | `onMessageReceived()` → `afficher()` avec un `PendingIntent` vers le détail |
| J `activities/NotificationsActivity.java` + `adapters/NotificationAdapter.java` | Liste in-app, « Tout marquer comme lu » |

### Étape 10 — Le détail et la suggestion d'actions de l'IA
**À l'écran** : photo (toucher pour l'agrandir), stepper « Ouvert », infos, carte « Suggestions IA »,
puis « Utiliser cette suggestion ».

| Fichier | Rôle |
|---|---|
| J `activities/DetailIncidentActivity.java` | `getStringExtra(EXTRA_INCIDENT_ID)`, 3 écoutes, `afficherSuggestion()` |
| J `ia/AIService.java` | `suggererAction()` (type, gravité, zone, description + photo) |
| J `config/FirebaseConfig.java` | `enregistrerSuggestionIA()` : pas de nouvel appel à la réouverture |
| J `utils/UiUtils.java` | `afficherStepper()`, badges |

**À dire (question fréquente)** :
```java
// Dans ListeIncidentsActivity (envoi)
startActivity(new Intent(this, DetailIncidentActivity.class).putExtra(Constantes.EXTRA_INCIDENT_ID, incident.id));
// Dans DetailIncidentActivity (réception)
incidentId = getIntent().getStringExtra(Constantes.EXTRA_INCIDENT_ID);
```

### Étape 11 — Assigner l'action corrective
**À l'écran** : description de l'action, « Assigné à » (`Spinner`), échéance (calendrier), puis
« Enregistrer ». Le stepper passe à « En traitement ».

| Fichier | Rôle |
|---|---|
| J `activities/DetailIncidentActivity.java` | `choisirEcheance()` (`DatePickerDialog`), `enregistrerAction()` |
| J `config/FirebaseConfig.java` | `enregistrerAction()` : batch action + statut EN_TRAITEMENT + historique, puis notifications |
| RÈGLES `match /incidents/{id}` | Statut suivant uniquement, historique obligatoire |

**BDD** : `…/actions/principale`, `incidents/{id}.statut = EN_TRAITEMENT`,
`…/historique/EN_TRAITEMENT`, notifications pour l'auteur et pour l'assigné.

### Étape 12 — Preuve et clôture
**À l'écran** : « Ajouter la photo de preuve », « Marquer comme résolu », confirmation. Bandeau vert
« Clos le … ».

| Fichier | Rôle |
|---|---|
| J `activities/DetailIncidentActivity.java` | `prendrePreuve()`, `envoyerPreuve()`, `confirmerCloture()` |
| J `models/ActionCorrective.java` | `permetCloture()` : action TERMINÉE avec une preuve |
| J `config/FirebaseConfig.java` | `ajouterPreuve()`, `cloturer()` (durée de résolution calculée) |
| RÈGLES `clotureValide()` | Refuse la clôture sans preuve, date et durée |

**À dire** : « Même si quelqu'un modifiait l'application, la base refuserait une clôture sans
preuve : la règle est vérifiée côté serveur. »

### Étape 13 — Le tableau de bord et le résumé IA
**À l'écran** : KPI, barres par zone, donut par gravité, évolution ; « Générer le résumé » ; toucher
une zone → liste filtrée.

| Fichier | Rôle |
|---|---|
| J `activities/TableauBordActivity.java` | `charger()` (cache 5 min), `calculer()`, `dessinerZones()`, `dessinerGravites()`, `genererResume()`, `voirZone()` |
| J `ia/AIService.java` | `resumerStatistiques()` : seulement des chiffres |
| J `config/FirebaseConfig.java` | `chargerIncidentsDepuis()`, `enregistrerResumeIA()` |

### Étape 14 — Profil et déconnexion
| Fichier | Rôle |
|---|---|
| J `activities/ProfilActivity.java` | Thème, notifications, confidentialité, CGU, `confirmerSuppression()`, déconnexion |
| J `config/FirebaseConfig.java` | `deconnexion()` (retire le jeton de l'appareil), `supprimerCompte()` (RGPD) |
| Intent + `FLAG_ACTIVITY_CLEAR_TASK` | Retour à `ConnexionActivity`, pile des écrans vidée |

### Étape 15 (bonus) — Montrer la base en direct
Ouvrir la console Firebase (section 5) à côté du téléphone, envoyer un signalement : le document
apparaît aussitôt. Montrer `analyseIA` (proposition de l'IA) à côté de `type` et `gravite` (choix
humain).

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
1. Ouvre **https://console.firebase.google.com** et connecte-toi avec le compte Google du projet.
2. Clique sur le projet **SafeWork** (`safework-2500e`).
3. Menu de gauche : **Firestore**, puis l'onglet **Data**.
4. Clique sur `entreprises`, puis sur l'entreprise (« Chantier Test »), puis sur `incidents`, puis
   sur un incident.
5. À droite s'affichent tous les champs. Les plus intéressants à montrer :
   - `analyseIA` : la proposition brute de Gemini ;
   - `type` et `gravite` : le choix final de l'humain ;
   - `valideParUtilisateur` : `true` = un humain a vérifié ;
   - `suggestionIA` : les actions correctives proposées par l'IA ;
   - `statut` : OUVERT, EN_TRAITEMENT ou CLOS.

La console se met à jour **en temps réel**. Les comptes se voient dans le menu **Authentication**.

![Un incident dans la console Firestore](captures/guide/firestore_incident.jpg)

*Sur cette capture, `analyseIA` contient « AUTRE / FAIBLE » (proposition de l'IA), alors que `type`
et `gravite` valent INCENDIE / MOYENNE (correction de l'ouvrier).*

> ⚠️ La console permet de modifier ou de supprimer des données à la main, et les règles de sécurité
> ne s'y appliquent pas : fais attention.

---

## 6. L'intelligence artificielle : ses 3 décisions, vérifiées

Principe : **l'IA propose, l'humain valide.** Elle ne décide jamais seule et ne bloque jamais l'envoi.
Toutes les vérifications ci-dessous ont été faites le 29/11/2026 dans l'application, avec le vrai
Firebase. Le détail est dans [04_EVAL_IA.md](04_EVAL_IA.md).

### Décision 1 — Analyser la photo d'un signalement
- **Résultat** : sur 16 vraies photos, **15 bonnes réponses et 1 discutable**.
- **Apprentissage vérifié en vrai** :
  - la photo des étincelles donnait AUTRE / FAIBLE ;
  - l'ouvrier a corrigé en INCENDIE / MOYENNE ;
  - à la nouvelle analyse, l'IA a répondu INCENDIE / MOYENNE.

| Correction par l'ouvrier | L'IA a appris (nouvelle analyse) |
|---|---|
| ![](captures/guide/ia_correction_humaine.jpg) | ![](captures/guide/ia_apprentissage_correction.jpg) |

### Décision 2 — Proposer des actions correctives (Détail, Responsable)

| Incident | Actions proposées par l'IA | Verdict |
|---|---|---|
| Étincelles de meulage | écrans pare-étincelles ; dégager les matériaux inflammables sur 10 m et placer un extincteur ; permis de feu | ✅ conforme aux règles des travaux par point chaud |
| Issue de secours bloquée | dégager les palettes **et le chariot** ; garder 1,20 m libre devant la porte ; marquage « interdiction de stocker » | ✅ l'IA a bien regardé la photo |
| Soudure sans masque ni gants | arrêter le travail et équiper l'opérateur ; rappel des consignes et vérification des EPI ; écrans de protection | ✅ |

À la réouverture d'un incident : **0 nouvel appel** à Gemini, car la suggestion est enregistrée.

![Suggestion d'actions, incident « étincelles »](captures/guide/ia_actions_incendie.jpg)

### Décision 3 — Résumer le tableau de bord
- **Chiffres réellement envoyés** : `4 incidents, 3 ouverts, 0 critiques non clos, 25 % résolus,
  temps moyen de résolution 5 min, incidents par zone {Atelier A=4}`.
- **Réponse** : « L'Atelier A a enregistré un total de 4 incidents, dont 25 % ont été résolus en un
  temps moyen de 5 minutes, ne laissant aucun cas critique ouvert… » ✅ aucune invention.
- **Bug trouvé, puis corrigé** : le résumé était gardé 24 h même après de nouveaux incidents.
  - Il annonçait encore « L'unique incident… » alors qu'il y en avait 4.
  - Correction : voir `resumeEncoreValable()` en section 3.2.

![Résumé IA du tableau de bord](captures/guide/ia_resume_tableau_bord.jpg)

---

## 7. La sécurité

| Risque | Protection | Où dans le code |
|---|---|---|
| Un ouvrier se donne le rôle Admin | Le rôle vient du code d'invitation ; ensuite, seul un Admin le change. | RÈGLES `creationAvecCode()`, `allow update` des utilisateurs |
| Une entreprise lit les données d'une autre | Chaque règle compare l'entreprise de la personne à celle du document. | RÈGLES `membre(eid)` |
| Un ouvrier clôture un incident | Statut changé seulement par Responsable ou Admin, une étape à la fois. | RÈGLES `gestionnaire(eid)`, `suivant()` |
| Clôture sans preuve | Refusée par la base. | RÈGLES `clotureValide()` + `ActionCorrective.permetCloture()` |
| Clé secrète volée dans l'APK | Il n'y en a aucune : Gemini passe par Firebase AI Logic, la clé FCM est dans les secrets du Worker. | `AIService`, W |
| Faux appel au Worker | Jeton Firebase vérifié, appartenance à l'entreprise vérifiée, 30 appels par minute au maximum. | W étapes 1 à 3 |
| Secrets publiés sur GitHub | `google-services.json`, `.jks` et `keystore.properties` sont dans `.gitignore`. | `.gitignore` |
| Photo qui révèle la position | EXIF supprimé par la recompression ; GPS enregistré à part, seulement avec l'autorisation. | `ImageUtils.compresser()` |
| Trafic intercepté | HTTPS obligatoire. | R `xml/network_security_config.xml` |

---

## 8. Les tests : ce qui est vérifié et comment le refaire

| Type de test | Quoi | Résultat (29/11/2026) | Commande |
|---|---|---|---|
| Tests unitaires Java | ML Kit → type, JSON de Gemini, corrections de l'équipe, modèle de secours, résumé en cache, constantes, modèles | **23 / 23** ✅ | `./gradlew testDebugUnitTest` |
| Tests des règles de sécurité | Qui peut lire et écrire quoi, sur l'émulateur Firestore local | **37 / 37** ✅ | `cd tests-regles` puis `npm test` |
| Lint | Erreurs Android courantes | **0 erreur** ✅ | `./gradlew lintDebug` |
| Parcours A à E sur l'APK signé | Ouvrier, Responsable, clôture, pilotage, SaaS | ✅ (voir `03_TESTS_V2.md`) | à la main |
| IA sur 16 vraies photos | Type, gravité, description | 15 ✅, 1 discutable | voir `04_EVAL_IA.md` |
| Décisions de l'IA en vrai | Actions correctives, résumé, apprentissage, cache | ✅ ; 1 bug trouvé et corrigé | section 6 |

Exemple de test unitaire, `app/src/test/java/com/safework/app/AIServiceTest.java` :
```java
@Test
public void gemini_valeursInconnues_restentNull() {
    AIService.Suggestion s = AIService.lireSuggestion("{\"type\":\"EXPLOSION\",\"gravite\":\"EXTREME\",\"confiance\":7}");
    assertNull("type inconnu : on garde la proposition ML Kit", s.type);
    assertEquals("confiance bornée entre 0 et 1", 1.0, s.confiance, 0.001);
}
```
**Voir ce que répond l'IA** pendant un test : branche le téléphone et lance `adb logcat -s AIService`.
On y lit le modèle utilisé, le temps de réponse et la réponse brute.

---

## 9. Lancer l'application

| Où | Comment |
|---|---|
| Émulateur, avec le vrai Firebase | Android Studio → Device Manager → ▶ Pixel 7, puis ▶ Run. Les 16 photos de test sont dans la galerie (album « SafeWork-Tests »). |
| Vrai téléphone | Copier `Bureau\SafeWork\SafeWork-final.apk` sur le téléphone, l'ouvrir, autoriser « installer des applis inconnues ». |
| Sans compte Firebase (démo locale) | `cd tests-regles` puis `npm run demo`, et lancer l'appli en debug avec `safework.useEmulators=true` (voir le README). |

Comptes de test du vrai Firebase : `chef.test@example.com` (Admin) et `ouvrier.test@example.com`.
Le mot de passe est dans `Bureau\SafeWork\SAUVEGARDE_IMPORTANTE\comptes-test.txt`.

---

## 10. Questions probables et réponses courtes

| Question | Réponse |
|---|---|
| Combien d'Activities ? | 10, toutes déclarées dans `AndroidManifest.xml`, une par écran, sans Fragments. |
| Quelle Activity démarre ? | `ConnexionActivity`, grâce à l'`intent-filter` MAIN + LAUNCHER. `SafeWorkApp` s'exécute avant. |
| Intent explicite ou implicite ? | Explicite : on nomme la classe (`new Intent(this, DetailIncidentActivity.class)`). Implicite : on demande une action et Android choisit l'appli (photo, dictée `RecognizerIntent`, carte `geo:`, partage `ACTION_SEND`). |
| Comment passer des données entre écrans ? | `putExtra(Constantes.EXTRA_INCIDENT_ID, id)` puis `getIntent().getStringExtra(…)`. On passe l'**identifiant** et l'écran relit l'incident en temps réel. |
| Comment récupérer un résultat (photo, permission) ? | `registerForActivityResult()` avec `TakePicture`, `PickVisualMedia`, `RequestMultiplePermissions`. |
| Pourquoi pas de ViewModel / Repository ? | Consigne du professeur : tout Firebase est dans `FirebaseConfig`, et les Activities l'appellent directement. C'est plus simple à suivre. |
| Comment une réponse Firebase revient à l'écran ? | Par l'interface `FirebaseConfig.Resultat<T>` : `succes(valeur)` ou `echec(message)`, appelée sur le fil principal. |
| Rôle de l'Adapter, du ViewHolder, du LayoutManager ? | L'Adapter relie les données aux lignes. Le ViewHolder garde les vues d'une ligne pour les réutiliser. Le LayoutManager dispose les lignes (ici `LinearLayoutManager`, vertical). |
| Où sont les Spinner ? | Type, gravité, zone (signalement) ; 6 filtres et tri (liste) ; « Assigné à » (détail) ; rôle (admin) ; période et zone (tableau de bord). Remplis par `UiUtils.remplirSpinner()` avec un `ArrayAdapter`. |
| Quels layouts ? | `LinearLayout` (presque tous), `RelativeLayout` (`view_entete`, `item_membre`), `ConstraintLayout` (`activity_connexion`, `item_incident`, `view_stepper`), plus `ScrollView`, `GridView`, `RecyclerView`. |
| Comment un document devient un objet Java ? | Firestore remplit les champs publics : `doc.toObject(Utilisateur.class)`. Il faut un constructeur vide ; `@DocumentId` donne l'identifiant, `@Exclude` ignore une méthode. |
| Comment fonctionne le temps réel ? | `addSnapshotListener` : Firestore rappelle l'écran à chaque changement. On l'ouvre dans `onStart()` et on le ferme dans `onStop()`. |
| Et sans réseau ? | Le cache hors-ligne de Firestore garde les lectures et les écritures, puis synchronise au retour du réseau. |
| Pourquoi les photos en Base64 dans Firestore ? | Cloud Storage demande le plan payant Blaze. La photo est réduite à 200 Ko maximum, dans une collection `photos` séparée pour que les listes restent légères (miniature de 20 Ko dans l'incident). |
| Qu'est-ce qu'un WriteBatch ? | Plusieurs écritures envoyées ensemble : soit tout est accepté, soit rien. Exemple : incident + photo + historique. Les règles vérifient le résultat final avec `getAfter()`. |
| Qu'est-ce qui protège la base ? | `firestore.rules`, vérifiées par Google pour chaque requête et testées par 37 tests. L'application ne peut pas les contourner. |
| Comment marchent les notifications appli fermée ? | L'appli appelle le Cloudflare Worker avec son jeton Firebase. Le Worker vérifie, trouve les destinataires et envoie via FCM. `NotificationService` affiche la notification. |
| Quelle IA ? | ML Kit Image Labeling (sur le téléphone, hors-ligne) + Gemini 3.5 Flash-Lite via Firebase AI Logic (niveau gratuit), avec Gemini 3.8 Flash en secours. |
| L'IA décide-t-elle seule ? | Non : elle pré-remplit des champs modifiables. Sous 0,5 de confiance, la gravité n'est pas pré-remplie. `valideParUtilisateur` trace la validation humaine. |
| Comment rendre l'IA plus précise sans payer ? | Échelle de gravité dans la consigne, 10 exemples de référence, et les 5 dernières corrections de l'équipe ajoutées à la consigne. Vérifié en vrai. |
| Et si le quota gratuit est épuisé ? | 20 analyses par jour et par téléphone, cache, modèle de secours, suggestions enregistrées ; sinon ML Kit et la saisie manuelle. |
| Comment l'APK est-il protégé ? | R8 (`isMinifyEnabled = true`), signature avec notre clé (`signingConfigs`), clé et mots de passe hors de Git. |
| Pourquoi pas de permission CAMERA ? | La photo est prise par l'application Appareil photo via un Intent `TakePicture` et un `FileProvider` : SafeWork n'a pas besoin d'accéder lui-même à la caméra. |
| Vue personnalisée ? | Le stepper (`view_stepper.xml`) est un layout simple, coloré par `UiUtils.afficherStepper()`. L'ancienne vue dessinée sur un `Canvas` a été retirée en V2 pour simplifier. |

---

## 11. Petit glossaire

| Mot | Explication simple |
|---|---|
| **Activity** | Un écran de l'application. |
| **Intent** | Le « message » qui ouvre un autre écran ou une autre application, et peut transmettre une information. |
| **Layout (XML)** | Le plan de l'écran : où sont les boutons, les textes, les images. |
| **ViewBinding** | Classe générée à partir d'un layout, pour accéder aux vues sans `findViewById`. |
| **RecyclerView / Adapter / ViewHolder** | Une liste qui défile ; la classe qui transforme chaque donnée en ligne ; l'objet qui garde les vues d'une ligne. |
| **Spinner** | Une liste déroulante. |
| **Firestore** | La base de données en ligne de Google, en collections et documents. |
| **Temps réel** | L'écran se met à jour seul quand la base change (`addSnapshotListener`). |
| **WriteBatch** | Plusieurs écritures « tout ou rien ». |
| **Règles Firestore** | Le « vigile » de la base : il accepte ou refuse chaque lecture et chaque écriture. |
| **Plan Spark** | L'offre gratuite de Firebase, sans carte bancaire. |
| **Base64** | Une image écrite sous forme de texte, pour la ranger dans Firestore. |
| **ML Kit** | IA de Google qui tourne sur le téléphone, sans internet. |
| **Gemini / Firebase AI Logic** | IA générative de Google ; le passage sécurisé vers elle, sans clé dans l'APK. |
| **Few-shot (exemples de référence)** | Donner à l'IA quelques exemples résolus pour qu'elle réponde de la même manière. |
| **Quota** | Le nombre d'utilisations gratuites autorisées par jour ou par minute. |
| **Cloudflare Worker** | Un mini-serveur gratuit dans le cloud, ici pour envoyer les notifications push. |
| **FCM** | Firebase Cloud Messaging : le service qui fait sonner le téléphone. |
| **PendingIntent** | Un Intent « en attente », déclenché plus tard, par exemple au toucher d'une notification. |
| **WorkManager** | Planifie une tâche en arrière-plan, même appli fermée. |
| **APK signé / R8** | Le fichier d'installation, signé avec notre clé ; l'outil qui réduit et protège le code. |
| **EPI** | Équipement de protection individuelle : casque, gants, lunettes, masque… |
