package ph.edu.pupitech.bsaeis

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var registrationForm: RegistrationForm

    internal val registrationStatus: ScreeningStatus
        get() = registrationForm.status

    internal fun canAccessScholarships(): Boolean = registrationForm.canAccessScholarships()

    private data class Scholarship(
        val name: String,
        val fundingType: String,
        val eligibleBeneficiaryClasses: List<String>,
        val minimumPercentage: Double,
        val maximumIncome: Double
    )

    private val sampleScholarships = listOf(
        Scholarship(
            name = "Barangay Scholars Program",
            fundingType = "Barangay-Managed",
            eligibleBeneficiaryClasses = listOf("Ordinary Resident", "Indigent"),
            minimumPercentage = 80.0,
            maximumIncome = 30000.0
        ),
        Scholarship(
            name = "4Ps Academic Grant",
            fundingType = "External",
            eligibleBeneficiaryClasses = listOf("4Ps Beneficiary", "Indigent"),
            minimumPercentage = 85.0,
            maximumIncome = 25000.0
        ),
        Scholarship(
            name = "PWD Education Assistance",
            fundingType = "Barangay-Managed",
            eligibleBeneficiaryClasses = listOf("PWD", "Indigent"),
            minimumPercentage = 75.0,
            maximumIncome = 35000.0
        ),
        Scholarship(
            name = "Solo Parent Scholar",
            fundingType = "External",
            eligibleBeneficiaryClasses = listOf("Solo Parent Dependent", "Indigent"),
            minimumPercentage = 82.0,
            maximumIncome = 30000.0
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom)
            insets
        }

        // FEATURE 1
        registrationForm = RegistrationForm(this, savedInstanceState, ::updateScholarshipAccess)

        // FEATURE 2
        val spScale = findViewById<Spinner>(R.id.etScale)
        val etGrade = findViewById<EditText>(R.id.etGrade)
        val etIncome = findViewById<EditText>(R.id.etIncome)
        val spFundingFilter = findViewById<Spinner>(R.id.etFundingFilter)
        val spBeneficiaryClass = findViewById<Spinner>(R.id.etBeneficiaryClass)
        val btnMatchScholarships = findViewById<Button>(R.id.btnMatchScholarships)
        val matcherResultCard = findViewById<View>(R.id.matcherResultCard)
        val tvMatcherOutput = findViewById<TextView>(R.id.tvMatcherOutput)
        val tvMatcherMessage = findViewById<TextView>(R.id.tvMatcherMessage)
        val matcherDetailsRows = findViewById<View>(R.id.matcherDetailsRows)
        val tvMatcherPercentage = findViewById<TextView>(R.id.tvMatcherPercentage)
        val tvMatcherPrograms = findViewById<TextView>(R.id.tvMatcherPrograms)

        bindSpinner(spScale, listOf(SCALE_COLLEGE, "High School / Percentage (60-100%)"))
        bindSpinner(spFundingFilter, listOf("All", "Barangay-Managed", "External"))
        bindSpinner(
            spBeneficiaryClass,
            listOf("Ordinary Resident", "Indigent", "4Ps Beneficiary", "PWD", "Solo Parent Dependent")
        )

        updateScholarshipAccess(canAccessScholarships())

        fun showMatcherError(message: String) {
            matcherResultCard.isVisible = true
            tvMatcherOutput.setTextColor(getColor(R.color.registration_rejection))
            tvMatcherOutput.text = "Please Check Your Details"
            tvMatcherMessage.text = message.removePrefix("Validation Error: ")
            tvMatcherMessage.isVisible = true
            matcherDetailsRows.isVisible = false
        }

        btnMatchScholarships.setOnClickListener {
            if (!canAccessScholarships()) {
                updateScholarshipAccess(false)
                return@setOnClickListener
            }

            val scaleInput = spScale.selectedItem?.toString().orEmpty().trim()
            val gradeInput = etGrade.text.toString().trim()
            val incomeInput = etIncome.text.toString().trim()
            val fundingFilterInput = spFundingFilter.selectedItem?.toString().orEmpty().trim()
            val beneficiaryClassInput = spBeneficiaryClass.selectedItem?.toString().orEmpty().trim()

            val gradeValidation = validateGrade(scaleInput, gradeInput)
            if (gradeValidation.error != null) {
                showMatcherError(gradeValidation.error)
                return@setOnClickListener
            }

            val income = incomeInput.toDoubleOrNull()
            if (incomeInput.isEmpty()) {
                showMatcherError("Enter monthly household income.")
                return@setOnClickListener
            }
            if (income == null || !income.isFinite()) {
                showMatcherError("Income must be a valid number.")
                return@setOnClickListener
            }
            if (income < 0.0) {
                showMatcherError("Income cannot be negative.")
                return@setOnClickListener
            }

            val fundingFilter = when (fundingFilterInput.lowercase()) {
                "", "all" -> "All"
                "barangay", "barangay-managed" -> "Barangay-Managed"
                "external" -> "External"
                else -> {
                    showMatcherError("Funding filter must be Barangay-Managed, External, or All.")
                    return@setOnClickListener
                }
            }

            if (beneficiaryClassInput.isEmpty()) {
                showMatcherError("Select a beneficiary classification.")
                return@setOnClickListener
            }

            val percentage = convertToPercentage(
                gradeValidation.scale,
                gradeValidation.grade
            )
            val matches = filterScholarships(
                sampleScholarships,
                percentage,
                income,
                fundingFilter,
                beneficiaryClassInput
            )
            val percentageText = String.format(Locale.US, "%.2f%%", percentage)

            matcherResultCard.isVisible = true
            matcherDetailsRows.isVisible = true
            tvMatcherMessage.isVisible = false
            tvMatcherPercentage.text = percentageText

            if (matches.isEmpty()) {
                tvMatcherOutput.setTextColor(getColor(R.color.registration_pending))
                tvMatcherOutput.text = "No Matching Scholarships"
                tvMatcherPrograms.text = "No scholarships match this profile. Try selecting All for the funding filter or check another classification."
            } else {
                tvMatcherOutput.setTextColor(getColor(R.color.registration_success))
                tvMatcherOutput.text = "${matches.size} Matching Scholarship${if (matches.size > 1) "s" else ""}"
                tvMatcherPrograms.text = matches.joinToString("\n\n") { scholarship ->
                    "• ${scholarship.name} (${scholarship.fundingType})\n  Grade meets the minimum and income is within the limit."
                }
            }
        }

        // FEATURE 3
        val spEvaluatorRole = findViewById<Spinner>(R.id.etEvaluatorRole)
        val spDeciderRole = findViewById<Spinner>(R.id.etDeciderRole)
        val etRemainingSlots = findViewById<EditText>(R.id.etRemainingSlots)
        val spDecision = findViewById<Spinner>(R.id.etDecision)
        val spActiveAward = findViewById<Spinner>(R.id.etActiveAward)
        val etRemarks = findViewById<EditText>(R.id.etRemarks)
        val btnRecordDecision = findViewById<Button>(R.id.btnRecordDecision)
        val tvDecisionOutput = findViewById<TextView>(R.id.tvDecisionOutput)
        val tvDecisionMessage = findViewById<TextView>(R.id.tvDecisionMessage)
        val decisionDetailsRows = findViewById<View>(R.id.decisionDetailsRows)
        val tvDecisionOfficials = findViewById<TextView>(R.id.tvDecisionOfficials)
        val tvDecisionSlots = findViewById<TextView>(R.id.tvDecisionSlots)
        val tvDecisionRemarksLabel = findViewById<TextView>(R.id.tvDecisionRemarksLabel)
        val tvDecisionRemarks = findViewById<TextView>(R.id.tvDecisionRemarks)
        val decisionInstructionsGroup = findViewById<View>(R.id.decisionInstructionsGroup)

        bindSpinner(
            spEvaluatorRole,
            listOf("Barangay Secretary", "Barangay Chairman", "Super Admin", "Other / Unauthorized")
        )
        bindSpinner(
            spDeciderRole,
            listOf("Barangay Chairman", "Barangay Secretary", "Super Admin", "Other / Unauthorized")
        )
        bindSpinner(spDecision, listOf("Approve", "Waitlist", "Reject", "Withdraw"))
        bindSpinner(spActiveAward, listOf("No", "Yes"))

        fun showDecisionBlocked(title: String, message: String) {
            tvDecisionOutput.setTextColor(getColor(R.color.registration_rejection))
            tvDecisionOutput.text = title
            tvDecisionMessage.text = message
            tvDecisionMessage.isVisible = true
            decisionDetailsRows.isVisible = false
        }

        btnRecordDecision.setOnClickListener {
            val evaluatorInput = spEvaluatorRole.selectedItem?.toString().orEmpty().trim()
            val deciderInput = spDeciderRole.selectedItem?.toString().orEmpty().trim()
            val slotsInput = etRemainingSlots.text.toString().trim()
            val decisionInput = spDecision.selectedItem?.toString().orEmpty().trim()
            val activeAwardInput = spActiveAward.selectedItem?.toString().orEmpty().trim()
            val remarksInput = etRemarks.text.toString().trim()

            if (evaluatorInput.isEmpty() ||
                deciderInput.isEmpty() ||
                slotsInput.isEmpty() ||
                decisionInput.isEmpty() ||
                activeAwardInput.isEmpty()
            ) {
                showDecisionBlocked(
                    "Validation Error",
                    "Please enter Remaining Scholarship Slots before recording a decision."
                )
                return@setOnClickListener
            }

            val remainingSlots = slotsInput.toIntOrNull()
            if (remainingSlots == null || remainingSlots < 0) {
                showDecisionBlocked(
                    "Invalid Slot Count",
                    "Remaining slots must be a non-negative whole number (0 or greater)."
                )
                return@setOnClickListener
            }

            val evaluatorRole = normalizeRole(evaluatorInput)
            val deciderRole = normalizeRole(deciderInput)

            if (deciderRole == "super admin") {
                showDecisionBlocked(
                    "Action Not Permitted",
                    "Super Admin is restricted to technical recovery and cannot issue final scholarship decisions. Remaining slots stay at $remainingSlots."
                )
                return@setOnClickListener
            }

            if (deciderRole == "secretary") {
                showDecisionBlocked(
                    "Action Not Permitted",
                    "Barangay Secretary may only evaluate and recommend; only the Barangay Chairman can issue the final decision. Remaining slots stay at $remainingSlots."
                )
                return@setOnClickListener
            }

            if (deciderRole != "chairman") {
                showDecisionBlocked(
                    "Action Not Permitted",
                    "Only the Barangay Chairman may issue the final decision. Remaining slots stay at $remainingSlots."
                )
                return@setOnClickListener
            }

            if (evaluatorRole == "super admin") {
                showDecisionBlocked(
                    "Action Not Permitted",
                    "Super Admin cannot evaluate or recommend scholarship applications. Remaining slots stay at $remainingSlots."
                )
                return@setOnClickListener
            }

            if (evaluatorRole == deciderRole) {
                showDecisionBlocked(
                    "Separation of Duties",
                    "The same official ($deciderInput) cannot both evaluate and issue the final decision. Remaining slots stay at $remainingSlots."
                )
                return@setOnClickListener
            }

            if (evaluatorRole != "secretary") {
                showDecisionBlocked(
                    "Action Not Permitted",
                    "Evaluator must be the Barangay Secretary. Remaining slots stay at $remainingSlots."
                )
                return@setOnClickListener
            }

            val hasActiveAward = when (activeAwardInput.lowercase()) {
                "yes", "y", "true", "1" -> true
                "no", "n", "false", "0" -> false
                else -> {
                    showDecisionBlocked(
                        "Validation Error",
                        "Active Approved Scholarship must be Yes or No."
                    )
                    return@setOnClickListener
                }
            }

            val normalizedDecision = when (decisionInput.lowercase()) {
                "approve", "approved" -> "Approve"
                "waitlist", "waitlisted" -> "Waitlist"
                "reject", "rejected" -> "Reject"
                "withdraw", "withdrawn" -> "Withdraw"
                else -> {
                    showDecisionBlocked(
                        "Validation Error",
                        "Decision must be Approve, Waitlist, Reject, or Withdraw."
                    )
                    return@setOnClickListener
                }
            }

            when (normalizedDecision) {
                "Approve" -> {
                    if (hasActiveAward) {
                        showDecisionBlocked(
                            "Duplicate Award Blocked",
                            "Applicant already has an active approved scholarship. Duplicate approvals are not permitted. Remaining slots stay at $remainingSlots."
                        )
                        return@setOnClickListener
                    }
                    if (remainingSlots == 0) {
                        showDecisionBlocked(
                            "No Slots Available",
                            "There are 0 remaining scholarship slots available."
                        )
                        return@setOnClickListener
                    }

                    val updatedSlots = remainingSlots - 1
                    etRemainingSlots.setText(updatedSlots.toString())
                    val slotText = if (updatedSlots == 0) {
                        "$remainingSlots → 0 (All scholarship slots filled)"
                    } else {
                        "$remainingSlots → $updatedSlots"
                    }

                    tvDecisionOutput.setTextColor(getColor(R.color.registration_success))
                    tvDecisionOutput.text = "Application Approved"
                    tvDecisionMessage.isVisible = false
                    decisionDetailsRows.isVisible = true
                    tvDecisionOfficials.text = "Evaluator: $evaluatorInput\nFinal Decider: $deciderInput"
                    tvDecisionSlots.text = slotText
                    tvDecisionRemarksLabel.text = "Remarks"
                    tvDecisionRemarks.text = if (remarksInput.isEmpty()) "None" else remarksInput
                    decisionInstructionsGroup.isVisible = true
                }

                "Withdraw" -> {
                    if (remarksInput.isEmpty()) {
                        showDecisionBlocked(
                            "Withdrawal Reason Required",
                            "Please enter a withdrawal reason in Remarks before recording. Remaining slots stay at $remainingSlots."
                        )
                        return@setOnClickListener
                    }
                    tvDecisionOutput.setTextColor(getColor(R.color.registration_pending))
                    tvDecisionOutput.text = "Application Withdrawn"
                    tvDecisionMessage.isVisible = false
                    decisionDetailsRows.isVisible = true
                    tvDecisionOfficials.text = "Evaluator: $evaluatorInput\nFinal Decider: $deciderInput"
                    tvDecisionSlots.text = "$remainingSlots (unchanged)"
                    tvDecisionRemarksLabel.text = "Withdrawal Reason"
                    tvDecisionRemarks.text = remarksInput
                    decisionInstructionsGroup.isVisible = false
                }

                else -> {
                    val statusColor = if (normalizedDecision == "Reject") {
                        R.color.registration_rejection
                    } else {
                        R.color.registration_pending
                    }
                    val statusLabel = if (normalizedDecision == "Reject") {
                        "Application Rejected"
                    } else {
                        "Application Waitlisted"
                    }
                    tvDecisionOutput.setTextColor(getColor(statusColor))
                    tvDecisionOutput.text = statusLabel
                    tvDecisionMessage.isVisible = false
                    decisionDetailsRows.isVisible = true
                    tvDecisionOfficials.text = "Evaluator: $evaluatorInput\nFinal Decider: $deciderInput"
                    tvDecisionSlots.text = "$remainingSlots (unchanged)"
                    tvDecisionRemarksLabel.text = "Remarks"
                    tvDecisionRemarks.text = if (remarksInput.isEmpty()) "None" else remarksInput
                    decisionInstructionsGroup.isVisible = false
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        registrationForm.savePrivacyState(outState)
    }

    private fun bindSpinner(spinner: Spinner, options: List<String>) {
        spinner.adapter = ArrayAdapter(this, R.layout.registration_spinner_item, options).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }

    private fun updateScholarshipAccess(unlocked: Boolean) {
        findViewById<View>(R.id.scholarshipMatcherForm).isVisible = unlocked
        findViewById<TextView>(R.id.tvMatcherLocked).isVisible = !unlocked
        findViewById<Button>(R.id.btnMatchScholarships).isEnabled = unlocked
        if (!unlocked) {
            findViewById<View>(R.id.matcherResultCard).isVisible = false
            findViewById<TextView>(R.id.tvMatcherOutput).text = ""
        }
    }

    private fun filterScholarships(
        scholarships: List<Scholarship>,
        percentage: Double,
        income: Double,
        fundingFilter: String,
        beneficiaryClass: String
    ): List<Scholarship> {
        return scholarships.filter { scholarship ->
            val fundingMatches = fundingFilter == "All" ||
                scholarship.fundingType.equals(fundingFilter, ignoreCase = true)
            val beneficiaryMatches = scholarship.eligibleBeneficiaryClasses.any {
                it.equals(beneficiaryClass, ignoreCase = true)
            }
            val gradeMatches = percentage >= scholarship.minimumPercentage
            val incomeMatches = income <= scholarship.maximumIncome

            fundingMatches && beneficiaryMatches && gradeMatches && incomeMatches
        }
    }

    private fun normalizeRole(rawRole: String): String {
        val cleaned = rawRole.trim().lowercase()
        return when {
            cleaned.contains("super admin") || cleaned.contains("superadmin") -> "super admin"
            cleaned.contains("secretary") -> "secretary"
            cleaned.contains("chairman") -> "chairman"
            else -> cleaned
        }
    }
}