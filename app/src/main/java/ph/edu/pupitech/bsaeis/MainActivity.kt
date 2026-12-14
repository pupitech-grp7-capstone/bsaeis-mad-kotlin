package ph.edu.pupitech.bsaeis

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible

class MainActivity : AppCompatActivity() {
    private lateinit var registrationForm: RegistrationForm

    internal val registrationStatus: ScreeningStatus
        get() = registrationForm.status

    internal fun canAccessScholarships(): Boolean = registrationForm.canAccessScholarships()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
        updateScholarshipAccess(false)
        findViewById<Button>(R.id.btnMatchScholarships).setOnClickListener {
            if (!canAccessScholarships()) {
                updateScholarshipAccess(false)
                return@setOnClickListener
            }
            // The Feature 2 developer can connect the matcher after this access check.
            val output = findViewById<TextView>(R.id.tvMatcherOutput)
            output.setText(R.string.scholarship_matcher_unavailable)
            output.isVisible = true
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        registrationForm.savePrivacyState(outState)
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
