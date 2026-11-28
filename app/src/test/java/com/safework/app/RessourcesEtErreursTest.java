package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.firebase.firestore.FirebaseFirestoreException;
import com.safework.app.util.FirebaseErreurs;
import com.safework.app.util.Resource;

import org.junit.Test;

/** Resource<T> et traduction des erreurs Firebase en français. */
public class RessourcesEtErreursTest {

    @Test
    public void resource_etats() {
        Resource<String> l = Resource.loading();
        assertTrue(l.isLoading());
        assertNull(l.data);

        Resource<String> s = Resource.success("ok");
        assertTrue(s.isSuccess());
        assertEquals("ok", s.data);

        Resource<String> e = Resource.error(R.string.erreur_reseau);
        assertTrue(e.isError());
        assertFalse(e.isSuccess());
        assertEquals(R.string.erreur_reseau, e.messageErreur);

        assertEquals("garde les données affichées", "x", Resource.loading("x").data);
    }

    @Test
    public void erreursAuth_traduites() {
        assertEquals(R.string.erreur_email_invalide, FirebaseErreurs.messageAuth("ERROR_INVALID_EMAIL"));
        assertEquals(R.string.erreur_identifiants, FirebaseErreurs.messageAuth("ERROR_WRONG_PASSWORD"));
        assertEquals(R.string.erreur_identifiants, FirebaseErreurs.messageAuth("ERROR_INVALID_CREDENTIAL"));
        assertEquals(R.string.erreur_email_utilise, FirebaseErreurs.messageAuth("ERROR_EMAIL_ALREADY_IN_USE"));
        assertEquals(R.string.erreur_mdp_faible, FirebaseErreurs.messageAuth("ERROR_WEAK_PASSWORD"));
        assertEquals(R.string.erreur_compte_desactive, FirebaseErreurs.messageAuth("ERROR_USER_DISABLED"));
        assertEquals(R.string.erreur_inconnue, FirebaseErreurs.messageAuth("ERROR_QUELCONQUE"));
        assertEquals(R.string.erreur_inconnue, FirebaseErreurs.messageAuth(null));
    }

    @Test
    public void erreursFirestore_traduites() {
        assertEquals(R.string.erreur_permission,
                FirebaseErreurs.messageFirestore(FirebaseFirestoreException.Code.PERMISSION_DENIED));
        assertEquals(R.string.erreur_reseau,
                FirebaseErreurs.messageFirestore(FirebaseFirestoreException.Code.UNAVAILABLE));
        assertEquals(R.string.erreur_quota,
                FirebaseErreurs.messageFirestore(FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED));
        assertEquals(R.string.erreur_introuvable,
                FirebaseErreurs.messageFirestore(FirebaseFirestoreException.Code.NOT_FOUND));
    }

    @Test
    public void erreurInconnue_messageGenerique() {
        assertEquals(R.string.erreur_inconnue, FirebaseErreurs.message(null));
        assertEquals(R.string.erreur_inconnue, FirebaseErreurs.message(new IllegalStateException("x")));
    }
}
