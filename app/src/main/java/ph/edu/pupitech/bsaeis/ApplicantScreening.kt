package ph.edu.pupitech.bsaeis

internal val nameSuffixes = listOf("None", "Jr.", "Sr.", "II", "III", "IV", "V")
internal val gradeLevels = listOf(
    "Select Grade / Year Level", "Grade 11", "Grade 12",
    "1st Year College", "2nd Year College", "3rd Year College",
    "4th Year College", "5th Year College", "Vocational / TESDA"
)

internal enum class ScreeningStatus(val label: String) {
    NOT_SCREENED("Not Yet Screened"),
    INVALID("Please Check Your Details"),
    REJECTED("Not Eligible (Appealable)"),
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Eligible to Proceed"),
    APPEAL_REQUESTED("Appeal Recorded");

    fun allowsScholarshipAccess(): Boolean =
        this == VERIFIED || this == PENDING_VERIFICATION
}

internal enum class ScreeningField { FIRST_NAME, LAST_NAME, AGE, ADDRESS, GRADE, GUARDIAN, PRIVACY }
internal enum class RejectionReason { RESIDENCY, MINIMUM_AGE }

internal data class ScreeningResult(
    val status: ScreeningStatus,
    val details: String,
    val invalidField: ScreeningField? = null,
    val rejectionReason: RejectionReason? = null,
    val appealExplanation: String = "",
    val signedConsentRequired: Boolean = false,
    val applicantName: String = "",
    val ageAndLevel: String = "",
    val verifiedAddress: String = "",
    val consentSummary: String = ""
)

internal data class ApplicantInput(
    val firstName: String,
    val middleName: String,
    val lastName: String,
    val suffix: String,
    val age: String,
    val address: String,
    val gradeLevel: String,
    val guardianName: String,
    val privacyAcknowledged: Boolean
) {
    fun fullName(): String {
        val optionalSuffix = suffix.trim().takeUnless { it == nameSuffixes.first() }.orEmpty()
        return listOf(firstName, middleName, lastName, optionalSuffix)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
    }
}

private val barangay587AIdentifier = Regex(
    """(?<![\p{L}\p{N}_\p{Pd}])587\h*(?:\p{Pd}\h*)?A(?![\p{L}\p{N}_\p{Pd}])""",
    RegexOption.IGNORE_CASE
)
private val explicitBarangayMention = Regex(
    """\b(?:brgy\.?|barangay)\s+[\p{L}\p{N}\p{Pd}]+""",
    RegexOption.IGNORE_CASE
)
private val nameCharacters = Regex("""[\p{L}\p{M}\p{Zs}.'’\p{Pd}]+""")

private fun isValidName(value: String): Boolean =
    nameCharacters.matches(value) && value.codePoints().filter { Character.isLetter(it) }.count() >= 2

private fun parseScreeningAge(input: String): Int? = input.trim().toIntOrNull()?.takeIf { it in 1..120 }

internal fun requiresGuardian(age: String): Boolean = parseScreeningAge(age)?.let { it in 15..17 } == true

private fun invalid(field: ScreeningField, details: String) =
    ScreeningResult(ScreeningStatus.INVALID, details, invalidField = field)

internal fun screenApplicant(input: ApplicantInput): ScreeningResult {
    if (!isValidName(input.firstName.trim())) {
        return invalid(ScreeningField.FIRST_NAME, "Enter a first name with at least two letters.")
    }
    if (!isValidName(input.lastName.trim())) {
        return invalid(ScreeningField.LAST_NAME, "Enter a last name with at least two letters.")
    }
    val age = parseScreeningAge(input.age)
        ?: return invalid(ScreeningField.AGE, "Enter a whole-number age from 1 to 120.")
    val isMinor = age in 15..17
    val streetAddress = input.address.trim()
    if (streetAddress.isEmpty()) {
        return invalid(ScreeningField.ADDRESS, "Enter your House No. / Street address.")
    }
    if (gradeLevels.indexOf(input.gradeLevel) <= 0) {
        return invalid(ScreeningField.GRADE, "Select your grade or year level.")
    }
    if (isMinor && !isValidName(input.guardianName.trim())) {
        return invalid(ScreeningField.GUARDIAN, "Enter your parent or guardian's full name.")
    }
    if (!input.privacyAcknowledged) {
        return invalid(ScreeningField.PRIVACY, "Tap the checkbox to read and acknowledge the Data Privacy Notice.")
    }

    val fullName = input.fullName()

    if (age < 15) {
        return ScreeningResult(
            ScreeningStatus.REJECTED,
            "Applicant: $fullName\n\nApplicants must be at least 15 years old to apply for Barangay 587-A scholarships.",
            rejectionReason = RejectionReason.MINIMUM_AGE
        )
    }

    val mentionsOtherBarangay = explicitBarangayMention.containsMatchIn(streetAddress) &&
        !barangay587AIdentifier.containsMatchIn(streetAddress)
    if (mentionsOtherBarangay) {
        return ScreeningResult(
            ScreeningStatus.REJECTED,
            "Applicant: $fullName\n\nThis program is only for verified residents of Barangay 587-A.",
            rejectionReason = RejectionReason.RESIDENCY
        )
    }

    val addressDisplay = if (barangay587AIdentifier.containsMatchIn(streetAddress)) {
        streetAddress
    } else {
        "$streetAddress, Brgy. 587-A, Sta. Mesa, Manila"
    }
    val ageAndLevel = "$age yrs old • ${input.gradeLevel}"
    val consentLine = if (isMinor) {
        "Parent/Guardian: ${input.guardianName.trim()} (Signed consent required at Barangay Hall)"
    } else {
        "Adult applicant (No guardian consent needed)"
    }

    val summary = buildString {
        appendLine("Applicant: $fullName")
        appendLine("Age & Level: $ageAndLevel")
        appendLine("Address: $addressDisplay")
        append("Consent: $consentLine")
    }

    return ScreeningResult(
        ScreeningStatus.VERIFIED,
        summary,
        signedConsentRequired = isMinor,
        applicantName = fullName,
        ageAndLevel = ageAndLevel,
        verifiedAddress = addressDisplay,
        consentSummary = consentLine
    )
}

internal class RegistrationScreening {
    var result: ScreeningResult? = null
        private set
    private var eligibleApplicant: ApplicantInput? = null

    val status: ScreeningStatus
        get() = result?.status ?: ScreeningStatus.NOT_SCREENED

    fun check(input: ApplicantInput): ScreeningResult = screenApplicant(input).also { checked ->
        result = checked
        eligibleApplicant = if (checked.status.allowsScholarshipAccess()) input else null
    }

    fun canAccessScholarships(input: ApplicantInput): Boolean =
        status.allowsScholarshipAccess() && eligibleApplicant == input

    fun invalidate() {
        result = null
        eligibleApplicant = null
    }

    fun requestAppeal(explanation: String = ""): ScreeningResult? {
        val rejected = result?.takeIf { it.status == ScreeningStatus.REJECTED } ?: return null
        val minimumAge = rejected.rejectionReason == RejectionReason.MINIMUM_AGE
        return ScreeningResult(
            ScreeningStatus.APPEAL_REQUESTED,
            if (minimumAge) "Pending review. The minimum age requirement still applies." else "Pending review.",
            appealExplanation = if (minimumAge) "" else explanation.trim().take(200)
        ).also { result = it }
    }
}
