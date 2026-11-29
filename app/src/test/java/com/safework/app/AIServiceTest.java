package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.safework.app.ia.AIService;
import com.safework.app.models.Incident;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** IA : correspondance ML Kit → type de danger et lecture du JSON de Gemini (réponses valides, invalides, vides). */
public class AIServiceTest {

    @Test
    public void mlKit_etiquettesVersType() {
        assertEquals("INCENDIE", AIService.typeDepuisEtiquettes(Arrays.asList("Person", "Smoke")));
        assertEquals("ELECTRIQUE", AIService.typeDepuisEtiquettes(Collections.singletonList("Cable")));
        assertEquals("FUITE", AIService.typeDepuisEtiquettes(Collections.singletonList("water")));
        assertEquals("CHUTE", AIService.typeDepuisEtiquettes(Collections.singletonList("Ladder")));
        assertEquals("EPI_MANQUANT", AIService.typeDepuisEtiquettes(Collections.singletonList("Helmet")));
        assertEquals("AUTRE", AIService.typeDepuisEtiquettes(Arrays.asList("Cat", "Sky")));
        assertEquals("AUTRE", AIService.typeDepuisEtiquettes(Collections.emptyList()));
    }

    @Test
    public void gemini_reponseValide() {
        AIService.Suggestion s = AIService.lireSuggestion(
                "{\"type\":\"ELECTRIQUE\",\"gravite\":\"CRITIQUE\",\"description\":\"Câble dénudé au sol\",\"confiance\":0.9}");
        assertNotNull(s);
        assertEquals("ELECTRIQUE", s.type);
        assertEquals("CRITIQUE", s.gravite);
        assertEquals("Câble dénudé au sol", s.description);
        assertEquals(0.9, s.confiance, 0.001);
    }

    @Test
    public void gemini_reponseEntoureeDeTexte() {
        AIService.Suggestion s = AIService.lireSuggestion("Voici : ```json\n{\"type\":\"fuite\",\"gravite\":\"moyenne\"}\n```");
        assertNotNull(s);
        assertEquals("FUITE", s.type);
        assertEquals("MOYENNE", s.gravite);
        assertEquals("", s.description);
        assertEquals(0.0, s.confiance, 0.001);
    }

    @Test
    public void gemini_valeursInconnues_restentNull() {
        AIService.Suggestion s = AIService.lireSuggestion("{\"type\":\"EXPLOSION\",\"gravite\":\"EXTREME\",\"confiance\":7}");
        assertNotNull(s);
        assertNull("type inconnu : on garde la proposition ML Kit", s.type);
        assertNull(s.gravite);
        assertEquals("confiance bornée entre 0 et 1", 1.0, s.confiance, 0.001);
    }

    @Test
    public void gemini_descriptionLimiteeA200Caracteres() {
        StringBuilder longue = new StringBuilder();
        for (int i = 0; i < 300; i++) longue.append('a');
        AIService.Suggestion s = AIService.lireSuggestion("{\"description\":\"" + longue + "\"}");
        assertNotNull(s);
        assertTrue(s.description.length() <= 200);
    }

    private static Incident incident(String analyseIA, String type, String gravite, String description) {
        Incident i = new Incident();
        i.analyseIA = analyseIA;
        i.type = type;
        i.gravite = gravite;
        i.description = description;
        return i;
    }

    @Test
    public void corrections_seulementQuandLHumainAChange() {
        List<String> c = AIService.correctionsDepuis(Arrays.asList(
                // l'IA avait raison : pas d'exemple
                incident("{\"type\":\"FUITE\",\"gravite\":\"MOYENNE\"}", "FUITE", "MOYENNE", "Fuite d'huile"),
                // l'humain a corrigé : exemple ajouté
                incident("{\"type\":\"CHUTE\",\"gravite\":\"ELEVEE\"}", "AUTRE", "FAIBLE", "Ouvrier avec casque et gilet"),
                // pas d'analyse IA (saisie manuelle) : ignoré
                incident(null, "INCENDIE", "CRITIQUE", "Feu")));
        assertEquals(1, c.size());
        assertTrue(c.get(0).contains("proposé CHUTE/ELEVEE"));
        assertTrue(c.get(0).contains("corrigé par l'équipe en AUTRE/FAIBLE"));
        assertTrue(c.get(0).contains("Ouvrier avec casque et gilet"));
    }

    @Test
    public void corrections_limiteesEtSansDanger() {
        List<Incident> liste = new ArrayList<>();
        for (int k = 0; k < 10; k++) {
            liste.add(incident("{\"type\":\"CHUTE\",\"gravite\":\"ELEVEE\"}", "FUITE", "FAIBLE", "Texte \"entre guillemets\""));
        }
        List<String> c = AIService.correctionsDepuis(liste);
        assertEquals(AIService.MAX_CORRECTIONS, c.size());
        assertTrue("guillemets remplacés", c.get(0).contains("'entre guillemets'"));
        assertTrue(AIService.correctionsDepuis(null).isEmpty());
    }

    @Test
    public void erreursTemporaires_declenchentLeModeleDeSecours() {
        assertTrue(AIService.estErreurTemporaire("HTTP 429 RESOURCE_EXHAUSTED"));
        assertTrue(AIService.estErreurTemporaire("503 The model is overloaded"));
        assertTrue(AIService.estErreurTemporaire("This model is currently experiencing high demand"));
        assertTrue(AIService.estErreurTemporaire("models/x is no longer available to new users"));
        assertFalse(AIService.estErreurTemporaire("PERMISSION_DENIED: App Check token invalid"));
        assertFalse(AIService.estErreurTemporaire(null));
    }

    @Test
    public void gemini_reponseInvalideOuVide() {
        assertNull(AIService.lireSuggestion(null));
        assertNull(AIService.lireSuggestion(""));
        assertNull(AIService.lireSuggestion("Je ne peux pas analyser cette image."));
        assertNull(AIService.lireSuggestion("{type: ELECTRIQUE"));
    }
}
