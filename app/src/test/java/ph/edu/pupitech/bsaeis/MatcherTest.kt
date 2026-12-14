package ph.edu.pupitech.bsaeis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatcherTest {
    @Test
    fun highSchoolPassesThroughValidGrades() {
        listOf("60", "100", "85.5").forEach { input ->
            val validation = validateGrade(SCALE_HIGH_SCHOOL, input)
            assertEquals(null, validation.error)
            assertEquals(input.toDouble(), convertToPercentage(validation.scale, validation.grade), 0.0)
        }
    }

    @Test
    fun highSchoolRejectsOutOfRangeGrades() {
        listOf("59.99", "100.01").forEach { input ->
            assertTrue(validateGrade(SCALE_HIGH_SCHOOL, input).error != null)
        }
    }

    @Test
    fun collegeUsesExistingGradeBands() {
        assertCollegePercentage("1.00", 98.0)
        assertCollegePercentage("1.26", 92.0)
        assertCollegePercentage("5.00", 74.0)
    }

    @Test
    fun collegeRejectsOutOfRangeGrades() {
        listOf("0.99", "5.01").forEach { input ->
            assertTrue(validateGrade(SCALE_COLLEGE, input).error != null)
        }
    }

    @Test
    fun noScaleSelectedReturnsRequiredError() {
        assertEquals(
            "Please select a grading scale.",
            validateGrade("", "85").error
        )
    }

    @Test
    fun fundingFiltersReturnOnlySelectedType() {
        assertFundingTypes("All", setOf("Barangay-Managed", "City", "National", "Private"))
        assertFundingTypes("Barangay", setOf("Barangay-Managed"))
        assertFundingTypes("City", setOf("City"))
        assertFundingTypes("National", setOf("National"))
        assertFundingTypes("Private", setOf("Private"))
        assertFundingTypes("", setOf("Barangay-Managed", "City", "National", "Private"))
    }

    @Test
    fun noMatchOutputIncludesSuggestion() {
        val output = buildMatcherOutput(
            emptyList(),
            90.0,
            SCALE_HIGH_SCHOOL,
            "City",
            "Indigent"
        )

        assertTrue(output.contains("No scholarships match"))
        assertTrue(output.contains("Try another funding source"))
    }

    @Test
    fun fixedBeneficiaryClassesMatchCaseInsensitively() {
        listOf(
            "Ordinary Resident",
            "4Ps Beneficiary",
            "Indigent",
            "Solo Parent"
        ).forEach { beneficiary ->
            val matches = filterScholarships(
                sampleScholarships,
                90.0,
                30000.0,
                "All",
                beneficiary.lowercase()
            )
            assertEquals(4, matches.size)
        }
    }

    @Test
    fun beneficiarySelectionErrorsAreSpecific() {
        assertEquals(
            "Please select a beneficiary class.",
            validateBeneficiaryClass("", false)
        )
        assertEquals(
            "Please specify your beneficiary class.",
            validateBeneficiaryClass("", true)
        )
    }

    @Test
    fun othersSpecificationMatchesOthersAndAppearsInOutput() {
        val matches = filterScholarships(
            sampleScholarships,
            90.0,
            30000.0,
            "All",
            "Senior Citizen",
            othersSelected = true
        )
        assertEquals(4, matches.size)

        val output = buildMatcherOutput(
            matches,
            90.0,
            SCALE_HIGH_SCHOOL,
            "All",
            "Senior Citizen",
            othersSelected = true
        )
        assertTrue(output.contains("Others (Senior Citizen)"))
    }

    @Test
    fun incomeCapIsEnforced() {
        assertEquals(
            4,
            filterScholarships(
                sampleScholarships,
                90.0,
                30000.0,
                "All",
                "Indigent"
            ).size
        )
        assertTrue(
            filterScholarships(
                sampleScholarships,
                90.0,
                30001.0,
                "All",
                "Indigent"
            ).isEmpty()
        )
    }

    @Test
    fun outputShowsInputsAndAdvisoryNoteWithoutRatings() {
        val output = buildMatcherOutput(
            sampleScholarships,
            90.0,
            SCALE_HIGH_SCHOOL,
            "All",
            "Indigent"
        )

        assertTrue(output.contains("Converted Percentage: 90.00%"))
        assertTrue(output.contains("Scale: $SCALE_HIGH_SCHOOL"))
        assertTrue(output.contains("Funding: All"))
        assertTrue(output.contains("Advisory only"))
        assertFalse(output.lowercase().contains("score"))
        assertFalse(output.lowercase().contains("points"))
    }

    private fun assertCollegePercentage(input: String, expected: Double) {
        val validation = validateGrade(SCALE_COLLEGE, input)
        assertEquals(null, validation.error)
        assertEquals(
            expected,
            convertToPercentage(validation.scale, validation.grade),
            0.0
        )
    }

    private fun assertFundingTypes(fundingFilter: String, expectedTypes: Set<String>) {
        val matches = filterScholarships(
            sampleScholarships,
            90.0,
            30000.0,
            fundingFilter,
            "Indigent"
        )
        assertEquals(expectedTypes, matches.map { it.fundingType }.toSet())
    }
}
