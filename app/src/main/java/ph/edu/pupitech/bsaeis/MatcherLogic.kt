package ph.edu.pupitech.bsaeis

import java.util.Locale

const val SCALE_COLLEGE = "College (1.00-5.00)"
const val SCALE_HIGH_SCHOOL = "High School (60-100%)"

data class Scholarship(
    val name: String,
    val fundingType: String,
    val eligibleBeneficiaryClasses: List<String>,
    val minimumPercentage: Double,
    val maximumIncome: Double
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

val sampleScholarships = listOf(
    Scholarship(
        name = "Barangay Scholars Program",
        fundingType = "Barangay-Managed",
        eligibleBeneficiaryClasses = listOf(
            "Ordinary Resident",
            "4Ps Beneficiary",
            "Indigent",
            "Solo Parent",
            "Others"
        ),
        minimumPercentage = 80.0,
        maximumIncome = 30000.0
    ),
    Scholarship(
        name = "City Scholars Program",
        fundingType = "City",
        eligibleBeneficiaryClasses = listOf(
            "Ordinary Resident",
            "4Ps Beneficiary",
            "Indigent",
            "Solo Parent",
            "Others"
        ),
        minimumPercentage = 80.0,
        maximumIncome = 30000.0
    ),
    Scholarship(
        name = "National Scholars Program",
        fundingType = "National",
        eligibleBeneficiaryClasses = listOf(
            "Ordinary Resident",
            "4Ps Beneficiary",
            "Indigent",
            "Solo Parent",
            "Others"
        ),
        minimumPercentage = 80.0,
        maximumIncome = 30000.0
    ),
    Scholarship(
        name = "Private Scholars Program",
        fundingType = "Private",
        eligibleBeneficiaryClasses = listOf(
            "Ordinary Resident",
            "4Ps Beneficiary",
            "Indigent",
            "Solo Parent",
            "Others"
        ),
        minimumPercentage = 80.0,
        maximumIncome = 30000.0
    )
)

fun validateGrade(scaleInput: String, gradeInput: String): GradeValidation {
    val scale = scaleInput.trim()
    if (scale.isEmpty()) {
        return GradeValidation("", 0.0, "Please select a grading scale.")
    }

    val normalizedScale = when {
        scale.equals(SCALE_COLLEGE, ignoreCase = true) -> SCALE_COLLEGE
        scale.equals(SCALE_HIGH_SCHOOL, ignoreCase = true) -> SCALE_HIGH_SCHOOL
        else -> ""
    }
    if (normalizedScale.isEmpty()) {
        return GradeValidation("", 0.0, "Please select a grading scale.")
    }

    val gradeText = gradeInput.trim()
    if (gradeText.isEmpty()) {
        return GradeValidation(normalizedScale, 0.0, "Please enter a grade.")
    }

    val grade = gradeText.toDoubleOrNull()
    if (grade == null || !grade.isFinite()) {
        return GradeValidation(normalizedScale, 0.0, "Grade must be a valid number.")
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
            "Grade must be from $range."
        )
    }

    return GradeValidation(normalizedScale, grade, null)
}

fun convertToPercentage(scale: String, grade: Double): Double {
    return if (scale.equals(SCALE_COLLEGE, ignoreCase = true)) {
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
        return IncomeValidation(0.0, "Please enter monthly household income.")
    }

    val income = incomeText.toDoubleOrNull()
    if (income == null || !income.isFinite()) {
        return IncomeValidation(0.0, "Income must be a valid number.")
    }
    if (income < 0.0) {
        return IncomeValidation(income, "Income cannot be negative.")
    }

    return IncomeValidation(income, null)
}

fun normalizeFundingFilter(fundingInput: String): String? {
    val funding = fundingInput.trim()
    if (funding.isEmpty()) {
        return "All"
    }

    return when {
        funding.equals("All", ignoreCase = true) -> "All"
        funding.equals("Barangay", ignoreCase = true) -> "Barangay"
        funding.equals("City", ignoreCase = true) -> "City"
        funding.equals("National", ignoreCase = true) -> "National"
        funding.equals("Private", ignoreCase = true) -> "Private"
        else -> null
    }
}

fun validateBeneficiaryClass(
    beneficiaryInput: String,
    othersSelected: Boolean
): String? {
    val beneficiary = beneficiaryInput.trim()
    if (beneficiary.isEmpty()) {
        return if (othersSelected) {
            "Please specify your beneficiary class."
        } else {
            "Please select a beneficiary class."
        }
    }

    return null
}

fun filterScholarships(
    scholarships: List<Scholarship>,
    percentage: Double,
    income: Double,
    fundingFilter: String,
    beneficiaryClass: String,
    othersSelected: Boolean = false
): List<Scholarship> {
    val normalizedFunding = normalizeFundingFilter(fundingFilter) ?: ""
    val fundingType = if (normalizedFunding == "Barangay") {
        "Barangay-Managed"
    } else {
        normalizedFunding
    }

    return scholarships.filter { scholarship ->
        val fundingMatches = normalizedFunding == "All" ||
            scholarship.fundingType.equals(fundingType, ignoreCase = true)
        val beneficiaryMatches = if (othersSelected) {
            scholarship.eligibleBeneficiaryClasses.any {
                it.equals("Others", ignoreCase = true)
            }
        } else {
            scholarship.eligibleBeneficiaryClasses.any {
                it.equals(beneficiaryClass, ignoreCase = true)
            }
        }
        val gradeMatches = percentage >= scholarship.minimumPercentage
        val incomeMatches = income <= scholarship.maximumIncome

        fundingMatches && beneficiaryMatches && gradeMatches && incomeMatches
    }
}

fun buildMatcherOutput(
    matches: List<Scholarship>,
    percentage: Double,
    scale: String,
    fundingFilter: String,
    beneficiaryClass: String,
    othersSelected: Boolean = false
): String {
    val percentageText = String.format(Locale.US, "%.2f", percentage)
    val beneficiaryText = if (othersSelected) {
        "Others ($beneficiaryClass)"
    } else {
        beneficiaryClass
    }

    return buildString {
        appendLine("Converted Percentage: $percentageText%")
        appendLine("Scale: $scale")
        appendLine("Funding: $fundingFilter")
        appendLine("Beneficiary: $beneficiaryText")
        if (matches.isEmpty()) {
            appendLine("No scholarships match this profile.")
            appendLine("Suggestion: Try another funding source.")
        } else {
            appendLine("Matching Scholarships:")
            matches.forEach { scholarship ->
                appendLine("- ${scholarship.name} (${scholarship.fundingType})")
                appendLine(
                    "  Reason: Grade meets the minimum and income is within the scholarship limit."
                )
            }
        }
        append("Advisory only: This result is guidance and not a final approval.")
    }
}
