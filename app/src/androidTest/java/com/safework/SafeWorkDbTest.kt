package com.safework

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Base SQLite en mémoire : ne touche pas aux données de l'appli. */
@RunWith(AndroidJUnit4::class)
class SafeWorkDbTest {
    private lateinit var db: SafeWorkDb

    @Before fun open() { db = SafeWorkDb(InstrumentationRegistry.getInstrumentation().targetContext, null) }
    @After fun close() = db.close()

    @Test fun comptes_de_demo() {
        assertEquals(Role.OUVRIER, db.login("marc@safework.com", "1234")?.role)
        assertEquals(Role.RESPONSABLE, db.login(" CHEF@safework.com ", "1234")?.role)
        assertNull(db.login("marc@safework.com", "mauvais"))
        assertNull(db.login("personne@safework.com", "1234"))
    }

    @Test fun inscription() {
        assertFalse(db.emailExists("new@test.com"))
        val id = db.addUser("New", "new@test.com", "abcd", Role.OUVRIER)
        assertTrue(db.emailExists("NEW@test.com"))
        assertEquals(id, db.login("new@test.com", "abcd")?.id)
    }

    @Test fun seize_incidents_de_demo() {
        assertEquals(16, db.getIncidents().size)
        assertEquals(4L, db.countOpen())
    }

    @Test fun cycle_de_vie_d_un_incident() {
        val id = db.insertIncident(Incident(type = "FUITE", gravite = "ELEVEE", description = "Fuite d'huile", zone = "Zone C", idAuteur = 3))
        assertEquals(Statut.OUVERT.name, db.getIncident(id)!!.statut)
        assertEquals(5L, db.countOpen())

        db.assign(id, "Jean Dupont", "01/12/2026")
        db.getIncident(id)!!.let {
            assertEquals(Statut.EN_TRAITEMENT.name, it.statut)
            assertEquals("Jean Dupont", it.assigneA)
            assertEquals("01/12/2026", it.echeance)
        }

        db.close(id, "/preuve.jpg")
        db.getIncident(id)!!.let {
            assertEquals(Statut.CLOS.name, it.statut)
            assertEquals("/preuve.jpg", it.preuvePath)
            assertTrue(it.dateCloture >= it.dateCreation)
        }
        db.setActionIa(id, "Réparer")
        assertEquals("Réparer", db.getIncident(id)!!.actionIa)
    }

    @Test fun filtres_de_la_liste() {
        val all = db.getIncidents()
        assertEquals(all.count { it.statut == "CLOS" }, db.getIncidents(statut = "CLOS").size)
        assertEquals(all.count { it.zone == "Zone B" }, db.getIncidents(zone = "Zone B").size)
        assertEquals(0, db.getIncidents(auteur = 2).size)
        all.zipWithNext().forEach { (a, b) -> assertTrue(a.dateCreation >= b.dateCreation) }
    }

    @Test fun statistiques() {
        val s = db.stats()
        assertEquals(16, s.total)
        assertEquals(16, s.parZone.sumOf { it.second })
        assertEquals(16, s.parGravite.sumOf { it.second })
        assertEquals(50, s.pctResolus)   // 8 incidents clos sur 16
        assertEquals(4, s.ouverts)
        assertTrue(s.tempsMoyenH > 0)
    }
}
