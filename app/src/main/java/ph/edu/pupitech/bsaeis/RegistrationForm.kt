package ph.edu.pupitech.bsaeis

import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.text.method.TextKeyListener
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged

internal class RegistrationForm(
    private val activity: MainActivity,
    savedState: Bundle?,
    private val onScholarshipAccessChanged: (Boolean) -> Unit
) {
    private val screening = RegistrationScreening()
    private val scroll = activity.findViewById<ScrollView>(R.id.main)
    private val firstName = activity.findViewById<EditText>(R.id.etFirstName)
    private val middleName = activity.findViewById<EditText>(R.id.etMiddleName)
    private val lastName = activity.findViewById<EditText>(R.id.etLastName)
    private val suffix = activity.findViewById<Spinner>(R.id.etSuffix)
    private val age = activity.findViewById<EditText>(R.id.etAge)
    private val address = activity.findViewById<EditText>(R.id.etAddress)
    private val grade = activity.findViewById<Spinner>(R.id.etEducationalLevel)
    private val gradeError = activity.findViewById<TextView>(R.id.tvRegistrationGradeError)
    private val guardian = activity.findViewById<EditText>(R.id.etGuardianName)
    private val guardianFields = activity.findViewById<View>(R.id.registrationGuardianFields)
    private val privacyCheckbox = activity.findViewById<CheckBox>(R.id.cbRegistrationPrivacy)
    private val privacyError = activity.findViewById<TextView>(R.id.tvRegistrationPrivacyError)
    private val resultCard = activity.findViewById<View>(R.id.registrationResult)
    private val resultText = activity.findViewById<TextView>(R.id.tvScreeningOutput)
    private val resultMessage = activity.findViewById<TextView>(R.id.tvScreeningMessage)
    private val detailsRows = activity.findViewById<View>(R.id.registrationDetailsRows)
    private val resultApplicant = activity.findViewById<TextView>(R.id.tvResultApplicant)
    private val resultAgeLevel = activity.findViewById<TextView>(R.id.tvResultAgeLevel)
    private val resultAddress = activity.findViewById<TextView>(R.id.tvResultAddress)
    private val resultConsent = activity.findViewById<TextView>(R.id.tvResultConsent)
    private val appealButton = activity.findViewById<Button>(R.id.btnRegistrationAppeal)

    private var privacyReviewed = savedState?.getBoolean(PRIVACY_REVIEWED) == true

    val status: ScreeningStatus
        get() = screening.status

    init {
        // Keep the numeric keyboard without stripping invalid characters from pasted ages.
        age.keyListener = TextKeyListener.getInstance()
        age.setRawInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED)
        setupDropdown(suffix, nameSuffixes)
        setupDropdown(grade, gradeLevels)

        for (field in listOf(firstName, middleName, lastName, age, address, guardian)) {
            field.doAfterTextChanged {
                field.error = null
                if (field == age) {
                    val ageInput = age.text.toString()
                    guardianFields.isVisible = requiresGuardian(ageInput)
                    if ((ageInput.trim().toIntOrNull() ?: 0) >= 18 && guardian.text.isNotEmpty()) {
                        guardian.text.clear()
                    }
                }
                invalidateResult()
            }
        }

        privacyCheckbox.isEnabled = true
        privacyCheckbox.isChecked =
            privacyReviewed && savedState?.getBoolean(PRIVACY_ACKNOWLEDGED) == true
        privacyCheckbox.setOnClickListener {
            if (privacyCheckbox.isChecked) {
                // Force the user to read and accept the modal before the checkbox stays checked.
                privacyCheckbox.isChecked = false
                showPrivacyNotice()
            } else {
                privacyReviewed = false
                invalidateResult()
            }
        }

        activity.findViewById<Button>(R.id.btnScreenApplicant).setOnClickListener { checkEligibility() }
        appealButton.setOnClickListener { showAppealDialog() }
    }

    fun savePrivacyState(outState: Bundle) {
        outState.putBoolean(PRIVACY_REVIEWED, privacyReviewed)
        outState.putBoolean(PRIVACY_ACKNOWLEDGED, privacyCheckbox.isChecked)
    }

    private fun setupDropdown(spinner: Spinner, options: List<String>) {
        spinner.adapter = ArrayAdapter(activity, R.layout.registration_spinner_item, options).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        var lastSelection = 0
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == lastSelection) return
                lastSelection = position
                if (spinner == grade) gradeError.isVisible = false
                invalidateResult()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                lastSelection = AdapterView.INVALID_POSITION
                invalidateResult()
            }
        }
    }

    private fun invalidateResult() {
        screening.invalidate()
        resultCard.isVisible = false
        appealButton.isVisible = false
        onScholarshipAccessChanged(false)
    }

    fun canAccessScholarships(): Boolean {
        val allowed = screening.canAccessScholarships(currentInput())
        if (!allowed && status.allowsScholarshipAccess()) invalidateResult()
        return allowed
    }

    private fun currentInput(): ApplicantInput {
        val ageInput = age.text.toString()
        return ApplicantInput(
            firstName = firstName.text.toString(),
            middleName = middleName.text.toString(),
            lastName = lastName.text.toString(),
            suffix = suffix.selectedItem?.toString().orEmpty(),
            age = ageInput,
            address = address.text.toString(),
            gradeLevel = grade.selectedItem?.toString().orEmpty(),
            guardianName = if (requiresGuardian(ageInput)) guardian.text.toString() else "",
            privacyAcknowledged = privacyReviewed && privacyCheckbox.isChecked
        )
    }

    private fun checkEligibility() {
        val input = currentInput()
        val result = screening.check(input)
        onScholarshipAccessChanged(screening.canAccessScholarships(input))
        if (result.invalidField != null) {
            resultCard.isVisible = false
            appealButton.isVisible = false
            showFieldError(result.invalidField, result.details)
            return
        }

        scroll.requestFocus()
        WindowCompat.getInsetsController(activity.window, scroll).hide(WindowInsetsCompat.Type.ime())
        showResult(result)
    }

    private fun showFieldError(field: ScreeningField, message: String) {
        val target = when (field) {
            ScreeningField.FIRST_NAME -> firstName
            ScreeningField.LAST_NAME -> lastName
            ScreeningField.AGE -> age
            ScreeningField.ADDRESS -> address
            ScreeningField.GUARDIAN -> guardian
            ScreeningField.GRADE -> {
                gradeError.text = message
                gradeError.isVisible = true
                grade
            }
            ScreeningField.PRIVACY -> {
                privacyError.text = message
                privacyError.isVisible = true
                privacyCheckbox
            }
        }
        // Show readable inline feedback in the result card instead of floating EditText tooltip popups.
        resultText.setTextColor(activity.getColor(R.color.registration_rejection))
        resultText.text = ScreeningStatus.INVALID.label
        resultMessage.text = message
        resultMessage.isVisible = true
        detailsRows.isVisible = false
        appealButton.isVisible = false
        resultCard.isVisible = true
        target.requestFocus()
        target.requestRectangleOnScreen(Rect(0, 0, target.width, target.height))
    }

    private fun showResult(result: ScreeningResult) {
        val color = when (result.status) {
            ScreeningStatus.VERIFIED -> R.color.registration_success
            ScreeningStatus.PENDING_VERIFICATION -> R.color.registration_pending
            ScreeningStatus.REJECTED -> R.color.registration_rejection
            else -> R.color.registration_info
        }
        resultText.setTextColor(activity.getColor(color))
        resultText.text = result.status.label
        val showStructured = result.status == ScreeningStatus.VERIFIED && result.applicantName.isNotEmpty()
        detailsRows.isVisible = showStructured
        resultMessage.isVisible = !showStructured
        if (showStructured) {
            resultApplicant.text = result.applicantName
            resultAgeLevel.text = result.ageAndLevel
            resultAddress.text = result.verifiedAddress
            resultConsent.text = result.consentSummary
        } else {
            resultMessage.text = result.details
        }
        appealButton.isVisible = result.status == ScreeningStatus.REJECTED
        resultCard.isVisible = true
        resultCard.doOnLayout {
            if (screening.result === result) {
                val bounds = Rect(0, 0, it.width, it.height)
                scroll.offsetDescendantRectToMyCoords(it, bounds)
                scroll.smoothScrollTo(0, bounds.top - scroll.paddingTop)
            }
        }
    }

    private fun showPrivacyNotice() {
        val notice = activity.layoutInflater.inflate(R.layout.registration_privacy_notice, null) as ScrollView
        val dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.registration_privacy_title)
            .setView(notice)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.registration_privacy_reviewed) { _, _ ->
                privacyReviewed = true
                privacyCheckbox.isChecked = true
                privacyError.isVisible = false
                invalidateResult()
            }
            .show()
        val reviewButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        reviewButton.isEnabled = false
        val enableReviewAtBottom = {
            if (notice.height > notice.paddingTop + notice.paddingBottom && !notice.canScrollVertically(1)) {
                reviewButton.isEnabled = true
            }
        }
        notice.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> enableReviewAtBottom() }
        notice.setOnScrollChangeListener { _, _, _, _, _ -> enableReviewAtBottom() }
        notice.post { enableReviewAtBottom() }
    }

    private fun showAppealDialog() {
        val result = screening.result ?: return
        if (result.status != ScreeningStatus.REJECTED) return
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Request Appeal")
            .setNegativeButton(android.R.string.cancel, null)

        val explanation = if (result.rejectionReason == RejectionReason.RESIDENCY) {
            val padding = (24 * activity.resources.displayMetrics.density).toInt()
            val field = EditText(activity).apply {
                hint = "Appeal explanation (optional)"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                filters = arrayOf(InputFilter.LengthFilter(200))
                isSaveEnabled = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
                }
            }
            val container = LinearLayout(activity).apply {
                setPadding(padding, 0, padding, 0)
                addView(field, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ))
            }
            dialog.setView(container)
            field
        } else {
            dialog.setMessage("Request a review of this result. The minimum age requirement still applies.")
            null
        }
        dialog.setPositiveButton("Submit Request") { _, _ ->
            screening.requestAppeal(explanation?.text?.toString().orEmpty())?.let { appealResult ->
                onScholarshipAccessChanged(false)
                showResult(appealResult)
            }
        }.show()
    }

    private companion object {
        const val PRIVACY_REVIEWED = "registrationPrivacyReviewed"
        const val PRIVACY_ACKNOWLEDGED = "registrationPrivacyAcknowledged"
    }
}
