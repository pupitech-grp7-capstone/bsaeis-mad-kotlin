package ph.edu.pupitech.bsaeis

import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    private companion object {
        const val SCALE_COLLEGE = "College (1.00-5.00)"
        const val SCALE_HIGH_SCHOOL = "High School (60-100%)"
        const val OTHERS_BENEFICIARY = "Others (please specify)"

        val FUNDING_OPTIONS = listOf("All", "Barangay", "City", "National", "Private")
        val BENEFICIARY_OPTIONS = listOf(
            "Ordinary Resident",
            "4Ps Beneficiary",
            "Indigent",
            "Solo Parent",
            OTHERS_BENEFICIARY
        )
    }

    private var othersSelected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // FEATURE 1

        // FEATURE 2
        val etScale = findViewById<AutoCompleteTextView>(R.id.etScale)
        val etGrade = findViewById<EditText>(R.id.etGrade)
        val etIncome = findViewById<EditText>(R.id.etIncome)
        val etFundingFilter =
            findViewById<AutoCompleteTextView>(R.id.etFundingFilter)
        val etBeneficiaryClass =
            findViewById<AutoCompleteTextView>(R.id.etBeneficiaryClass)
        val btnMatchScholarships = findViewById<Button>(R.id.btnMatchScholarships)
        val tvMatcherOutput = findViewById<TextView>(R.id.tvMatcherOutput)

        val scaleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            listOf(SCALE_COLLEGE, SCALE_HIGH_SCHOOL)
        )
        val fundingAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            FUNDING_OPTIONS
        )
        val beneficiaryAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            BENEFICIARY_OPTIONS
        )

        etScale.setAdapter(scaleAdapter)
        etFundingFilter.setAdapter(fundingAdapter)
        etBeneficiaryClass.setAdapter(beneficiaryAdapter)
        etFundingFilter.setText("All", false)

        etScale.setOnClickListener { etScale.showDropDown() }
        etFundingFilter.setOnClickListener { etFundingFilter.showDropDown() }
        etBeneficiaryClass.setOnClickListener { etBeneficiaryClass.showDropDown() }

        etScale.setOnItemClickListener { parent, _, position, _ ->
            etScale.setText(parent.getItemAtPosition(position).toString(), false)
        }
        etFundingFilter.setOnItemClickListener { parent, _, position, _ ->
            etFundingFilter.setText(parent.getItemAtPosition(position).toString(), false)
        }
        etBeneficiaryClass.setOnItemClickListener { parent, _, position, _ ->
            val selected = parent.getItemAtPosition(position).toString()
            if (selected == OTHERS_BENEFICIARY) {
                othersSelected = true
                etBeneficiaryClass.setText("", false)
                etBeneficiaryClass.setInputType(InputType.TYPE_CLASS_TEXT)
                etBeneficiaryClass.isFocusable = true
                etBeneficiaryClass.isFocusableInTouchMode = true
                etBeneficiaryClass.hint = "Specify beneficiary class"
                etBeneficiaryClass.requestFocus()
            } else {
                othersSelected = false
                etBeneficiaryClass.setText(selected, false)
                etBeneficiaryClass.setInputType(InputType.TYPE_NULL)
                etBeneficiaryClass.isFocusable = false
                etBeneficiaryClass.isFocusableInTouchMode = false
                etBeneficiaryClass.hint = "Select beneficiary class"
            }
        }

        btnMatchScholarships.setOnClickListener {
            val scaleInput = etScale.text.toString().trim()
            val gradeInput = etGrade.text.toString().trim()
            val incomeInput = etIncome.text.toString().trim()
            val fundingFilterInput = etFundingFilter.text.toString().trim()
            val beneficiaryClassInput = etBeneficiaryClass.text.toString().trim()

            val gradeValidation = validateGrade(scaleInput, gradeInput)
            if (gradeValidation.error != null) {
                tvMatcherOutput.text = gradeValidation.error
                return@setOnClickListener
            }

            val incomeValidation = validateIncome(incomeInput)
            if (incomeValidation.error != null) {
                tvMatcherOutput.text = incomeValidation.error
                return@setOnClickListener
            }

            val fundingFilter = normalizeFundingFilter(fundingFilterInput)
            if (fundingFilter == null) {
                tvMatcherOutput.text =
                    "Validation Error: Funding source must be All, Barangay, City, National, or Private."
                return@setOnClickListener
            }

            val beneficiaryValidation =
                validateBeneficiaryClass(beneficiaryClassInput, othersSelected)
            if (beneficiaryValidation != null) {
                tvMatcherOutput.text = beneficiaryValidation
                return@setOnClickListener
            }

            val percentage = convertToPercentage(gradeValidation.scale, gradeValidation.grade)
            val matches = filterScholarships(
                sampleScholarships,
                percentage,
                incomeValidation.income,
                fundingFilter,
                beneficiaryClassInput,
                othersSelected
            )
            tvMatcherOutput.text = buildMatcherOutput(
                matches,
                percentage,
                gradeValidation.scale,
                fundingFilter,
                beneficiaryClassInput,
                othersSelected
            )
        }

        // FEATURE 3
        val etEvaluatorRole = findViewById<EditText>(R.id.etEvaluatorRole)
        val etDeciderRole = findViewById<EditText>(R.id.etDeciderRole)
        val etRemainingSlots = findViewById<EditText>(R.id.etRemainingSlots)
        val etDecision = findViewById<EditText>(R.id.etDecision)
        val etActiveAward = findViewById<EditText>(R.id.etActiveAward)
        val etRemarks = findViewById<EditText>(R.id.etRemarks)
        val btnRecordDecision = findViewById<Button>(R.id.btnRecordDecision)
        val tvDecisionOutput = findViewById<TextView>(R.id.tvDecisionOutput)

        btnRecordDecision.setOnClickListener {
            val evaluatorInput = etEvaluatorRole.text.toString().trim()
            val deciderInput = etDeciderRole.text.toString().trim()
            val slotsInput = etRemainingSlots.text.toString().trim()
            val decisionInput = etDecision.text.toString().trim()
            val activeAwardInput = etActiveAward.text.toString().trim()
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