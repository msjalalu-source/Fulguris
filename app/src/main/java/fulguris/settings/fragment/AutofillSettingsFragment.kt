package fulguris.settings.fragment

import android.content.Context
import android.os.Bundle
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceDataStore
import androidx.preference.PreferenceGroup
import dagger.hilt.android.AndroidEntryPoint
import fulguris.R
import fulguris.autofill.AutofillRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * Autofill details screen. Every field is saved straight into the profile kept by AutofillRepository.
 */
@AndroidEntryPoint
class AutofillSettingsFragment : AbstractSettingsFragment() {

    override fun titleResourceId(): Int {
        return R.string.settings_autofill
    }

    override fun providePreferencesXmlResource() = R.xml.preference_autofill

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        // Must be set before the screen is built
        preferenceManager.preferenceDataStore = ProfileStore(requireContext().applicationContext)
        super.onCreatePreferences(savedInstanceState, rootKey)
        showValuesAsSummary(preferenceScreen)
    }

    private fun showValuesAsSummary(group: PreferenceGroup) {
        for (i in 0 until group.preferenceCount) {
            val p = group.getPreference(i)
            if (p is PreferenceGroup) {
                showValuesAsSummary(p)
            } else if (p is EditTextPreference) {
                p.summaryProvider = Preference.SummaryProvider<EditTextPreference> { pref ->
                    pref.text?.takeIf { it.isNotBlank() } ?: "Not set"
                }
            }
        }
    }
}

/**
 * Reads and writes single profile fields. A key looks like "af.personalInfo.userNameEn" or "af.education.0.board".
 */
private class ProfileStore(private val ctx: Context) : PreferenceDataStore() {

    private fun root() = JSONObject(AutofillRepository.serializeProfile(AutofillRepository.loadProfile(ctx)))

    private fun parts(key: String) = key.removePrefix("af.").split(".")

    private fun read(key: String): Any? {
        var cur: Any? = root()
        for (p in parts(key)) {
            cur = when (cur) {
                is JSONObject -> cur.opt(p)
                is JSONArray -> cur.opt(p.toInt())
                else -> null
            }
        }
        return cur
    }

    private fun write(key: String, value: Any) {
        val r = root()
        val ps = parts(key)
        var cur: Any = r
        for (i in 0 until ps.size - 1) {
            cur = if (cur is JSONArray) cur.get(ps[i].toInt()) else (cur as JSONObject).get(ps[i])
        }
        val last = ps.last()
        if (cur is JSONArray) cur.put(last.toInt(), value) else (cur as JSONObject).put(last, value)
        AutofillRepository.saveProfile(ctx, AutofillRepository.deserializeProfile(r.toString()))
    }

    override fun getString(key: String, defValue: String?): String? = (read(key) as? String) ?: defValue
    override fun putString(key: String, value: String?) = write(key, value ?: "")
    override fun getBoolean(key: String, defValue: Boolean): Boolean = (read(key) as? Boolean) ?: defValue
    override fun putBoolean(key: String, value: Boolean) = write(key, value)
}
