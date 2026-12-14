package ph.edu.pupitech.bsaeis

import android.graphics.Rect
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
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
                activity.findViewById<EditText>(R.id.etFirstName).setText("Juan")
                activity.findViewById<EditText>(R.id.etLastName).setText("Dela Cruz")
                activity.findViewById<Spinner>(R.id.etSuffix).setSelection(nameSuffixes.indexOf("Jr."))
                val age = activity.findViewById<EditText>(R.id.etAge)
                age.setText("15")
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.registrationGuardianFields).visibility)
                age.setText("121")
                assertEquals(View.GONE, activity.findViewById<View>(R.id.registrationGuardianFields).visibility)
                age.setText("18")
                activity.findViewById<EditText>(R.id.etAddress).setText("Brgy. 587-A")
                activity.findViewById<Spinner>(R.id.etEducationalLevel).setSelection(gradeLevels.indexOf("Grade 11"))
            }
            onView(withId(R.id.btnScreenApplicant)).perform(scrollWithinForm, click())
            onView(withId(R.id.tvRegistrationPrivacyError)).check(matches(isDisplayed()))
            scenario.onActivity {
                assertEquals(ScreeningStatus.INVALID, it.registrationStatus)
                assertMatcherLocked(it)
            }

            reviewNotice()
            onView(withId(R.id.cbRegistrationPrivacy)).perform(scrollWithinForm, click())
            onView(withId(R.id.cbRegistrationPrivacy)).check(matches(isChecked()))
            scenario.onActivity {
                it.findViewById<EditText>(R.id.etAge).setText("16")
                it.findViewById<EditText>(R.id.etGuardianName).setText("Elena Dela Cruz")
            }
            onView(withId(R.id.etAddress)).perform(scrollWithinForm, click())
            onView(withId(R.id.btnScreenApplicant)).perform(scrollWithinForm, click())
            onView(withId(R.id.tvScreeningOutput))
                .check(matches(withText(containsString("Signed parent or guardian consent is still required."))))
            scenario.onActivity { activity ->
                assertEquals(ScreeningStatus.VERIFIED, activity.registrationStatus)
                assertTrue(activity.canAccessScholarships())
                assertTrue(activity.findViewById<Button>(R.id.btnMatchScholarships).isEnabled)
                activity.findViewById<EditText>(R.id.etAge).setText("20")
                assertEquals("", activity.findViewById<EditText>(R.id.etGuardianName).text.toString())
                assertEquals(View.GONE, activity.findViewById<View>(R.id.registrationGuardianFields).visibility)
                assertEquals(ScreeningStatus.NOT_SCREENED, activity.registrationStatus)
                assertMatcherLocked(activity)
                activity.findViewById<EditText>(R.id.etFirstName).setText("Carlos")
                activity.findViewById<EditText>(R.id.etLastName).setText("Mendoza")
                activity.findViewById<Spinner>(R.id.etSuffix).setSelection(nameSuffixes.indexOf("II"))
                activity.findViewById<Spinner>(R.id.etEducationalLevel)
                    .setSelection(gradeLevels.indexOf("1st Year College"))
            }
            onView(withId(R.id.btnScreenApplicant)).perform(scrollWithinForm, click())
            onView(withId(R.id.tvScreeningOutput))
                .perform(scrollWithinForm)
                .check(matches(withText(containsString("Verified (Registration/Account Approved)"))))
            scenario.onActivity { activity ->
                val output = activity.findViewById<View>(R.id.tvScreeningOutput)
                val visible = Rect()
                assertTrue(output.getLocalVisibleRect(visible))
                assertEquals(output.height, visible.height())
                val scroll = activity.findViewById<ScrollView>(R.id.main)
                val insets = requireNotNull(ViewCompat.getRootWindowInsets(scroll))
                assertTrue(scroll.paddingBottom >= insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)

                val matcherButton = activity.findViewById<Button>(R.id.btnMatchScholarships)
                val matcherOutput = activity.findViewById<TextView>(R.id.tvMatcherOutput)
                assertTrue(matcherButton.isEnabled)
                matcherButton.performClick()
                assertTrue(matcherOutput.text.isNotEmpty())

                activity.findViewById<EditText>(R.id.etAddress).setText("Brgy. 588")
                assertEquals(ScreeningStatus.NOT_SCREENED, activity.registrationStatus)
                assertFalse(output.isShown)
                assertMatcherLocked(activity)
                matcherButton.performClick()
                assertEquals("", matcherOutput.text.toString())
                assertFalse(matcherOutput.isShown)
                assertTrue(activity.findViewById<CheckBox>(R.id.cbRegistrationPrivacy).isChecked)
                activity.findViewById<EditText>(R.id.etFirstName).setText("Ana")
                activity.findViewById<EditText>(R.id.etLastName).setText("Reyes")
                activity.findViewById<EditText>(R.id.etAge).setText("19")
                activity.findViewById<Spinner>(R.id.etSuffix).setSelection(nameSuffixes.indexOf("None"))
            }
            onView(withId(R.id.btnScreenApplicant)).perform(scrollWithinForm, click())
            onView(withId(R.id.btnRegistrationAppeal)).perform(scrollWithinForm, click())
            onView(withText("Submit Request")).perform(click())
            onView(withId(R.id.tvScreeningOutput)).check(matches(withText(containsString("Appeal Requested"))))
            onView(withId(R.id.btnRegistrationAppeal)).check(matches(not(isDisplayed())))
            scenario.onActivity {
                assertEquals(ScreeningStatus.APPEAL_REQUESTED, it.registrationStatus)
                assertMatcherLocked(it)
            }
        }
    }

    @Test
    fun otherFeatureSectionsRemainReachableAndDecisionListenerStillRuns() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity {
                assertEquals(ScreeningStatus.NOT_SCREENED, it.registrationStatus)
                assertMatcherLocked(it)
            }
            onView(withId(R.id.tvMatcherLocked)).perform(scrollWithinForm).check(matches(isDisplayed()))
            onView(withId(R.id.btnRecordDecision)).perform(scrollWithinForm, click())
            onView(withId(R.id.tvDecisionOutput)).perform(scrollWithinForm)
                .check(matches(withText(containsString("Validation Error"))))
        }
    }

    @Test
    fun pastedInvalidAgesReachValidationWithoutLosingCharacters() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<EditText>(R.id.etFirstName).setText("Mika")
                activity.findViewById<EditText>(R.id.etLastName).setText("Santos")
                val age = activity.findViewById<EditText>(R.id.etAge)
                val screen = activity.findViewById<Button>(R.id.btnScreenApplicant)
                for (input in listOf("-1", "1.8", "1x8")) {
                    age.text.replace(0, age.length(), input)
                    assertEquals(input, age.text.toString())
                    screen.performClick()
                    assertEquals(ScreeningStatus.INVALID, activity.registrationStatus)
                    assertTrue(age.error?.contains("whole-number age") == true)
                    assertMatcherLocked(activity)
                }
            }
        }
    }

    private fun assertMatcherLocked(activity: MainActivity) {
        assertFalse(activity.canAccessScholarships())
        assertEquals(View.GONE, activity.findViewById<View>(R.id.scholarshipMatcherForm).visibility)
        assertFalse(activity.findViewById<Button>(R.id.btnMatchScholarships).isEnabled)
    }

    private fun reviewNotice() {
        onView(withId(R.id.btnRegistrationPrivacy)).perform(scrollWithinForm, click())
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

    private val scrollWithinForm = object : ViewAction {
        override fun getConstraints(): Matcher<View> = isAssignableFrom(View::class.java)
        override fun getDescription() = "bring the field into view in the main ScrollView"

        override fun perform(uiController: UiController, view: View) {
            val scroll = requireNotNull(view.rootView.findViewById<ScrollView>(R.id.main))
            val bounds = Rect(0, 0, view.width, view.height)
            scroll.offsetDescendantRectToMyCoords(view, bounds)
            val contentHeight = scroll.height - scroll.paddingTop - scroll.paddingBottom
            scroll.scrollTo(0, bounds.centerY() - scroll.paddingTop - contentHeight / 2)
            uiController.loopMainThreadUntilIdle()
        }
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
