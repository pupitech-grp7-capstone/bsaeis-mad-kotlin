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
            assertEquals(grade, ScreeningStatus.VERIFIED, screenApplicant(sample.copy(gradeLevel = grade)).status)
        }
    }

    @Test
    fun ageBoundariesAndInvalidInput() {
        for (age in listOf("", "0", "-1", "121", "eighteen", "18.5", "999999999999")) {
            assertInvalid(ScreeningField.AGE, sample.copy(age = age))
        }
        for (age in listOf("1", "14")) {
            val registration = RegistrationScreening()
            val input = sample.copy(age = age)
            val result = registration.check(input)
            assertEquals(age, ScreeningStatus.REJECTED, result.status)
            assertEquals(RejectionReason.MINIMUM_AGE, result.rejectionReason)
            assertFalse(registration.canAccessScholarships(input))
        }
        for (age in listOf("18", " 120 ")) {
            val registration = RegistrationScreening()
            val input = sample.copy(age = age)
            val result = registration.check(input)
            assertEquals(age, ScreeningStatus.VERIFIED, result.status)
            assertFalse(result.signedConsentRequired)
            assertTrue(registration.canAccessScholarships(input))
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
        for (age in listOf("15", "16", "17")) {
            val minor = sample.copy(age = age)
            assertInvalid(ScreeningField.GUARDIAN, minor)
            assertInvalid(ScreeningField.GUARDIAN, minor.copy(guardianName = "123"))
            val registration = RegistrationScreening()
            val input = minor.copy(guardianName = "  Jamie Santos  ")
            val result = registration.check(input)
            assertEquals(ScreeningStatus.VERIFIED, result.status)
            assertTrue(result.signedConsentRequired)
            assertTrue(registration.canAccessScholarships(input))
            assertFalse(result.details.contains("Jamie Santos"))
        }
    }

    @Test
    fun residencyMatchesCaseAndBothSpellingsWithoutRequiringGuardianForAdults() {
        for (prefix in listOf("brgy.", "Barangay")) {
            for (identifier in listOf("587-A", "587A", "587-a", "587a", "587 A", "587 – a")) {
                val address = "24 SAMPLE lane, $prefix $identifier"
                val result = screenApplicant(sample.copy(address = address))
                assertEquals(address, ScreeningStatus.VERIFIED, result.status)
                assertTrue(result.details.contains("fictional resident record"))
                assertTrue(result.details.contains("offline simulation"))
            }
        }
        assertEquals(ScreeningStatus.VERIFIED, screenApplicant(sample.copy(guardianName = "1")).status)
    }

    @Test
    fun blankAddressIsInvalidAndUnrelatedBarangaysAreRejected() {
        assertInvalid(ScreeningField.ADDRESS, sample.copy(address = " "))
        for (identifier in listOf("588-A", "1587A", "587AB", "587-A1", "587-A-1", "A587A")) {
            val registration = RegistrationScreening()
            val input = sample.copy(address = "Brgy. $identifier")
            val result = registration.check(input)
            assertEquals(identifier, ScreeningStatus.REJECTED, result.status)
            assertEquals(RejectionReason.RESIDENCY, result.rejectionReason)
            assertFalse(registration.canAccessScholarships(input))
        }
    }

    @Test
    fun sampleMatchUsesNormalizedFullNameIncludingMiddleNameAndSuffixAndAddress() {
        val input = sample.copy(
            firstName = " alex ", middleName = " DEMO ", lastName = "reyes", suffix = "Jr.",
            address = " 12 Demo  Lane, brgy 587a "
        )
        assertEquals(ScreeningStatus.VERIFIED, screenApplicant(input).status)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(input.copy(suffix = "None")).status)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(input.copy(address = sample.address)).status)
    }

    @Test
    fun verifiedSampleResidentsCanUseEitherBarangayOnlySpelling() {
        val applicants = listOf(
            sample,
            sample.copy(firstName = "Alex", middleName = "Demo", lastName = "Reyes", suffix = "Jr."),
            sample.copy(
                firstName = "Juan", lastName = "Dela Cruz", suffix = "Jr.",
                age = "16", guardianName = "Elena Dela Cruz"
            ),
            sample.copy(firstName = "Carlos", lastName = "Mendoza", suffix = "II", age = "20")
        )
        for (applicant in applicants) {
            for (address in listOf("brgy 587-a", "Barangay 587-A")) {
                val input = applicant.copy(address = address)
                val registration = RegistrationScreening()
                assertEquals(ScreeningStatus.VERIFIED, registration.check(input).status)
                assertTrue(registration.canAccessScholarships(input))
            }
        }

        val unmatched = sample.copy(firstName = "Tala", address = "Barangay 587-A")
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(unmatched).status)
        val mismatchedStreet = sample.copy(address = "99 Other Lane, Barangay 587-A")
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, screenApplicant(mismatchedStreet).status)
    }

    @Test
    fun documentedPresentationApplicantsGetTheirExpectedAccessAndConsentResults() {
        val registration = RegistrationScreening()
        val juan = sample.copy(
            firstName = "Juan", lastName = "Dela Cruz", suffix = "Jr.", age = "16",
            address = "Brgy. 587-A", gradeLevel = "Grade 11", guardianName = "Elena Dela Cruz"
        )
        val maria = sample.copy(
            firstName = "Maria", lastName = "Santos", age = "13",
            address = "Brgy. 587-A", gradeLevel = "Grade 11"
        )
        val carlos = sample.copy(
            firstName = "Carlos", lastName = "Mendoza", suffix = "II", age = "20",
            address = "Brgy. 587-A", gradeLevel = "1st Year College"
        )
        val ana = sample.copy(
            firstName = "Ana", lastName = "Reyes", age = "19",
            address = "Brgy. 588", gradeLevel = "1st Year College"
        )

        val minor = registration.check(juan)
        assertEquals(ScreeningStatus.VERIFIED, minor.status)
        assertTrue(minor.signedConsentRequired)
        assertTrue(registration.canAccessScholarships(juan))

        val underage = registration.check(maria)
        assertEquals(ScreeningStatus.REJECTED, underage.status)
        assertEquals(RejectionReason.MINIMUM_AGE, underage.rejectionReason)
        assertFalse(registration.canAccessScholarships(maria))

        val adult = registration.check(carlos)
        assertEquals(ScreeningStatus.VERIFIED, adult.status)
        assertFalse(adult.signedConsentRequired)
        assertTrue(registration.canAccessScholarships(carlos))

        val nonResident = registration.check(ana)
        assertEquals(ScreeningStatus.REJECTED, nonResident.status)
        assertEquals(RejectionReason.RESIDENCY, nonResident.rejectionReason)
        assertFalse(registration.canAccessScholarships(ana))

        // The demonstration address alone cannot verify someone outside the sample records.
        val unmatched = juan.copy(firstName = "Luis")
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, registration.check(unmatched).status)
        assertFalse(registration.canAccessScholarships(unmatched))
    }

    @Test
    fun missingSamplePromptsVerificationWithoutResidencyRejection() {
        val unknownResident = sample.copy(firstName = "Tala")
        val registration = RegistrationScreening()
        val adult = registration.check(unknownResident)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, adult.status)
        assertFalse(adult.signedConsentRequired)
        assertFalse(registration.canAccessScholarships(unknownResident))

        val minorInput = unknownResident.copy(age = "17", guardianName = "Jamie Santos")
        val minor = registration.check(minorInput)
        assertEquals(ScreeningStatus.PENDING_VERIFICATION, minor.status)
        assertTrue(minor.signedConsentRequired)
        assertFalse(registration.canAccessScholarships(minorInput))
    }

    @Test
    fun privacyAcknowledgmentIsRequiredForAdultsAndMinors() {
        assertInvalid(ScreeningField.PRIVACY, sample.copy(privacyAcknowledged = false))
        val minor = sample.copy(age = "15", guardianName = "Jamie Santos")
        assertInvalid(ScreeningField.PRIVACY, minor.copy(privacyAcknowledged = false))
        assertTrue(screenApplicant(minor).signedConsentRequired)
    }

    @Test
    fun onlyRejectedResultsCanBeAppealedAndFilingDoesNotApprove() {
        val registration = RegistrationScreening()
        assertNull(registration.requestAppeal())
        registration.check(sample)
        assertNull(registration.requestAppeal())
        val rejectedApplicant = sample.copy(address = "Brgy. 588-A")
        registration.check(rejectedApplicant)
        val appeal = registration.requestAppeal("  Address typed incorrectly.  ")
        assertEquals(ScreeningStatus.APPEAL_REQUESTED, appeal?.status)
        assertEquals("Pending review.", appeal?.details)
        assertEquals("Address typed incorrectly.", appeal?.appealExplanation)
        assertFalse(registration.canAccessScholarships(rejectedApplicant))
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
        assertEquals(ScreeningStatus.NOT_SCREENED, registration.status)
        assertFalse(registration.canAccessScholarships(sample))
        val verified = registration.check(sample)
        assertEquals(ScreeningStatus.VERIFIED, verified.status)
        assertTrue(registration.canAccessScholarships(sample))
        repeat(5) { assertEquals(verified, registration.check(sample)) }
        assertFalse(registration.canAccessScholarships(sample.copy(address = "Brgy. 588-A")))
        assertFalse(registration.canAccessScholarships(sample.copy(age = "17")))
        assertFalse(registration.canAccessScholarships(sample.copy(privacyAcknowledged = false)))
        assertFalse(registration.canAccessScholarships(sample.copy(gradeLevel = "Grade 11")))
        registration.invalidate()
        assertNull(registration.result)
        assertEquals(ScreeningStatus.NOT_SCREENED, registration.status)
        assertFalse(registration.canAccessScholarships(sample))
        assertEquals(ScreeningStatus.INVALID, registration.check(sample.copy(age = "")).status)
        assertEquals(ScreeningStatus.VERIFIED, registration.check(sample).status)
        assertEquals(ScreeningStatus.INVALID, registration.check(sample.copy(privacyAcknowledged = false)).status)
        assertFalse(registration.canAccessScholarships(sample))
        assertEquals(ScreeningStatus.VERIFIED, registration.check(sample).status)
        assertEquals(ScreeningStatus.REJECTED, registration.check(sample.copy(address = "Brgy. 588-A")).status)
        assertFalse(registration.canAccessScholarships(sample))
    }

    private fun assertInvalid(field: ScreeningField, input: ApplicantInput) {
        val registration = RegistrationScreening()
        val result = registration.check(input)
        assertEquals(ScreeningStatus.INVALID, result.status)
        assertEquals(field, result.invalidField)
        assertFalse(registration.canAccessScholarships(input))
    }
}
