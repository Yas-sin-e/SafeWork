package com.safework.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.safework.app.activities.TableauBordActivity;
import com.safework.app.models.Incident;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

/** Tableau de bord : le résumé IA enregistré ne doit jamais décrire des chiffres périmés. */
public class ResumeIATest {
    private static final long H = 3600_000L;
    private static final long MAINTENANT = 1_800_000_000_000L;

    @Test
    public void resumeRecent_sansNouvelIncident_estAffiche() {
        assertTrue(TableauBordActivity.resumeEncoreValable("ok", new Date(MAINTENANT - H),
                new Date(MAINTENANT - 2 * H), 0, MAINTENANT));
    }

    @Test
    public void incidentApresLeResume_resumeCache() {
        // Bug trouvé en test réel : le résumé parlait d'« un seul incident » alors qu'il y en avait 4
        assertFalse(TableauBordActivity.resumeEncoreValable("ok", new Date(MAINTENANT - 3 * H),
                new Date(MAINTENANT - H), 0, MAINTENANT));
    }

    @Test
    public void resumeDePlusDe24h_ouAutrePeriode_ouAbsent_cache() {
        assertFalse(TableauBordActivity.resumeEncoreValable("ok", new Date(MAINTENANT - 25 * H), null, 0, MAINTENANT));
        assertFalse(TableauBordActivity.resumeEncoreValable("ok", new Date(MAINTENANT - H), null, 1, MAINTENANT));
        assertFalse(TableauBordActivity.resumeEncoreValable(null, new Date(MAINTENANT - H), null, 0, MAINTENANT));
    }

    @Test
    public void derniereModification_prendLaPlusRecente() {
        Incident a = new Incident(); a.dateCreation = new Date(10); a.dateMiseAJour = new Date(50);
        Incident b = new Incident(); b.dateCreation = new Date(30);
        assertEquals(new Date(50), TableauBordActivity.derniereModification(Arrays.asList(a, b)));
        assertNull(TableauBordActivity.derniereModification(Collections.emptyList()));
    }
}
