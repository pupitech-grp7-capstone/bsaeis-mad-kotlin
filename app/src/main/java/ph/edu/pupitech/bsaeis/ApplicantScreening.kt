package ph.edu.pupitech.bsaeis

import java.text.Normalizer
import java.util.Locale

internal val nameSuffixes = listOf("None", "Jr.", "Sr.", "II", "III", "IV", "V")
internal val gradeLevels = listOf(
    "Select Grade / Year Level", "Grade 11", "Grade 12",
    "1st Year College", "2nd Year College", "3rd Year College",
    "4th Year College", "5th Year College", "Vocational / TESDA"
)

internal enum class ScreeningStatus(val label: String) {
    NOT_SCREENED("Not Yet Screened"),
    INVALID("Check your details"),
    REJECTED("Rejected (Appealable)"),
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Verified (Registration/Account Approved)"),
    APPEAL_REQUESTED("Appeal Requested")
}

internal enum class ScreeningField { FIRST_NAME, LAST_NAME, AGE, ADDRESS, GRADE, GUARDIAN, PRIVACY }
internal enum class RejectionReason { RESIDENCY, MINIMUM_AGE }

internal data class ScreeningResult(
    val status: ScreeningStatus,
    val details: String,
    val invalidField: ScreeningField? = null,
    val rejectionReason: RejectionReason? = null,
    val appealExplanation: String = "",
    val signedConsentRequired: Boolean = false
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

private data class SampleResident(val fullName: String, val address: String)

// Fictional residents, including the Section 4.5 presentation cases.
private val sampleResidents = listOf(
    SampleResident("Alex Demo Reyes Jr.", "12 Demo Lane, Brgy. 587-A"),
    SampleResident("Mika Santos", "24 Sample Lane, Brgy. 587-A"),
    SampleResident("Juan Dela Cruz Jr.", "Brgy. 587-A"),
    SampleResident("Maria Santos", "Brgy. 587-A"),
    SampleResident("Carlos Mendoza II", "Brgy. 587-A")
)

private val barangayIdentifier = Regex(
    """(?<![\p{L}\p{N}_\p{Pd}])587\h*(?:\p{Pd}\h*)?A(?![\p{L}\p{N}_\p{Pd}])""",
    RegexOption.IGNORE_CASE
)
private val nameCharacters = Regex("""[\p{L}\p{M}\p{Zs}.'’\p{Pd}]+""")
private val separators = Regex("""[^\p{L}\p{M}\p{N}]+""")
private val barangayPrefix = Regex("""\bbrgy\b""")

private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFC)
    .lowercase(Locale.ROOT)
    .replace(separators, " ")
    .trim()

private fun normalizeAddress(address: String): String =
    normalize(address.replace(barangayIdentifier, "587A")).replace(barangayPrefix, "barangay")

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
    val address = input.address.trim()
    if (address.isEmpty()) {
        return invalid(ScreeningField.ADDRESS, "Enter your residential address.")
    }
    if (gradeLevels.indexOf(input.gradeLevel) <= 0) {
        return invalid(ScreeningField.GRADE, "Select your grade or year level.")
    }
    if (isMinor && !isValidName(input.guardianName.trim())) {
        return invalid(ScreeningField.GUARDIAN, "Enter your parent or guardian's full name.")
    }
    if (!input.privacyAcknowledged) {
        return invalid(ScreeningField.PRIVACY, "Read and acknowledge the Data Privacy Notice.")
    }

    if (age < 15) {
        return ScreeningResult(
            ScreeningStatus.REJECTED, "Applicants must be at least 15 years old.",
            rejectionReason = RejectionReason.MINIMUM_AGE
        )
    }
    if (!barangayIdentifier.containsMatchIn(address)) {
        return ScreeningResult(
            ScreeningStatus.REJECTED, "The address must include Barangay 587-A.",
            rejectionReason = RejectionReason.RESIDENCY
        )
    }

    val fullName = normalize(input.fullName())
    val normalizedAddress = normalizeAddress(address)
    val barangayOnly = normalizedAddress == normalizeAddress("Barangay 587-A")
    val matchedSample = sampleResidents.any {
        normalize(it.fullName) == fullName && (
            normalizeAddress(it.address) == normalizedAddress ||
                (barangayOnly && barangayIdentifier.containsMatchIn(it.address))
        )
    }
    if (!matchedSample) {
        return ScreeningResult(
            ScreeningStatus.PENDING_VERIFICATION,
            "No fictional resident record matches these details. Residency verification is required.",
            signedConsentRequired = isMinor
        )
    }
    return ScreeningResult(
        ScreeningStatus.VERIFIED,
        "Matched a fictional resident record. Registration approved in this offline simulation.",
        signedConsentRequired = isMinor
    )
}

internal class RegistrationScreening {
    var result: ScreeningResult? = null
        private set
    private var verifiedApplicant: ApplicantInput? = null

    val status: ScreeningStatus
        get() = result?.status ?: ScreeningStatus.NOT_SCREENED

    fun check(input: ApplicantInput): ScreeningResult = screenApplicant(input).also { checked ->
        result = checked
        verifiedApplicant = if (checked.status == ScreeningStatus.VERIFIED) input else null
    }

    fun canAccessScholarships(input: ApplicantInput): Boolean =
        status == ScreeningStatus.VERIFIED && verifiedApplicant == input

    fun invalidate() {
        result = null
        verifiedApplicant = null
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
