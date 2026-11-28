package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.safework.app.data.enums.Role;
import com.safework.app.data.enums.Statut;
import com.safework.app.data.enums.StatutAction;
import com.safework.app.data.model.ActionCorrective;
import com.safework.app.data.model.HistoriqueStatut;
import com.safework.app.data.model.Incident;
import com.safework.app.data.model.Invitation;
import com.safework.app.data.model.Utilisateur;

import org.junit.Test;

import java.util.Date;

/** Modèles Firestore : valeurs par défaut et méthodes métier. */
public class ModelesTest {
    private static final long MINUTE = 60_000L;
    private static final Date T0 = new Date(1_800_000_000_000L);

    @Test
    public void incident_parDefautOuvertEtNonValide() {
        Incident i = new Incident();
        assertEquals(Statut.OUVERT, i.statutEnum());
        assertFalse(i.estClos());
        assertFalse(i.valideParUtilisateur);
        assertTrue(i.labelsIA.isEmpty());
    }

    @Test
    public void incident_dureeDeResolution() {
        Date cloture = new Date(T0.getTime() + 90 * MINUTE + 30_000);
        assertEquals(Long.valueOf(90), Incident.calculerDureeMinutes(T0, cloture));
        assertEquals(Long.valueOf(0), Incident.calculerDureeMinutes(cloture, T0));
        assertNull(Incident.calculerDureeMinutes(null, cloture));
        assertNull(Incident.calculerDureeMinutes(T0, null));
    }

    @Test
    public void invitation_validite() {
        Date demain = new Date(T0.getTime() + 24 * 60 * MINUTE);
        Invitation inv = new Invitation(Role.RESPONSABLE, "admin1", demain, 2);
        assertEquals(Role.RESPONSABLE, inv.roleEnum());
        assertTrue(inv.estUtilisable(T0));

        inv.utilisations = 2;
        assertFalse("quota atteint", inv.estUtilisable(T0));

        inv.utilisations = 0;
        assertFalse("expirée", inv.estUtilisable(new Date(demain.getTime() + 1)));
        assertFalse(inv.estUtilisable(null));
    }

    @Test
    public void action_retardEtCloture() {
        ActionCorrective a = new ActionCorrective();
        a.echeance = T0;
        assertEquals(StatutAction.A_FAIRE, a.statutEnum());
        assertTrue(a.estEnRetard(new Date(T0.getTime() + MINUTE)));
        assertFalse(a.estEnRetard(new Date(T0.getTime() - MINUTE)));
        assertFalse("sans preuve, pas de clôture", a.permetCloture());

        a.statut = StatutAction.TERMINEE.name();
        assertFalse("terminée mais sans preuve", a.permetCloture());
        assertFalse("une action terminée n'est jamais en retard", a.estEnRetard(new Date(T0.getTime() + MINUTE)));

        a.preuvePhotoId = "photo123";
        assertTrue(a.permetCloture());
    }

    @Test
    public void utilisateur_prenomEtInitiale() {
        Utilisateur u = new Utilisateur();
        assertEquals("", u.prenom());
        assertEquals("?", u.initiale());
        u.nom = "  élodie   Martin ";
        assertEquals("élodie", u.prenom());
        assertEquals("É", u.initiale());
        u.role = "ADMIN";
        assertEquals(Role.ADMIN, u.roleEnum());
    }

    @Test
    public void historique_creationSansAncienStatut() {
        HistoriqueStatut h = new HistoriqueStatut(null, Statut.OUVERT, "u1", "Marc", null);
        assertNull(h.ancienStatut);
        assertEquals("OUVERT", h.nouveauStatut);
    }
}
