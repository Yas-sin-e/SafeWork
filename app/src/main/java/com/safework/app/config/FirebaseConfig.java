package com.safework.app.config;

import android.content.Context;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;
import com.safework.app.BuildConfig;
import com.safework.app.R;
import com.safework.app.models.ActionCorrective;
import com.safework.app.models.Entreprise;
import com.safework.app.models.HistoriqueStatut;
import com.safework.app.models.Incident;
import com.safework.app.models.Invitation;
import com.safework.app.models.Notification;
import com.safework.app.models.Utilisateur;
import com.safework.app.models.Zone;
import com.safework.app.utils.Constantes;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TOUT le code Firebase de l'application est ici : authentification et base de données Firestore
 * (plan Spark gratuit). Les Activities appellent ces méthodes et reçoivent le résultat
 * dans un {@link Resultat} : succes(valeur) ou echec(message en français).
 *
 * Structure Firestore :
 *   entreprises/{eid}               + zones, incidents (+ historique, actions), photos
 *   utilisateurs/{uid}              + tokens (appareils pour les notifications push)
 *   invitations/{code}              codes pour rejoindre une entreprise
 *   notifications/{uid}/items/{id}  notifications in-app
 */
public final class FirebaseConfig {
    private FirebaseConfig() { }

    private static final String TAG = "FirebaseConfig";
    /** Projet de démonstration de la Firebase Local Emulator Suite (gratuit, sans compte). */
    private static final String PROJET_DEMO = "demo-safework";
    /** Adresse de l'ordinateur vu depuis l'émulateur Android. */
    private static final String HOTE_EMULATEUR = "10.0.2.2";

    /** Réponse d'un appel Firebase. */
    public interface Resultat<T> {
        void succes(T valeur);
        void echec(String message);
    }

    /** Profil et entreprise de l'utilisateur connecté, gardés en mémoire pour tous les écrans. */
    public static Utilisateur utilisateur;
    public static Entreprise entreprise;

    private static Context appContext;

    // =====================================================================================
    // Initialisation
    // =====================================================================================

