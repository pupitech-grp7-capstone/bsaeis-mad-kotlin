package ph.edu.pupitech.bsaeis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicantScreeningTest {
    private val sample = ApplicantInput(
        firstName = "Mika",
        middleName = "",
        lastName = "Santos",
        suffix = "None",
        age = "18",
        address = "24 Sample Lane, Brgy. 587-A",
        gradeLevel = "Grade 12",
        guardianName = "",
        privacyAcknowledged = true
    )

    @Test
    fun firstAndLastNamesRejectBlankSingleCharacterNumericAndMixedInputs() {
        for (name in listOf("", "  ", "A", "É", "1234", "Alex1")) {
            assertInvalid(ScreeningField.FIRST_NAME, sample.copy(firstName = name))
            assertInvalid(ScreeningField.LAST_NAME, sample.copy(lastName = name))
        }
    }

    @Test
    fun legitimateNamesCanContainSpacesHyphensApostrophesAndAccents() {
        val input = sample.copy(firstName = "  aNa-MAría  ", lastName = "  Dela Cruz O’Neil  ")
        assertEquals("aNa-MAría Dela Cruz O’Neil", input.fullName())
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(input).status)
    }

    @Test
    fun optionalMiddleNameAndEverySuffixOptionBuildTheFullName() {
        assertEquals(listOf("None", "Jr.", "Sr.", "II", "III", "IV", "V"), nameSuffixes)
        assertEquals("Mika Santos", sample.copy(suffix = "  None  ", middleName = " ").fullName())
        assertEquals("Mika Santos", sample.copy(suffix = "", middleName = "").fullName())
        for (suffix in nameSuffixes.drop(1)) {
            val input = sample.copy(middleName = " Cruz ", suffix = suffix)
            assertEquals("Mika Cruz Santos $suffix", input.fullName())
            assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(input).status)
        }
    }

    @Test
    fun allListedGradesAreValidExceptThePlaceholder() {
        assertEquals(
            listOf(
                "Select Grade / Year Level", "Grade 11", "Grade 12", "1st Year College", "2nd Year College",
                "3rd Year College", "4th Year College", "5th Year College", "Vocational / TESDA"
            ),
            gradeLevels
        )
        for (grade in listOf(gradeLevels.first(), "", "Grade 10", "Grade 6")) {
            assertInvalid(ScreeningField.GRADE, sample.copy(gradeLevel = grade))
        }
        for (grade in gradeLevels.drop(1)) {
            assertEquals(grade, ScreeningStatus.PASSED, screenApplicant(sample.copy(gradeLevel = grade)).status)
        }
    }

    @Test
    fun ageBoundariesAndInvalidInput() {
        for (age in listOf("", "0", "-1", "121", "eighteen", "18.5", "999999999999")) {
            assertInvalid(ScreeningField.AGE, sample.copy(age = age))
        }
        for (age in listOf("1", "14")) {
            val result = screenApplicant(sample.copy(age = age))
            assertEquals(age, ScreeningStatus.REJECTED, result.status)
            assertEquals(RejectionReason.MINIMUM_AGE, result.rejectionReason)
        }
        for (age in listOf("18", " 120 ")) {
            assertEquals(age, ScreeningStatus.PASSED, screenApplicant(sample.copy(age = age)).status)
        }
    }

    @Test
    fun onlyAges15To17RequireGuardian() {
        for (age in listOf("15", " 16 ", "17")) assertTrue(age, requiresGuardian(age))
        for (age in listOf("", "abc", "0", "1", "14", "18", "120", "121")) {
            assertFalse(age, requiresGuardian(age))
        }
    }

    @Test
    fun minorsNeedGuardianNameAndStillRequireConsentAfterEnteringIt() {
        for (age in listOf("15", "17")) {
            val minor = sample.copy(age = age)
            assertInvalid(ScreeningField.GUARDIAN, minor)
            assertInvalid(ScreeningField.GUARDIAN, minor.copy(guardianName = "123"))
            val result = screenApplicant(minor.copy(guardianName = "  Jamie Santos  "))
            assertEquals(ScreeningStatus.CONSENT_REQUIRED, result.status)
            assertTrue(result.details.contains("consent is required"))
            assertFalse(result.details.contains("Jamie Santos"))
        }
    }

    @Test
    fun residencyMatchesCaseAndBothSpellingsWithoutRequiringGuardianForAdults() {
        for (identifier in listOf("587-A", "587A", "587-a", "587a")) {
            val result = screenApplicant(sample.copy(address = "24 SAMPLE lane, brgy. $identifier"))
            assertEquals(identifier, ScreeningStatus.PASSED, result.status)
            assertTrue(result.details.contains("Matched a fictional resident record"))
            assertTrue(result.details.contains("Pending final verification"))
        }
        assertEquals(ScreeningStatus.PASSED, screenApplicant(sample.copy(guardianName = "1")).status)
    }

    @Test
    fun blankAddressIsInvalidAndUnrelatedBarangaysAreRejected() {
        assertInvalid(ScreeningField.ADDRESS, sample.copy(address = " "))
        for (identifier in listOf("588-A", "1587A", "587AB", "587-A1", "587-A-1", "A587A")) {
            val result = screenApplicant(sample.copy(address = "Brgy. $identifier"))
            assertEquals(identifier, ScreeningStatus.REJECTED, result.status)
            assertEquals(RejectionReason.RESIDENCY, result.rejectionReason)
        }
    }

    @Test
    fun sampleMatchUsesNormalizedFullNameIncludingMiddleNameAndSuffixAndAddress() {
        val input = sample.copy(
            firstName = " alex ", middleName = " DEMO ", lastName = "reyes", suffix = "Jr.",
            address = " 12 Demo  Lane, brgy 587a "
        )
        assertEquals(ScreeningStatus.PASSED, screenApplicant(input).status)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(input.copy(suffix = "None")).status)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(input.copy(address = sample.address)).status)
    }

    @Test
    fun missingSamplePromptsVerificationWithoutResidencyRejection() {
        val unknownResident = sample.copy(firstName = "Tala")
        val adult = screenApplicant(unknownResident)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, adult.status)
        assertTrue(adult.details.contains("Additional residency verification is required"))

        val minor = screenApplicant(unknownResident.copy(age = "17", guardianName = "Jamie Santos"))
        assertEquals(ScreeningStatus.CONSENT_REQUIRED, minor.status)
        assertTrue(minor.details.contains("Additional residency verification is required"))
    }

    @Test
    fun privacyAcknowledgmentIsRequiredForAdultsAndMinors() {
        assertInvalid(ScreeningField.PRIVACY, sample.copy(privacyAcknowledged = false))
        val minor = sample.copy(age = "15", guardianName = "Jamie Santos")
        assertInvalid(ScreeningField.PRIVACY, minor.copy(privacyAcknowledged = false))
        assertEquals(ScreeningStatus.CONSENT_REQUIRED, screenApplicant(minor).status)
    }

    @Test
    fun onlyRejectedResultsCanBeAppealedAndFilingDoesNotApprove() {
        val registration = RegistrationScreening()
        assertNull(registration.requestAppeal())
        registration.check(sample)
        assertNull(registration.requestAppeal())
        registration.check(sample.copy(address = "Brgy. 588-A"))
        val appeal = registration.requestAppeal("  Address typed incorrectly.  ")
        assertEquals(ScreeningStatus.APPEAL_REQUESTED, appeal?.status)
        assertEquals("Pending review.", appeal?.details)
        assertEquals("Address typed incorrectly.", appeal?.appealExplanation)
        assertNull(registration.requestAppeal())
    }

    @Test
    fun minimumAgeAppealPreservesAgeRuleAndDoesNotCollectResidencyExplanation() {
        val registration = RegistrationScreening()
        registration.check(sample.copy(age = "14"))
        val appeal = registration.requestAppeal("Sample explanation")
        assertEquals(ScreeningStatus.APPEAL_REQUESTED, appeal?.status)
        assertTrue(appeal?.details.orEmpty().contains("minimum age requirement still applies"))
        assertEquals("", appeal?.appealExplanation)
    }

    @Test
    fun editsInvalidateOldStatusAndRepeatedChecksUseCurrentInput() {
        val registration = RegistrationScreening()
        val passed = registration.check(sample)
        assertEquals(ScreeningStatus.PASSED, passed.status)
        repeat(5) { assertEquals(passed, registration.check(sample)) }
        registration.invalidate()
        assertNull(registration.result)
        assertEquals(ScreeningStatus.INVALID, registration.check(sample.copy(age = "")).status)
        assertEquals(ScreeningStatus.PASSED, registration.check(sample).status)
        assertEquals(ScreeningStatus.INVALID, registration.check(sample.copy(privacyAcknowledged = false)).status)
        assertEquals(ScreeningStatus.REJECTED, registration.check(sample.copy(address = "Brgy. 588-A")).status)
    }

    private fun assertInvalid(field: ScreeningField, input: ApplicantInput) {
        val result = screenApplicant(input)
        assertEquals(ScreeningStatus.INVALID, result.status)
        assertEquals(field, result.invalidField)
    }
}
