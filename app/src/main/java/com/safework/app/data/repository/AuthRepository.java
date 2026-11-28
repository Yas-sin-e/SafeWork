package com.safework.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.safework.app.data.model.Utilisateur;
import com.safework.app.data.remote.FirebaseProvider;
import com.safework.app.util.FirestoreLiveData;
import com.safework.app.util.Resource;
import com.safework.app.util.TaskLiveData;

/**
 * Authentification e-mail / mot de passe et profil de l'utilisateur connecté.
 * La création du document utilisateurs/{uid} (rôle + entreprise) se fait dans EntrepriseRepository,
 * par batch validé par firestore.rules : jamais ici, pour que le rôle ne soit pas choisi librement.
 */
public class AuthRepository {
    private final FirebaseAuth auth;
    private final FirestoreChemins chemins;

    public AuthRepository() {
        this(FirebaseProvider.auth(), new FirestoreChemins(FirebaseProvider.db()));
    }

    public AuthRepository(@NonNull FirebaseAuth auth, @NonNull FirestoreChemins chemins) {
        this.auth = auth;
        this.chemins = chemins;
    }

    @Nullable public FirebaseUser utilisateurCourant() { return auth.getCurrentUser(); }

    public boolean estConnecte() { return auth.getCurrentUser() != null; }

    public LiveData<Resource<com.google.firebase.auth.AuthResult>> connexion(String email, String motDePasse) {
        return TaskLiveData.depuis(auth.signInWithEmailAndPassword(email.trim(), motDePasse));
    }

    /** Crée le compte Firebase Auth et enregistre le nom complet. */
    public LiveData<Resource<Void>> inscription(String nomComplet, String email, String motDePasse) {
        return TaskLiveData.depuis(auth.createUserWithEmailAndPassword(email.trim(), motDePasse)
                .onSuccessTask(r -> r.getUser().updateProfile(
                        new UserProfileChangeRequest.Builder().setDisplayName(nomComplet.trim()).build())));
    }

    public LiveData<Resource<Void>> reinitialiserMotDePasse(String email) {
        auth.setLanguageCode("fr");
        return TaskLiveData.depuis(auth.sendPasswordResetEmail(email.trim()));
    }

    /** Profil temps réel de l'utilisateur connecté (data == null : pas encore d'entreprise). */
    public LiveData<Resource<Utilisateur>> profil(@NonNull String uid) {
        return FirestoreLiveData.document(chemins.utilisateur(uid), Utilisateur.class);
    }

    public void deconnexion() { auth.signOut(); }
}
