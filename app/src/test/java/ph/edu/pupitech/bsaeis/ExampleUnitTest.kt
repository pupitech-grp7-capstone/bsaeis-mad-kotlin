package ph.edu.pupitech.bsaeis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {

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