    /** Appelée une fois au démarrage (SafeWorkApp) : émulateurs en debug + cache hors-ligne. */
    public static void initialiser(Context context) {
        appContext = context.getApplicationContext();
        if (FirebaseApp.getApps(context).isEmpty()) {
            // Pas de google-services.json : on crée un projet de démonstration pour l'émulateur local
            FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
                    .setProjectId(PROJET_DEMO)
                    .setApplicationId("1:000000000000:android:0000000000000000")
                    .setApiKey("demo-cle-emulateur")
                    .build());
        }
        if (BuildConfig.USE_EMULATORS) {
            db().useEmulator(HOTE_EMULATEUR, 8080);
            auth().useEmulator(HOTE_EMULATEUR, 9099);
            Log.i(TAG, "Firebase Local Emulator Suite utilisée");
        }
        auth().setLanguageCode("fr");
    }

    public static FirebaseAuth auth() { return FirebaseAuth.getInstance(); }

    public static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    /** uid de l'utilisateur connecté, ou null. */
    public static String uid() {
        FirebaseUser u = auth().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    /** Identifiant de l'entreprise de l'utilisateur connecté. */
    public static String eid() { return utilisateur == null ? null : utilisateur.entrepriseId; }

    // Références des collections
    private static DocumentReference docEntreprise(String eid) { return db().collection("entreprises").document(eid); }
    private static CollectionReference zones(String eid) { return docEntreprise(eid).collection("zones"); }
    private static CollectionReference incidents(String eid) { return docEntreprise(eid).collection("incidents"); }
    private static CollectionReference photos(String eid) { return docEntreprise(eid).collection("photos"); }
    private static DocumentReference docUtilisateur(String uid) { return db().collection("utilisateurs").document(uid); }
    private static CollectionReference notifications(String uid) {
        return db().collection("notifications").document(uid).collection("items");
    }
    private static DocumentReference docAction(String eid, String incidentId) {
        return incidents(eid).document(incidentId).collection("actions").document("principale");
    }
    private static DocumentReference docHistorique(String eid, String incidentId, String statut) {
        return incidents(eid).document(incidentId).collection("historique").document(statut);
    }

    // =====================================================================================
    // Authentification
    // =====================================================================================

    /** Connexion par e-mail et mot de passe. */
    public static void connexion(String email, String motDePasse, Resultat<Void> r) {
        auth().signInWithEmailAndPassword(email.trim(), motDePasse)
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Crée le compte Firebase Auth et enregistre le nom complet. */
    public static void inscription(String nom, String email, String motDePasse, Resultat<Void> r) {
        auth().createUserWithEmailAndPassword(email.trim(), motDePasse)
                .onSuccessTask(res -> res.getUser().updateProfile(
                        new UserProfileChangeRequest.Builder().setDisplayName(nom.trim()).build()))
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Envoie l'e-mail de réinitialisation du mot de passe. */
    public static void motDePasseOublie(String email, Resultat<Void> r) {
        auth().sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Déconnexion : on retire aussi le jeton de notification de cet appareil. */
    public static void deconnexion() {
        NotificationService.supprimerJetonCourant();
        utilisateur = null;
        entreprise = null;
        auth().signOut();
    }

    /**
     * Relit le profil (utilisateurs/{uid}) et l'entreprise de l'utilisateur connecté.
     * Renvoie null si le compte existe mais n'a pas encore rejoint d'entreprise.
     */
    public static void chargerProfil(Resultat<Utilisateur> r) {
        String uid = uid();
        if (uid == null) {
            r.echec(appContext.getString(R.string.erreur_non_connecte));
            return;
        }

        // Démarrage rapide (comme Instagram) : d'abord le profil déjà gardé sur le téléphone
        // (instantané, et ça marche sans réseau), puis le serveur en arrière-plan pour avoir le rôle
        // et l'entreprise à jour. La sécurité ne change pas : les règles Firestore vérifient toujours
        // le rôle et le compte actif côté serveur.
        docUtilisateur(uid).get(Source.CACHE).addOnCompleteListener(cache -> {
            if (cache.isSuccessful() && cache.getResult() != null && cache.getResult().exists()) {
                lireProfil(cache.getResult(), Source.CACHE, r);
                lireProfilServeur(uid, SILENCIEUX); // rafraîchissement discret
            } else {
                lireProfilServeur(uid, r);          // premier lancement : rien en cache
            }
        });
    }

    /** Ne fait rien : pour le rafraîchissement en arrière-plan du profil. */
    private static final Resultat<Utilisateur> SILENCIEUX = new Resultat<Utilisateur>() {
        @Override public void succes(Utilisateur u) { }
        @Override public void echec(String message) { }
    };

    /** Lit le profil sur le serveur (ou dans le cache si le téléphone est hors-ligne). */
    private static void lireProfilServeur(String uid, Resultat<Utilisateur> r) {
        docUtilisateur(uid).get()
                .addOnSuccessListener(doc -> lireProfil(doc, Source.DEFAULT, r))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Transforme le document en Utilisateur, puis charge son entreprise depuis la même source. */
    private static void lireProfil(DocumentSnapshot doc, Source source, Resultat<Utilisateur> r) {
        Utilisateur u = doc.exists() ? doc.toObject(Utilisateur.class) : null;
        if (u == null) {
            r.succes(null);
            return;
        }

        if (!u.actif) {
            r.echec(appContext.getString(R.string.erreur_compte_desactive));
            return;
        }
        utilisateur = u;

        docEntreprise(u.entrepriseId).get(source).addOnSuccessListener(e -> {
            entreprise = e.toObject(Entreprise.class);
            r.succes(u);
        }).addOnFailureListener(e -> {
            // Entreprise absente du cache : on la demande au serveur
            if (source == Source.CACHE) {
                docEntreprise(u.entrepriseId).get().addOnSuccessListener(d -> {
                    entreprise = d.toObject(Entreprise.class);
                    r.succes(u);
                }).addOnFailureListener(e2 -> r.echec(messageErreur(e2)));
            } else {
                r.echec(messageErreur(e));
            }
        });
    }

    /** Suppression du compte (RGPD) : profil, jetons et notifications, puis le compte Firebase Auth. */
    public static void supprimerCompte(Resultat<Void> r) {
        String uid = uid();
        FirebaseUser compte = auth().getCurrentUser();
        if (uid == null || compte == null) { r.echec(appContext.getString(R.string.erreur_non_connecte)); return; }
        WriteBatch batch = db().batch();
        notifications(uid).get().continueWithTask(t -> {
            for (QueryDocumentSnapshot d : t.getResult()) batch.delete(d.getReference());
            return docUtilisateur(uid).collection("tokens").get();
        }).continueWithTask(t -> {
            for (QueryDocumentSnapshot d : t.getResult()) batch.delete(d.getReference());
            batch.delete(docUtilisateur(uid));
            return batch.commit();
        }).continueWithTask(t -> compte.delete())
                .addOnSuccessListener(x -> { utilisateur = null; entreprise = null; r.succes(null); })
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    // =====================================================================================
    // Entreprise : créer, rejoindre, zones, invitations, membres
    // =====================================================================================

    /** Crée l'entreprise et le profil ADMIN dans une seule écriture groupée (vérifiée par les règles). */
    public static void creerEntreprise(String nom, String secteur, Resultat<Void> r) {
        FirebaseUser compte = auth().getCurrentUser();
        if (compte == null) { r.echec(appContext.getString(R.string.erreur_non_connecte)); return; }
        DocumentReference refEntreprise = db().collection("entreprises").document();

        Map<String, Object> e = new HashMap<>();
        e.put("nom", nom.trim());
        e.put("secteur", secteur.trim());
        e.put("plan", "GRATUIT");
        e.put("adminId", compte.getUid());
        e.put("dateCreation", FieldValue.serverTimestamp());

        WriteBatch batch = db().batch();
        batch.set(refEntreprise, e);
        batch.set(docUtilisateur(compte.getUid()), profil(compte, Constantes.ROLE_ADMIN, refEntreprise.getId(), null));
        batch.commit()
                // Une première zone pour pouvoir signaler tout de suite (l'admin en ajoute d'autres)
                .onSuccessTask(x -> zones(refEntreprise.getId()).add(new Zone(appContext.getString(R.string.zone_par_defaut))))
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(ex -> r.echec(messageErreur(ex)));
    }

    /** Rejoint une entreprise avec un code d'invitation : le rôle vient du code, pas de l'utilisateur. */
    public static void rejoindreEntreprise(String code, Resultat<Void> r) {
        FirebaseUser compte = auth().getCurrentUser();
        if (compte == null) { r.echec(appContext.getString(R.string.erreur_non_connecte)); return; }
        String codePropre = code.trim().toUpperCase(java.util.Locale.ROOT);
        DocumentReference refCode = db().collection("invitations").document(codePropre);
        refCode.get().addOnSuccessListener(doc -> {
            Invitation inv = doc.toObject(Invitation.class);
            if (inv == null || !inv.estUtilisable(new Date())) {
                r.echec(appContext.getString(R.string.erreur_code_invalide));
                return;
            }
            WriteBatch batch = db().batch();
            batch.set(docUtilisateur(compte.getUid()), profil(compte, inv.role, inv.entrepriseId, codePropre));
            batch.update(refCode, "utilisations", inv.utilisations + 1);
            batch.commit().addOnSuccessListener(x -> r.succes(null))
                    .addOnFailureListener(e -> r.echec(messageErreur(e)));
        }).addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Contenu du document utilisateurs/{uid} à sa création. */
    private static Map<String, Object> profil(FirebaseUser compte, String role, String eid, String code) {
        Map<String, Object> u = new HashMap<>();
        u.put("nom", compte.getDisplayName() == null ? "" : compte.getDisplayName());
        u.put("email", compte.getEmail());
        u.put("role", role);
        u.put("entrepriseId", eid);
        u.put("actif", true);
        u.put("dateInscription", FieldValue.serverTimestamp());
        if (code != null) u.put("codeInvitationUtilise", code);
        return u;
    }

    /** Écoute en temps réel les zones actives de l'entreprise. */
    public static ListenerRegistration ecouterZones(Resultat<List<Zone>> r) {
        return zones(eid()).whereEqualTo("actif", true).addSnapshotListener((snap, e) -> {
            if (e != null) r.echec(messageErreur(e));
            else if (snap != null) r.succes(snap.toObjects(Zone.class));
        });
    }

    /** Ajoute une zone (Admin). */
    public static void ajouterZone(String nom, Resultat<Void> r) {
        zones(eid()).add(new Zone(nom.trim()))
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Désactive une zone (Admin) : elle disparaît des listes mais les anciens incidents la gardent. */
    public static void desactiverZone(String zoneId, Resultat<Void> r) {
        zones(eid()).document(zoneId).update("actif", false)
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Crée un code d'invitation valable 7 jours, 5 utilisations, pour un rôle donné (Admin). */
    public static void creerInvitation(String role, Resultat<String> r) {
        String code = genererCode();
        Calendar fin = Calendar.getInstance();
        fin.add(Calendar.DAY_OF_YEAR, 7);
        Map<String, Object> inv = new HashMap<>();
        inv.put("entrepriseId", eid());
        inv.put("role", role);
        inv.put("creePar", uid());
        inv.put("dateExpiration", new Timestamp(fin.getTime()));
        inv.put("utilisationsMax", 5);
        inv.put("utilisations", 0);
        db().collection("invitations").document(code).set(inv)
                .addOnSuccessListener(x -> r.succes(code))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Code de 8 caractères faciles à lire (sans 0/O ni 1/I). */
    static String genererCode() {
        String lettres = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom alea = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) sb.append(lettres.charAt(alea.nextInt(lettres.length())));
        return sb.toString();
    }

    /** Écoute les membres de l'entreprise (Admin, et liste « Assigné à »). */
    public static ListenerRegistration ecouterMembres(Resultat<List<Utilisateur>> r) {
        return db().collection("utilisateurs").whereEqualTo("entrepriseId", eid())
                .addSnapshotListener((snap, e) -> {
                    if (e != null) r.echec(messageErreur(e));
                    else if (snap != null) r.succes(snap.toObjects(Utilisateur.class));
                });
    }

    /** Change le rôle ou active/désactive un membre (Admin). */
    public static void modifierMembre(String uid, String role, boolean actif, Resultat<Void> r) {
        docUtilisateur(uid).update("role", role, "actif", actif)
                .addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Enregistre le résumé IA du tableau de bord dans l'entreprise (cache de 24 h). */
    public static void enregistrerResumeIA(String texte) {
        if (entreprise != null) { entreprise.resumeIA = texte; entreprise.dateResumeIA = new Date(); }
        docEntreprise(eid()).update("resumeIA", texte, "dateResumeIA", FieldValue.serverTimestamp());
    }

    // =====================================================================================
    // Incidents
    // =====================================================================================

    /**
     * Enregistre un nouveau signalement : photo, incident et 1re ligne d'historique dans un seul batch.
     * Hors-ligne, Firestore garde le batch et l'envoie au retour du réseau : on répond donc tout de suite.
     * @return l'identifiant du nouvel incident
     */
    public static String ajouterIncident(Incident incident, String photoBase64) {
        DocumentReference ref = incidents(eid()).document();
        WriteBatch batch = db().batch();
        if (photoBase64 != null) {
            DocumentReference refPhoto = photos(eid()).document();
            batch.set(refPhoto, photo(photoBase64, ref.getId(), "INCIDENT"));
            incident.photoId = refPhoto.getId();
        }
        incident.entrepriseId = eid();
        incident.statut = Constantes.STATUT_OUVERT;
        incident.auteurId = uid();
        incident.auteurNom = utilisateur.nom;
        batch.set(ref, incident);
        batch.set(docHistorique(eid(), ref.getId(), Constantes.STATUT_OUVERT),
                new HistoriqueStatut(null, Constantes.STATUT_OUVERT, uid(), utilisateur.nom, null));
        batch.commit().addOnFailureListener(e -> Log.e(TAG, "Signalement refusé", e));
        notifierResponsables(ref.getId(), appContext.getString(R.string.notif_nouvel_incident_titre),
                appContext.getString(R.string.notif_nouvel_incident_message, incident.zoneNom));
        return ref.getId();
    }

    private static Map<String, Object> photo(String base64, String incidentId, String type) {
        Map<String, Object> p = new HashMap<>();
        p.put("base64", base64);
        p.put("incidentId", incidentId);
        p.put("auteurId", uid());
        p.put("type", type);
        p.put("dateCreation", FieldValue.serverTimestamp());
        return p;
    }

    /** Lit le texte Base64 d'une photo. */
    public static void chargerPhoto(String photoId, Resultat<String> r) {
        photos(eid()).document(photoId).get()
                .addOnSuccessListener(d -> r.succes(d.getString("base64")))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /**
     * Écoute en temps réel les derniers incidents de l'entreprise (du plus récent au plus ancien).
     * Les filtres (statut, gravité, zone, type, recherche) sont appliqués dans la liste,
     * ce qui évite d'avoir besoin d'index composites dans Firestore.
     * @param limite nombre maximum d'incidents (pagination par 20 pour économiser le quota gratuit)
     */
    public static ListenerRegistration ecouterIncidents(int limite, Resultat<List<Incident>> r) {
        return incidents(eid()).orderBy("dateCreation", Query.Direction.DESCENDING).limit(limite)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) r.echec(messageErreur(e));
                    else if (snap != null) r.succes(snap.toObjects(Incident.class));
                });
    }

    /** Écoute les incidents pas encore clos (carte « Vue Responsable » de l'accueil). */
    public static ListenerRegistration ecouterIncidentsNonClos(Resultat<List<Incident>> r) {
        return incidents(eid())
                .whereIn("statut", Arrays.asList(Constantes.STATUT_OUVERT, Constantes.STATUT_EN_TRAITEMENT))
                .limit(200)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) r.echec(messageErreur(e));
                    else if (snap != null) r.succes(snap.toObjects(Incident.class));
                });
    }

    /** Lit les incidents créés depuis une date (tableau de bord). */
    public static void chargerIncidentsDepuis(Date debut, Resultat<List<Incident>> r) {
        Query q = incidents(eid()).orderBy("dateCreation", Query.Direction.DESCENDING).limit(500);
        if (debut != null) q = q.whereGreaterThanOrEqualTo("dateCreation", debut);
        q.get().addOnSuccessListener(s -> r.succes(s.toObjects(Incident.class)))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /**
     * Lit les derniers incidents de l'entreprise une seule fois (pas d'écoute) : sert à l'IA
     * pour retrouver les corrections faites par l'équipe. 20 lectures au plus par formulaire ouvert.
     */
    public static void chargerIncidentsRecents(int limite, Resultat<List<Incident>> r) {
        incidents(eid()).orderBy("dateCreation", Query.Direction.DESCENDING).limit(limite).get()
                .addOnSuccessListener(s -> r.succes(s.toObjects(Incident.class)))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Écoute un incident (écran Détail). */
    public static ListenerRegistration ecouterIncident(String id, Resultat<Incident> r) {
        return incidents(eid()).document(id).addSnapshotListener((d, e) -> {
            if (e != null) r.echec(messageErreur(e));
            else if (d != null && d.exists()) r.succes(d.toObject(Incident.class));
            else r.echec(appContext.getString(R.string.erreur_introuvable));
        });
    }

    /** Écoute l'historique des statuts d'un incident, dans l'ordre chronologique. */
    public static ListenerRegistration ecouterHistorique(String id, Resultat<List<HistoriqueStatut>> r) {
        return incidents(eid()).document(id).collection("historique").orderBy("date")
                .addSnapshotListener((snap, e) -> {
                    if (e != null) r.echec(messageErreur(e));
                    else if (snap != null) r.succes(snap.toObjects(HistoriqueStatut.class));
                });
    }

    /** Écoute l'action corrective d'un incident (null s'il n'y en a pas encore). */
    public static ListenerRegistration ecouterAction(String id, Resultat<ActionCorrective> r) {
        return docAction(eid(), id).addSnapshotListener((d, e) -> {
            if (e != null) r.echec(messageErreur(e));
            else r.succes(d != null && d.exists() ? d.toObject(ActionCorrective.class) : null);
        });
    }

    /** Enregistre la suggestion d'action de l'IA, pour ne pas rappeler Gemini à chaque ouverture. */
    public static void enregistrerSuggestionIA(String incidentId, String texte) {
        incidents(eid()).document(incidentId).update("suggestionIA", texte, "dateMiseAJour", FieldValue.serverTimestamp());
    }

    /**
     * Enregistre l'action corrective (assigné, échéance, description).
     * Si l'incident est encore « Ouvert », il passe « En traitement » dans le même batch, avec son historique.
     */
    public static void enregistrerAction(Incident incident, ActionCorrective action, Resultat<Void> r) {
        WriteBatch batch = db().batch();
        Map<String, Object> a = new HashMap<>();
        a.put("description", action.description);
        a.put("assigneA", action.assigneA);
        a.put("assigneNom", action.assigneNom);
        a.put("echeance", action.echeance);
        a.put("statut", action.statut);
        if (action.dateCreation == null) a.put("dateCreation", FieldValue.serverTimestamp());
        batch.set(docAction(eid(), incident.id), a, SetOptions.merge());

        Map<String, Object> maj = new HashMap<>();
        maj.put("echeanceAction", action.echeance);
        maj.put("responsableId", uid());
        maj.put("dateMiseAJour", FieldValue.serverTimestamp());
        if (Constantes.STATUT_OUVERT.equals(incident.statut)) {
            maj.put("statut", Constantes.STATUT_EN_TRAITEMENT);
            batch.set(docHistorique(eid(), incident.id, Constantes.STATUT_EN_TRAITEMENT),
                    new HistoriqueStatut(incident.statut, Constantes.STATUT_EN_TRAITEMENT, uid(), utilisateur.nom, null));
        }
        batch.update(incidents(eid()).document(incident.id), maj);
        batch.commit().addOnSuccessListener(x -> {
            notifierAuteur(incident, R.string.notif_statut_en_traitement);
            notifierUtilisateur(action.assigneA, appContext.getString(R.string.notif_action_titre),
                    appContext.getString(R.string.notif_action_message, incident.zoneNom), incident.id);
            WorkerConfig.notifier("ACTION_ASSIGNEE", eid(), incident.id);
            r.succes(null);
        }).addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /**
     * Ajoute la photo de preuve et marque l'action « Terminée ».
     * Si une preuve existait déjà, elle est supprimée dans le même batch : pas de photo inutile
     * qui resterait dans la base (les règles n'autorisent que la suppression d'une preuve remplacée).
     * @param anciennePreuveId identifiant de la preuve précédente, ou null s'il n'y en a pas
     */
    public static void ajouterPreuve(Incident incident, String anciennePreuveId, String base64, Resultat<Void> r) {
        DocumentReference refPhoto = photos(eid()).document();
        WriteBatch batch = db().batch();
        batch.set(refPhoto, photo(base64, incident.id, "PREUVE"));
        if (anciennePreuveId != null) batch.delete(photos(eid()).document(anciennePreuveId));
        Map<String, Object> a = new HashMap<>();
        a.put("preuvePhotoId", refPhoto.getId());
        a.put("statut", Constantes.ACTION_TERMINEE);
        a.put("dateRealisation", FieldValue.serverTimestamp());
        batch.set(docAction(eid(), incident.id), a, SetOptions.merge());
        batch.commit().addOnSuccessListener(x -> r.succes(null))
                .addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    /** Clôture l'incident : statut CLOS, date, durée de résolution et historique, dans un seul batch. */
    public static void cloturer(Incident incident, String commentaire, Resultat<Void> r) {
        Date maintenant = new Date();
        Map<String, Object> maj = new HashMap<>();
        maj.put("statut", Constantes.STATUT_CLOS);
        maj.put("dateCloture", maintenant);
        maj.put("dureeResolutionMinutes", Incident.dureeMinutes(incident.dateCreation, maintenant));
        maj.put("dateMiseAJour", FieldValue.serverTimestamp());
        WriteBatch batch = db().batch();
        batch.update(incidents(eid()).document(incident.id), maj);
        batch.set(docHistorique(eid(), incident.id, Constantes.STATUT_CLOS),
                new HistoriqueStatut(incident.statut, Constantes.STATUT_CLOS, uid(), utilisateur.nom, commentaire));
        batch.commit().addOnSuccessListener(x -> {
            notifierAuteur(incident, R.string.notif_statut_clos);
            r.succes(null);
        }).addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    // =====================================================================================
    // Notifications in-app (+ push via le Cloudflare Worker)
    // =====================================================================================

    /** Nouvel incident : prévient tous les responsables et admins de l'entreprise. */
    private static void notifierResponsables(String incidentId, String titre, String message) {
        db().collection("utilisateurs").whereEqualTo("entrepriseId", eid())
                .whereIn("role", Arrays.asList(Constantes.ROLE_RESPONSABLE, Constantes.ROLE_ADMIN))
                .get().addOnSuccessListener(s -> {
                    for (QueryDocumentSnapshot d : s) {
                        if (!d.getId().equals(uid())) notifierUtilisateur(d.getId(), titre, message, incidentId);
                    }
                });
        WorkerConfig.notifier("NOUVEL_INCIDENT", eid(), incidentId);
    }

    /** Changement de statut : prévient l'ouvrier qui a fait le signalement. */
    private static void notifierAuteur(Incident incident, int messageRes) {
        notifierUtilisateur(incident.auteurId, appContext.getString(R.string.notif_statut_titre),
                appContext.getString(messageRes), incident.id);
        WorkerConfig.notifier("CHANGEMENT_STATUT", eid(), incident.id);
    }

    /** Écrit une notification in-app pour un utilisateur (sauf pour soi-même). */
    private static void notifierUtilisateur(String destinataire, String titre, String message, String incidentId) {
        if (destinataire == null || destinataire.equals(uid())) return;
        notifications(destinataire).add(new Notification(titre, message, eid(), incidentId));
    }

    /** Écoute les notifications de l'utilisateur connecté (les plus récentes d'abord). */
    public static ListenerRegistration ecouterNotifications(Resultat<List<Notification>> r) {
        return notifications(uid()).orderBy("date", Query.Direction.DESCENDING).limit(50)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) r.echec(messageErreur(e));
                    else if (snap != null) r.succes(snap.toObjects(Notification.class));
                });
    }

    /** Écoute seulement le nombre de notifications non lues (badge de la cloche). */
    public static ListenerRegistration ecouterNonLues(Resultat<Integer> r) {
        return notifications(uid()).whereEqualTo("lue", false).limit(99)
                .addSnapshotListener((snap, e) -> {
                    if (snap != null) r.succes(snap.size());
                });
    }

    public static void marquerLue(String notificationId) {
        notifications(uid()).document(notificationId).update("lue", true);
    }

    /** Passe toutes les notifications non lues à « lue ». */
    public static void toutMarquerLu(List<Notification> liste) {
        WriteBatch batch = db().batch();
        for (Notification n : liste) {
            if (!n.lue) batch.update(notifications(uid()).document(n.id), "lue", true);
        }
        batch.commit();
    }

    /** Enregistre le jeton FCM de cet appareil (un utilisateur peut avoir plusieurs téléphones). */
    static void enregistrerJeton(String jeton) {
        if (uid() == null) return;
        Map<String, Object> t = new HashMap<>();
        t.put("plateforme", "android");
        t.put("dateMiseAJour", FieldValue.serverTimestamp());
        docUtilisateur(uid()).collection("tokens").document(jeton).set(t);
    }

    static void supprimerJeton(String jeton) {
        if (uid() != null) docUtilisateur(uid()).collection("tokens").document(jeton).delete();
    }

    /** Liste des actions en retard du responsable connecté (rappel quotidien WorkManager). */
    public static void chargerEcheancesDepassees(Resultat<List<Incident>> r) {
        incidents(eid()).whereEqualTo("responsableId", uid()).get().addOnSuccessListener(s -> {
            List<Incident> enRetard = new ArrayList<>();
            Date maintenant = new Date();
            for (Incident i : s.toObjects(Incident.class)) if (i.estEnRetard(maintenant)) enRetard.add(i);
            r.succes(enRetard);
        }).addOnFailureListener(e -> r.echec(messageErreur(e)));
    }

    // =====================================================================================
    // Messages d'erreur en français
    // =====================================================================================

    /** Traduit une erreur Firebase en message compréhensible. */
    public static String messageErreur(Exception e) {
        Log.w(TAG, "Erreur Firebase", e);
        int res = R.string.erreur_inconnue;
        if (e instanceof FirebaseNetworkException) res = R.string.erreur_reseau;
        else if (e instanceof FirebaseTooManyRequestsException) res = R.string.erreur_trop_de_tentatives;
        else if (e instanceof FirebaseAuthRecentLoginRequiredException) res = R.string.erreur_reconnexion;
        else if (e instanceof FirebaseAuthException) res = messageAuth(((FirebaseAuthException) e).getErrorCode());
        else if (e instanceof FirebaseFirestoreException) {
            switch (((FirebaseFirestoreException) e).getCode()) {
                case PERMISSION_DENIED:
                case UNAUTHENTICATED: res = R.string.erreur_permission; break;
                case UNAVAILABLE:
                case DEADLINE_EXCEEDED: res = R.string.erreur_reseau; break;
                case RESOURCE_EXHAUSTED: res = R.string.erreur_quota; break;
                case NOT_FOUND: res = R.string.erreur_introuvable; break;
                default: break;
            }
        }
        return appContext.getString(res);
    }

    /** Codes d'erreur de Firebase Authentication. */
    static int messageAuth(String code) {
        if (code == null) return R.string.erreur_inconnue;
        switch (code) {
            case "ERROR_INVALID_EMAIL": return R.string.erreur_email_invalide;
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_USER_NOT_FOUND": return R.string.erreur_identifiants;
            case "ERROR_EMAIL_ALREADY_IN_USE": return R.string.erreur_email_utilise;
            case "ERROR_WEAK_PASSWORD": return R.string.erreur_mdp_faible;
            case "ERROR_USER_DISABLED": return R.string.erreur_compte_desactive;
            case "ERROR_REQUIRES_RECENT_LOGIN": return R.string.erreur_reconnexion;
            default: return R.string.erreur_inconnue;
        }
    }
}
