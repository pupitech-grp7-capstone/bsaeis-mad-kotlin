package ph.edu.pupitech.bsaeis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testScreenApplicant_UnderAge_ReturnsIneligible() {
        val result = screenApplicant(
            fullName = "Juan Dela Cruz",
            suffix = "",
            ageInput = "14",
            address = "Brgy. 587-A, Sta. Mesa, Manila",
            educationalLevel = "Grade 9",
            guardianName = "Maria Dela Cruz"
        )
        assertFalse(result.isEligible)
        assertTrue(result.outputMessage.contains("Applicant must be at least 15 years old"))
    }

    @Test
    fun testScreenApplicant_MinorMissingGuardian_ReturnsIneligible() {
        val result = screenApplicant(
            fullName = "Juan Dela Cruz",
            suffix = "",
            ageInput = "16",
            address = "Brgy. 587-A, Sta. Mesa, Manila",
            educationalLevel = "Grade 10",
            guardianName = ""
        )
        assertFalse(result.isEligible)
        assertTrue(result.outputMessage.contains("Parent or Guardian full name is required"))
    }

    @Test
    fun testScreenApplicant_NonResident_ReturnsIneligible() {
        val result = screenApplicant(
            fullName = "Juan Dela Cruz",
            suffix = "",
            ageInput = "18",
            address = "Brgy. 600, Sampaloc, Manila",
            educationalLevel = "1st Year College",
            guardianName = ""
        )
        assertFalse(result.isEligible)
        assertTrue(result.outputMessage.contains("verified resident of Barangay 587-A"))
    }

    @Test
    fun testScreenApplicant_ValidMinor_ReturnsEligible() {
        val result = screenApplicant(
            fullName = "Juan Dela Cruz",
            suffix = "Jr.",
            ageInput = "16",
            address = "Brgy. 587-A, Sta. Mesa, Manila",
            educationalLevel = "Grade 11",
            guardianName = "Maria Dela Cruz"
        )
        assertTrue(result.isEligible)
        assertTrue(result.outputMessage.contains("Pre-Screening Passed"))
        assertTrue(result.outputMessage.contains("Juan Dela Cruz Jr."))
    }

    @Test
    fun testConvertToPercentage_CollegeGrade5_Returns74() {
        val percentage = convertToPercentage(SCALE_COLLEGE, 5.0)
        assertEquals(74.0, percentage, 0.01)
    }

    @Test
    fun testConvertToPercentage_CollegeGrade1_25_Returns98() {
        val percentage = convertToPercentage(SCALE_COLLEGE, 1.25)
        assertEquals(98.0, percentage, 0.01)
    }

    @Test
    fun testValidateGrade_ValidCollegeGrade() {
        val validation = validateGrade(SCALE_COLLEGE, "1.75")
        assertNull(validation.error)
        assertEquals(1.75, validation.grade, 0.01)
    }

    @Test
    fun testValidateIncome_ValidIncome() {
        val validation = validateIncome("15000")
        assertNull(validation.error)
        assertEquals(15000.0, validation.income, 0.01)
    }
}
