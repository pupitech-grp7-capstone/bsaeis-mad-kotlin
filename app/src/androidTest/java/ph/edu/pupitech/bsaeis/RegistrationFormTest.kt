package ph.edu.pupitech.bsaeis

import android.graphics.Rect
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ScrollView
import android.widget.Spinner
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.Matcher
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RegistrationFormTest {
    @Test
    fun noticeReviewEnablesAnUncheckedBoxOnlyAfterTheBottomIsVisible() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.cbRegistrationPrivacy)).check(matches(not(isEnabled())))
            reviewNotice()
            onView(withId(R.id.cbRegistrationPrivacy)).check(matches(isEnabled()))
            onView(withId(R.id.cbRegistrationPrivacy)).check(matches(not(isChecked())))
        }
    }

    @Test
    fun formRequiresPrivacyThenInvalidatesPassAndLetsRejectedApplicantAppeal() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<EditText>(R.id.etFirstName).setText("Mika")
                activity.findViewById<EditText>(R.id.etLastName).setText("Santos")
                val age = activity.findViewById<EditText>(R.id.etAge)
                age.setText("15")
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.registrationGuardianFields).visibility)
                age.setText("121")
                assertEquals(View.GONE, activity.findViewById<View>(R.id.registrationGuardianFields).visibility)
                age.setText("18")
                activity.findViewById<EditText>(R.id.etAddress).setText("24 Sample Lane, Brgy. 587-A")
                activity.findViewById<Spinner>(R.id.etEducationalLevel).setSelection(2)
            }
            onView(withId(R.id.btnScreenApplicant)).perform(scrollTo(), click())
            onView(withId(R.id.tvRegistrationPrivacyError)).check(matches(isDisplayed()))
            scenario.onActivity { assertEquals(ScreeningStatus.INVALID, it.registrationStatus) }

            reviewNotice()
            onView(withId(R.id.cbRegistrationPrivacy)).perform(scrollTo(), click())
            onView(withId(R.id.cbRegistrationPrivacy)).check(matches(isChecked()))
            onView(withId(R.id.etAddress)).perform(scrollTo(), click())
            onView(withId(R.id.btnScreenApplicant)).perform(scrollTo(), click())
            onView(withId(R.id.tvScreeningOutput)).check(matches(withText(containsString("Pre-Screening Passed"))))
            scenario.onActivity { activity ->
                val output = activity.findViewById<View>(R.id.tvScreeningOutput)
                val visible = Rect()
                assertTrue(output.getLocalVisibleRect(visible))
                assertEquals(output.height, visible.height())
                val scroll = activity.findViewById<ScrollView>(R.id.main)
                val insets = requireNotNull(ViewCompat.getRootWindowInsets(scroll))
                assertTrue(scroll.paddingBottom >= insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)

                activity.findViewById<EditText>(R.id.etAddress).setText("Brgy. 588-A")
                assertNull(activity.registrationStatus)
                assertFalse(output.isShown)
                assertTrue(activity.findViewById<CheckBox>(R.id.cbRegistrationPrivacy).isChecked)
            }
            onView(withId(R.id.btnScreenApplicant)).perform(scrollTo(), click())
            onView(withId(R.id.btnRegistrationAppeal)).perform(scrollTo(), click())
            onView(withText("Submit Request")).perform(click())
            onView(withId(R.id.tvScreeningOutput)).check(matches(withText(containsString("Appeal Requested"))))
            onView(withId(R.id.btnRegistrationAppeal)).check(matches(not(isDisplayed())))
            scenario.onActivity { assertEquals(ScreeningStatus.APPEAL_REQUESTED, it.registrationStatus) }
        }
    }

    @Test
    fun otherFeatureSectionsRemainReachableAndDecisionListenerStillRuns() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.btnMatchScholarships)).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withId(R.id.btnRecordDecision)).perform(scrollTo(), click())
            onView(withId(R.id.tvDecisionOutput)).perform(scrollTo())
                .check(matches(withText(containsString("Validation Error"))))
        }
    }

    private fun reviewNotice() {
        onView(withId(R.id.btnRegistrationPrivacy)).perform(scrollTo(), click())
        var requiresScroll = false
        onView(withId(R.id.registrationPrivacyScroll)).check { view, error ->
            if (error != null) throw error
            requiresScroll = view.canScrollVertically(1)
        }
        InstrumentationRegistry.getArguments().getString("expectNoticeScroll")?.let { expected ->
            assertEquals("Notice overflow", expected.toBooleanStrict(), requiresScroll)
        }
        val reviewed = onView(withId(android.R.id.button1))
        if (requiresScroll) {
            reviewed.check(matches(not(isEnabled())))
            onView(withId(R.id.registrationPrivacyScroll)).perform(scrollNoticeToBottom)
        }
        reviewed.check(matches(isEnabled())).perform(click())
    }

    private val scrollNoticeToBottom = object : ViewAction {
        override fun getConstraints(): Matcher<View> = isAssignableFrom(ScrollView::class.java)
        override fun getDescription() = "scroll the privacy notice to the bottom"

        override fun perform(uiController: UiController, view: View) {
            val notice = view as ScrollView
            notice.scrollTo(0, notice.getChildAt(0).height)
            uiController.loopMainThreadUntilIdle()
        }
    }
}
