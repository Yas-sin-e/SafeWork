package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.safework.app.data.enums.Gravite;
import com.safework.app.data.enums.Role;
import com.safework.app.data.enums.Statut;
import com.safework.app.data.enums.StatutAction;
import com.safework.app.data.enums.TypeDanger;

import org.junit.Test;

/** Règles métier portées par les énumérations. */
public class EnumsTest {

    @Test
    public void cycleDesStatuts_seulementVersLEtapeSuivante() {
        assertEquals(Statut.EN_TRAITEMENT, Statut.OUVERT.suivant());
        assertEquals(Statut.CLOS, Statut.EN_TRAITEMENT.suivant());
        assertNull(Statut.CLOS.suivant());

        assertTrue(Statut.OUVERT.peutPasserA(Statut.EN_TRAITEMENT));
        assertTrue(Statut.EN_TRAITEMENT.peutPasserA(Statut.CLOS));
        assertFalse("pas de saut d'étape", Statut.OUVERT.peutPasserA(Statut.CLOS));
        assertFalse("pas de retour en arrière", Statut.CLOS.peutPasserA(Statut.OUVERT));
        assertFalse(Statut.EN_TRAITEMENT.peutPasserA(Statut.EN_TRAITEMENT));
        assertFalse(Statut.OUVERT.peutPasserA(null));
    }

    @Test
    public void statuts_exactementTroisEtapesDansLOrdre() {
        assertEquals(3, Statut.values().length);
        assertEquals(Statut.OUVERT, Statut.values()[0]);
        assertEquals(Statut.CLOS, Statut.values()[2]);
    }

    @Test
    public void roles_droits() {
        assertFalse(Role.OUVRIER.peutGererIncidents());
        assertTrue(Role.RESPONSABLE.peutGererIncidents());
        assertTrue(Role.ADMIN.peutGererIncidents());
        assertFalse(Role.RESPONSABLE.peutAdministrer());
        assertTrue(Role.ADMIN.peutAdministrer());
    }

    @Test
    public void lectureTolerante_desCodes() {
        assertEquals(TypeDanger.EPI_MANQUANT, TypeDanger.depuis(" epi manquant "));
        assertEquals(TypeDanger.EPI_MANQUANT, TypeDanger.depuis("EPI-MANQUANT"));
        assertEquals(TypeDanger.AUTRE, TypeDanger.depuis("inconnu"));
        assertEquals(TypeDanger.AUTRE, TypeDanger.depuis(null));
        assertEquals(Gravite.CRITIQUE, Gravite.depuis("critique"));
        assertEquals(Gravite.MOYENNE, Gravite.depuis(""));
        assertEquals(Statut.EN_TRAITEMENT, Statut.depuis("en_traitement"));
        assertEquals(Statut.OUVERT, Statut.depuis("RESOLU"));
        assertEquals(StatutAction.TERMINEE, StatutAction.depuis("TERMINEE"));
        assertEquals(Role.OUVRIER, Role.depuis("SUPER_ADMIN"));
    }

    @Test
    public void typesDeDanger_listeDuSujet() {
        assertEquals(6, TypeDanger.values().length);
    }

    @Test
    public void gravites_ordreCroissant_pourLeTri() {
        assertTrue(Gravite.CRITIQUE.ordinal() > Gravite.ELEVEE.ordinal());
        assertTrue(Gravite.ELEVEE.ordinal() > Gravite.MOYENNE.ordinal());
        assertTrue(Gravite.MOYENNE.ordinal() > Gravite.FAIBLE.ordinal());
    }
}
