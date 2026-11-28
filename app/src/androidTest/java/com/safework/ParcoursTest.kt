package com.safework

import android.Manifest
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests de bout en bout des écrans, comme un utilisateur. */
@RunWith(AndroidJUnit4::class)
class ParcoursTest {
    @get:Rule val gps: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION)
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun deconnexion() = Session.logout(ctx)

    private fun login(email: String, pwd: String = "1234") {
        ActivityScenario.launch(LoginActivity::class.java)
        onView(withId(R.id.etEmail)).perform(replaceText(email))
        onView(withId(R.id.etPassword)).perform(replaceText(pwd), closeSoftKeyboard())
        onView(withId(R.id.btnLogin)).perform(click())
    }

    @Test fun mauvais_mot_de_passe_reste_sur_la_connexion() {
        login("marc@safework.com", "0000")
        onView(withId(R.id.btnLogin)).check(matches(isDisplayed()))
    }

    @Test fun ouvrier_accueil_sans_dashboard() {
        login("marc@safework.com")
        onView(withId(R.id.tvHello)).check(matches(withText(containsString("Marc (Ouvrier)"))))
        onView(withId(R.id.cardResp)).check(matches(not(isDisplayed())))
        onView(withId(R.id.navDash)).check(matches(not(isDisplayed())))
    }

    @Test fun ouvrier_envoie_un_signalement() {
        login("marc@safework.com")
        onView(withId(R.id.btnReport)).perform(click())
        val desc = "Test auto ${System.currentTimeMillis()}"
        onView(withId(R.id.etDesc)).perform(scrollTo(), replaceText(desc), closeSoftKeyboard())
        onView(withId(R.id.btnSend)).perform(scrollTo(), click())
        onView(withId(R.id.tvHello)).check(matches(isDisplayed()))   // retour à l'accueil
        assertTrue(SafeWorkDb.get(ctx).getIncidents().any { it.description == desc && it.statut == "OUVERT" })
        onView(withId(R.id.cardMine)).perform(scrollTo(), click())
        onView(withId(R.id.tvTitle)).check(matches(withText("Mes signalements")))
    }

    @Test fun signalement_sans_description_refuse() {
        login("marc@safework.com")
        onView(withId(R.id.btnReport)).perform(click())
        onView(withId(R.id.btnSend)).perform(scrollTo(), click())
        onView(withId(R.id.btnSend)).check(matches(isDisplayed()))   // on reste sur le formulaire
    }

    @Test fun responsable_liste_detail_et_dashboard() {
        login("chef@safework.com")
        onView(withId(R.id.cardResp)).perform(scrollTo()).check(matches(isDisplayed()))
        onView(withId(R.id.cardRecent)).perform(scrollTo(), click())
        onView(withId(R.id.tvTitle)).check(matches(withText("Incidents")))
        onView(withId(R.id.recycler)).perform(RecyclerViewActions.actionOnItemAtPosition<IncidentAdapter.VH>(0, click()))
        onView(withId(R.id.tvTitle)).check(matches(withText(containsString("Détail incident #"))))
        onView(withId(R.id.boxIa)).perform(scrollTo()).check(matches(isDisplayed()))
        pressBack()
        onView(withId(R.id.navDash)).perform(click())
        onView(withId(R.id.tvPct)).check(matches(withText(containsString("%"))))
    }
}
