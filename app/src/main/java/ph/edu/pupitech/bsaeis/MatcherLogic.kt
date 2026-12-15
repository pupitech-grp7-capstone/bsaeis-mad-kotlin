package ph.edu.pupitech.bsaeis

const val SCALE_COLLEGE = "College (1.00-5.00)"
const val SCALE_HIGH_SCHOOL = "High School (60-100%)"

data class GradeValidation(
    val scale: String,
    val grade: Double,
    val error: String?
)

data class IncomeValidation(
    val income: Double,
    val error: String?
)

fun validateGrade(scaleInput: String, gradeInput: String): GradeValidation {
    val scale = scaleInput.trim()
    if (scale.isEmpty()) {
        return GradeValidation("", 0.0, "Validation Error: Enter a grading scale: College or Percentage.")
    }

    val normalizedScale = when {
        scale.contains("college", ignoreCase = true) || scale.equals(SCALE_COLLEGE, ignoreCase = true) -> SCALE_COLLEGE
        scale.contains("percentage", ignoreCase = true) || scale.contains("high school", ignoreCase = true) || scale.equals(SCALE_HIGH_SCHOOL, ignoreCase = true) -> SCALE_HIGH_SCHOOL
        else -> ""
    }
    if (normalizedScale.isEmpty()) {
        return GradeValidation("", 0.0, "Validation Error: Grading scale must be College or Percentage.")
    }

    val gradeText = gradeInput.trim()
    if (gradeText.isEmpty()) {
        return GradeValidation(normalizedScale, 0.0, "Validation Error: Enter a grade.")
    }

    val grade = gradeText.toDoubleOrNull()
    if (grade == null || !grade.isFinite()) {
        return GradeValidation(normalizedScale, 0.0, "Validation Error: Grade must be a valid number.")
    }

    val inRange = if (normalizedScale == SCALE_COLLEGE) {
        grade in 1.0..5.0
    } else {
        grade in 60.0..100.0
    }
    if (!inRange) {
        val range = if (normalizedScale == SCALE_COLLEGE) {
            "1.00 to 5.00"
        } else {
            "60 to 100"
        }
        return GradeValidation(
            normalizedScale,
            grade,
            "Validation Error: Grade must be from $range."
        )
    }

    return GradeValidation(normalizedScale, grade, null)
}

fun convertToPercentage(scale: String, grade: Double): Double {
    return if (scale.contains("college", ignoreCase = true) || scale.equals(SCALE_COLLEGE, ignoreCase = true)) {
        when {
            grade <= 1.25 -> 98.0
            grade <= 1.50 -> 92.0
            grade <= 1.75 -> 88.0
            grade <= 2.00 -> 84.0
            grade <= 2.25 -> 80.0
            grade <= 2.50 -> 76.0
            grade <= 2.75 -> 72.0
            grade <= 3.00 -> 68.0
            grade <= 3.25 -> 64.0
            grade <= 3.50 -> 60.0
            grade <= 3.75 -> 56.0
            grade <= 4.00 -> 52.0
            grade <= 4.25 -> 48.0
            grade <= 4.50 -> 44.0
            grade <= 5.00 -> 74.0
            else -> 0.0
        }
    } else {
        grade
    }
}

fun validateIncome(incomeInput: String): IncomeValidation {
    val incomeText = incomeInput.trim()
    if (incomeText.isEmpty()) {
        return IncomeValidation(0.0, "Validation Error: Enter monthly household income.")
    }

    val income = incomeText.toDoubleOrNull()
    if (income == null || !income.isFinite()) {
        return IncomeValidation(0.0, "Validation Error: Income must be a valid number.")
    }
    if (income < 0.0) {
        return IncomeValidation(income, "Validation Error: Income cannot be negative.")
    }

    return IncomeValidation(income, null)
}
