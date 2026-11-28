package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.safework.app.models.ActionCorrective;
import com.safework.app.models.Incident;
import com.safework.app.models.Invitation;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.DateUtils;

import org.junit.Test;

import java.util.Date;

/** Règles métier : cycle des statuts, rôles, modèles et dates (tests sans téléphone). */
public class ConstantesEtModelesTest {
    private static final long MINUTE = 60_000L;
    private static final Date T0 = new Date(1_800_000_000_000L);

    @Test
    public void cycleDesStatuts_uniquementVersLEtapeSuivante() {
        assertEquals("EN_TRAITEMENT", Constantes.statutSuivant("OUVERT"));
        assertEquals("CLOS", Constantes.statutSuivant("EN_TRAITEMENT"));
        assertNull(Constantes.statutSuivant("CLOS"));
        assertEquals(3, Constantes.STATUTS.length);
    }

    @Test
    public void roles_droits() {
        assertFalse(Constantes.peutGerer("OUVRIER"));
        assertTrue(Constantes.peutGerer("RESPONSABLE"));
        assertTrue(Constantes.peutGerer("ADMIN"));
        Utilisateur u = new Utilisateur();
        u.role = "ADMIN";
        assertTrue(u.estAdmin());
        assertTrue(u.estGestionnaire());
    }

    @Test
    public void position_dansLesSpinner() {
        assertEquals(3, Constantes.position(Constantes.GRAVITES, "CRITIQUE"));
        assertEquals(0, Constantes.position(Constantes.GRAVITES, "INCONNU"));
        assertEquals(4, Constantes.position(Constantes.TYPES, "EPI_MANQUANT"));
    }

    @Test
    public void normaliser_lesCodesDeLIA() {
        assertEquals("EPI_MANQUANT", Constantes.normaliser(Constantes.TYPES, " epi manquant "));
        assertEquals("CRITIQUE", Constantes.normaliser(Constantes.GRAVITES, "critique"));
        assertNull(Constantes.normaliser(Constantes.TYPES, "explosion"));
        assertNull(Constantes.normaliser(Constantes.TYPES, null));
    }

    @Test
    public void couleurs_desGravitesEtStatuts() {
        assertEquals(R.color.sw_gravite_critique, Constantes.couleurGravite("CRITIQUE"));
        assertEquals(R.color.sw_gravite_moyenne, Constantes.couleurGravite(null));
        assertEquals(R.color.sw_statut_clos, Constantes.couleurStatut("CLOS"));
        assertEquals(R.color.sw_statut_ouvert, Constantes.couleurStatut("OUVERT"));
    }

    @Test
    public void incident_dureeEtRetard() {
        assertEquals(90, Incident.dureeMinutes(T0, new Date(T0.getTime() + 90 * MINUTE + 30_000)));
        assertEquals(0, Incident.dureeMinutes(new Date(T0.getTime() + MINUTE), T0));
        assertEquals(0, Incident.dureeMinutes(null, T0));

        Incident i = new Incident();
        assertEquals("OUVERT", i.statut);
        i.echeanceAction = T0;
        assertTrue(i.estEnRetard(new Date(T0.getTime() + MINUTE)));
        assertFalse(i.estEnRetard(new Date(T0.getTime() - MINUTE)));
        i.statut = "CLOS";
        assertFalse("un incident clos n'est jamais en retard", i.estEnRetard(new Date(T0.getTime() + MINUTE)));
    }

    @Test
    public void action_clotureSeulementAvecPreuve() {
        ActionCorrective a = new ActionCorrective();
        assertFalse(a.permetCloture());
        a.statut = Constantes.ACTION_TERMINEE;
        assertFalse("terminée mais sans preuve", a.permetCloture());
        a.preuvePhotoId = "photo1";
        assertTrue(a.permetCloture());
    }

    @Test
    public void invitation_validite() {
        Invitation inv = new Invitation();
        inv.dateExpiration = new Date(T0.getTime() + 24 * 60 * MINUTE);
        inv.utilisationsMax = 2;
        assertTrue(inv.estUtilisable(T0));
        inv.utilisations = 2;
        assertFalse("quota atteint", inv.estUtilisable(T0));
        inv.utilisations = 0;
        assertFalse("expirée", inv.estUtilisable(new Date(inv.dateExpiration.getTime() + 1)));
    }

    @Test
    public void utilisateur_prenomEtInitiale() {
        Utilisateur u = new Utilisateur();
        assertEquals("?", u.initiale());
        u.nom = "  élodie   Martin ";
        assertEquals("élodie", u.prenom());
        assertEquals("É", u.initiale());
    }

    @Test
    public void dates_relativesEtDurees() {
        assertEquals("à l'instant", DateUtils.relative(T0, new Date(T0.getTime() + 10_000)));
        assertEquals("il y a 5 min", DateUtils.relative(T0, new Date(T0.getTime() + 5 * MINUTE)));
        assertEquals("il y a 2 h", DateUtils.relative(T0, new Date(T0.getTime() + 125 * MINUTE)));
        assertEquals("il y a 3 j", DateUtils.relative(T0, new Date(T0.getTime() + 3 * 24 * 60 * MINUTE)));
        assertEquals("en attente d'envoi", DateUtils.relative(null, T0));
        assertEquals("45 min", DateUtils.duree(45));
        assertEquals("13,5 h", DateUtils.duree(810));
    }
}
