package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.safework.app.ia.AIService;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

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

    @Test
    public void gemini_reponseInvalideOuVide() {
        assertNull(AIService.lireSuggestion(null));
        assertNull(AIService.lireSuggestion(""));
        assertNull(AIService.lireSuggestion("Je ne peux pas analyser cette image."));
        assertNull(AIService.lireSuggestion("{type: ELECTRIQUE"));
    }
}
