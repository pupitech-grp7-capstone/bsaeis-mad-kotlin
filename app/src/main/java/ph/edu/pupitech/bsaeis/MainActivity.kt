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
        val tvMatcherOutput = findViewById<TextView>(R.id.tvMatcherOutput)

        bindSpinner(spScale, listOf(SCALE_COLLEGE, "High School / Percentage (60-100%)"))
        bindSpinner(spFundingFilter, listOf("All", "Barangay-Managed", "External"))
        bindSpinner(
            spBeneficiaryClass,
            listOf("Ordinary Resident", "Indigent", "4Ps Beneficiary", "PWD", "Solo Parent Dependent")
        )

        updateScholarshipAccess(canAccessScholarships())

        btnMatchScholarships.setOnClickListener {
            if (!canAccessScholarships()) {
                updateScholarshipAccess(false)
                return@setOnClickListener
            }

            tvMatcherOutput.isVisible = true

            val scaleInput = spScale.selectedItem?.toString().orEmpty().trim()
            val gradeInput = etGrade.text.toString().trim()
            val incomeInput = etIncome.text.toString().trim()
            val fundingFilterInput = spFundingFilter.selectedItem?.toString().orEmpty().trim()
            val beneficiaryClassInput = spBeneficiaryClass.selectedItem?.toString().orEmpty().trim()

            val gradeValidation = validateGrade(scaleInput, gradeInput)
            if (gradeValidation.error != null) {
                tvMatcherOutput.text = gradeValidation.error
                return@setOnClickListener
            }

            val income = incomeInput.toDoubleOrNull()
            if (incomeInput.isEmpty()) {
                tvMatcherOutput.text = "Validation Error: Enter monthly household income."
                return@setOnClickListener
            }
            if (income == null || !income.isFinite()) {
                tvMatcherOutput.text = "Validation Error: Income must be a valid number."
                return@setOnClickListener
            }
            if (income < 0.0) {
                tvMatcherOutput.text = "Validation Error: Income cannot be negative."
                return@setOnClickListener
            }

            val fundingFilter = when (fundingFilterInput.lowercase()) {
                "", "all" -> "All"
                "barangay", "barangay-managed" -> "Barangay-Managed"
                "external" -> "External"
                else -> {
                    tvMatcherOutput.text =
                        "Validation Error: Funding filter must be Barangay-Managed, External, or All/blank."
                    return@setOnClickListener
                }
            }

            if (beneficiaryClassInput.isEmpty()) {
                tvMatcherOutput.text =
                    "Validation Error: Enter a beneficiary classification."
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
            tvMatcherOutput.text = buildMatcherOutput(matches, percentage)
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
                tvDecisionOutput.text =
                    "Validation Error: Please fill in Evaluator Role, Decider Role, Remaining Slots, Decision, and Active Award status."
                return@setOnClickListener
            }

            val remainingSlots = slotsInput.toIntOrNull()
            if (remainingSlots == null || remainingSlots < 0) {
                tvDecisionOutput.text =
                    "Blocked: Remaining slots must be a non-negative whole number (0 or greater)."
                return@setOnClickListener
            }

            val evaluatorRole = normalizeRole(evaluatorInput)
            val deciderRole = normalizeRole(deciderInput)

            if (deciderRole == "super admin") {
                tvDecisionOutput.text =
                    "Blocked (4-Role Rule): Super Admin is restricted to technical recovery and cannot issue final scholarship decisions.\nRemaining Slots: $remainingSlots"
                return@setOnClickListener
            }

            if (deciderRole == "secretary") {
                tvDecisionOutput.text =
                    "Blocked (4-Role Rule): Barangay Secretary may only evaluate and recommend; only the Barangay Chairman can issue the final decision.\nRemaining Slots: $remainingSlots"
                return@setOnClickListener
            }

            if (deciderRole != "chairman") {
                tvDecisionOutput.text =
                    "Blocked (4-Role Rule): Unrecognized or unauthorized decider role '$deciderInput'. Only the Barangay Chairman may issue the final decision.\nRemaining Slots: $remainingSlots"
                return@setOnClickListener
            }

            if (evaluatorRole == "super admin") {
                tvDecisionOutput.text =
                    "Blocked (4-Role Rule): Super Admin cannot evaluate or recommend scholarship applications.\nRemaining Slots: $remainingSlots"
                return@setOnClickListener
            }

            if (evaluatorRole == deciderRole) {
                tvDecisionOutput.text =
                    "Blocked (Separation of Duties): The same official ($deciderInput) cannot both evaluate and issue the final decision.\nRemaining Slots: $remainingSlots"
                return@setOnClickListener
            }

            if (evaluatorRole != "secretary") {
                tvDecisionOutput.text =
                    "Blocked (4-Role Rule): Evaluator must be the Barangay Secretary.\nRemaining Slots: $remainingSlots"
                return@setOnClickListener
            }

            val hasActiveAward = when (activeAwardInput.lowercase()) {
                "yes", "y", "true", "1" -> true
                "no", "n", "false", "0" -> false
                else -> {
                    tvDecisionOutput.text =
                        "Validation Error: Active Approved Scholarship must be 'Yes' or 'No'."
                    return@setOnClickListener
                }
            }

            val normalizedDecision = when (decisionInput.lowercase()) {
                "approve", "approved" -> "Approve"
                "waitlist", "waitlisted" -> "Waitlist"
                "reject", "rejected" -> "Reject"
                "withdraw", "withdrawn" -> "Withdraw"
                else -> {
                    tvDecisionOutput.text =
                        "Validation Error: Decision must be Approve, Waitlist, Reject, or Withdraw."
                    return@setOnClickListener
                }
            }

            when (normalizedDecision) {
                "Approve" -> {
                    if (hasActiveAward) {
                        tvDecisionOutput.text =
                            "Blocked (Single-Award Guard): Applicant already has an active approved scholarship. Duplicate approvals are not permitted.\nRemaining Slots: $remainingSlots"
                        return@setOnClickListener
                    }
                    if (remainingSlots == 0) {
                        tvDecisionOutput.text =
                            "Blocked (Slot Quota): No remaining scholarship slots available (0)."
                        return@setOnClickListener
                    }

                    val updatedSlots = remainingSlots - 1
                    etRemainingSlots.setText(updatedSlots.toString())
                    val slotWarning = if (updatedSlots == 0) {
                        "\nWARNING: Scholarship slots have now reached 0."
                    } else {
                        ""
                    }
                    val remarksText = if (remarksInput.isEmpty()) "None" else remarksInput

                    tvDecisionOutput.text = buildString {
                        appendLine("Status: Approved")
                        appendLine("Evaluator: $evaluatorInput | Final Decider: $deciderInput")
                        appendLine("Remaining Slots: $remainingSlots -> $updatedSlots$slotWarning")
                        appendLine("Remarks: $remarksText")
                        appendLine()
                        append("Barangay Hall Instructions: Please visit the Barangay 587-A Hall Scholarship Desk with your valid ID, Certificate of Registration/Enrollment, and this approval notice to finalize your grant endorsement.")
                    }
                }

                "Withdraw" -> {
                    if (remarksInput.isEmpty()) {
                        tvDecisionOutput.text =
                            "Blocked (Withdrawal Rule): A withdrawal reason is required in Remarks before recording.\nRemaining Slots: $remainingSlots"
                        return@setOnClickListener
                    }
                    tvDecisionOutput.text = buildString {
                        appendLine("Status: Withdrawn")
                        appendLine("Evaluator: $evaluatorInput | Final Decider: $deciderInput")
                        appendLine("Remaining Slots: $remainingSlots (unchanged)")
                        append("Withdrawal Reason: $remarksInput")
                    }
                }

                else -> {
                    val remarksText = if (remarksInput.isEmpty()) "None" else remarksInput
                    tvDecisionOutput.text = buildString {
                        appendLine("Status: $normalizedDecision")
                        appendLine("Evaluator: $evaluatorInput | Final Decider: $deciderInput")
                        appendLine("Remaining Slots: $remainingSlots (unchanged)")
                        append("Remarks: $remarksText")
                    }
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
            val output = findViewById<TextView>(R.id.tvMatcherOutput)
            output.text = ""
            output.isVisible = false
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

    private fun buildMatcherOutput(
        matches: List<Scholarship>,
        percentage: Double
    ): String {
        val percentageText = String.format(Locale.US, "%.2f", percentage)

        return buildString {
            appendLine("Converted Percentage: $percentageText%")
            if (matches.isEmpty()) {
                appendLine("No scholarships match this profile.")
                appendLine("Suggestion: Try All for the funding filter or another beneficiary classification.")
            } else {
                appendLine("Matching Scholarships:")
                matches.forEach { scholarship ->
                    appendLine("- ${scholarship.name} (${scholarship.fundingType})")
                    appendLine("  Reason: Grade meets the minimum and income is within the scholarship limit.")
                }
            }
            appendLine()
            append("Advisory only: This result is guidance and not a final approval.")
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