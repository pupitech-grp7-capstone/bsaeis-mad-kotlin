package ph.edu.pupitech.bsaeis

const val SCALE_COLLEGE = "College (1.00-5.00)"
const val SCALE_HIGH_SCHOOL = "High School (60-100%)"

data class ScreeningResult(
    val isEligible: Boolean,
    val outputMessage: String
)

data class GradeValidation(
    val scale: String,
    val grade: Double,
    val error: String?
)

data class IncomeValidation(
    val income: Double,
    val error: String?
)

fun screenApplicant(
    fullName: String,
    suffix: String,
    ageInput: String,
    address: String,
    educationalLevel: String,
    guardianName: String
): ScreeningResult {
    val cleanFullName = fullName.trim()
    if (cleanFullName.isEmpty()) {
        return ScreeningResult(false, "Validation Error: Please enter applicant full name.")
    }

    val cleanAgeText = ageInput.trim()
    if (cleanAgeText.isEmpty()) {
        return ScreeningResult(false, "Validation Error: Please enter applicant age.")
    }
    val age = cleanAgeText.toIntOrNull()
    if (age == null || age !in 1..120) {
        return ScreeningResult(false, "Validation Error: Age must be a valid number between 1 and 120.")
    }
    if (age < 15) {
        return ScreeningResult(
            false,
            "Ineligible (Age Rule): Applicant must be at least 15 years old to apply for Barangay scholarships."
        )
    }

    val cleanAddress = address.trim()
    if (cleanAddress.isEmpty()) {
        return ScreeningResult(false, "Validation Error: Please enter residential address.")
    }
    val isBarangayResident = cleanAddress.lowercase().let {
        it.contains("587-a") || it.contains("587a") || it.contains("587 a") || it.contains("587")
    }
    if (!isBarangayResident) {
        return ScreeningResult(
            false,
            "Ineligible (Residency Rule): Applicant must be a verified resident of Barangay 587-A."
        )
    }

    val cleanLevel = educationalLevel.trim()
    if (cleanLevel.isEmpty()) {
        return ScreeningResult(false, "Validation Error: Please enter grade or year level.")
    }

    val cleanGuardian = guardianName.trim()
    val isMinor = age in 15..17
    if (isMinor && (cleanGuardian.isEmpty() || cleanGuardian.equals("N/A", ignoreCase = true))) {
        return ScreeningResult(
            false,
            "Ineligible (Minor Consent Rule): Parent or Guardian full name is required for minor applicants aged 15–17."
        )
    }

    val formattedName = if (suffix.trim().isNotEmpty()) "$cleanFullName ${suffix.trim()}" else cleanFullName
    val guardianDisplay = if (isMinor) cleanGuardian else "Not required (Adult)"

    val message = buildString {
        appendLine("Status: Pre-Screening Passed")
        appendLine("Applicant: $formattedName")
        appendLine("Age: $age | Residency: Verified (Barangay 587-A)")
        appendLine("Educational Level: $cleanLevel")
        appendLine("Parent/Guardian Consent: $guardianDisplay")
        append("Pre-Screening Recommendation: Eligible to proceed to Feature 2 (Scholarship Matcher).")
    }

    return ScreeningResult(true, message)
}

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
