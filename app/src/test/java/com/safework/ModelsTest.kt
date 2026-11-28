package com.safework

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests JVM (sans téléphone) de la lecture des réponses de l'IA. */
class ModelsTest {
    @Test fun typeDanger_lit_les_valeurs_de_l_ia() {
        assertEquals(TypeDanger.ELECTRIQUE, TypeDanger.of("ELECTRIQUE"))
        assertEquals(TypeDanger.CHUTE, TypeDanger.of(" chute "))
        assertEquals(TypeDanger.AUTRE, TypeDanger.of("n'importe quoi"))
        assertEquals(TypeDanger.AUTRE, TypeDanger.of(null))
    }

    @Test fun gravite_valeur_par_defaut_moyenne() {
        assertEquals(Gravite.CRITIQUE, Gravite.of("critique"))
        assertEquals(Gravite.MOYENNE, Gravite.of(""))
        assertEquals(Gravite.MOYENNE, Gravite.of(null))
    }

    @Test fun statut_ordre_de_la_frise() {
        assertEquals(listOf(Statut.OUVERT, Statut.EN_TRAITEMENT, Statut.CLOS), Statut.values().toList())
        assertEquals(Statut.OUVERT, Statut.of("INCONNU"))
    }
}
