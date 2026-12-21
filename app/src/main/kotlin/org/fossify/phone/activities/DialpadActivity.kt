package org.fossify.phone.activities

import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.Telephony.Sms.Intents.SECRET_CODE_ACTION
import android.telephony.TelephonyManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.fossify.commons.extensions.checkAppSideloading
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.isDefaultDialer
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.KeypadHelper
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.REQUEST_CODE_SET_DEFAULT_DIALER
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.compose.screens.DialpadScreen
import org.fossify.phone.compose.screens.DialpadScreenState
import org.fossify.phone.compose.theme.PhoneLiquidTheme
import org.fossify.phone.extensions.areMultipleSIMsAvailable
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.startAddContactIntent
import org.fossify.phone.extensions.startCallWithConfirmationCheck
import org.fossify.phone.extensions.startContactDetailsIntent
import org.fossify.phone.helpers.DIALPAD_TONE_LENGTH_MS
import org.fossify.phone.helpers.RecentsHelper
import org.fossify.phone.helpers.ToneGeneratorHelper
import org.fossify.phone.models.SpeedDial
import java.util.Locale

class DialpadActivity : SimpleActivity() {
    private var allContacts = ArrayList<Contact>()
    private var indexedContacts: List<Pair<Contact, String>> = emptyList()
    private var speedDialValues = ArrayList<SpeedDial>()
    private var privateCursor: Cursor? = null
    private var toneGeneratorHelper: ToneGeneratorHelper? = null
    private val pressedKeys = mutableSetOf<Char>()
    private var hasRussianLocale = false

    private val themeVersion = MutableStateFlow(0)
    private val uiState = MutableStateFlow(DialpadScreenState())

    private val russianCharsMap by lazy {
        hashMapOf(
            'а' to 2, 'б' to 2, 'в' to 2, 'г' to 2,
            'д' to 3, 'е' to 3, 'ё' to 3, 'ж' to 3, 'з' to 3,
            'и' to 4, 'й' to 4, 'к' to 4, 'л' to 4,
            'м' to 5, 'н' to 5, 'о' to 5, 'п' to 5,
            'р' to 6, 'с' to 6, 'т' to 6, 'у' to 6,
            'ф' to 7, 'х' to 7, 'ц' to 7, 'ч' to 7,
            'ш' to 8, 'щ' to 8, 'ъ' to 8, 'ы' to 8,
            'ь' to 9, 'э' to 9, 'ю' to 9, 'я' to 9,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (checkAppSideloading()) {
            return
        }

        hasRussianLocale = Locale.getDefault().language == "ru"
        speedDialValues = config.getSpeedDialValues()
        privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        toneGeneratorHelper = ToneGeneratorHelper(this, DIALPAD_TONE_LENGTH_MS)

        uiState.value = DialpadScreenState(
            hideNumbers = config.hideDialpadNumbers,
            hasRussianLocale = hasRussianLocale,
            enableVibration = config.dialpadVibration,
        )

        setContent {
            val tv by themeVersion.collectAsStateWithLifecycle()
            val state by uiState.collectAsStateWithLifecycle()

            PhoneLiquidTheme(themeVersion = tv) {
                DialpadScreen(
                    state = state,
                    onNavigateBack = { finish() },
                    onAddNumberToContact = { startAddContactIntent(uiState.value.inputNumber) },
                    onContactClick = { contact ->
                        startCallWithConfirmationCheck(contact)
                        clearInputWithDelay()
                    },
                    onContactAvatarClick = { contact ->
                        startContactDetailsIntent(contact)
                    },
                    onKeyDown = { char ->
                        dialpadPressed(char)
                        startDialpadTone(char)
                    },
                    onKeyUp = { char ->
                        stopDialpadTone(char)
                    },
                    onKeyLongPress = { char ->
                        performLongClick(char)
                    },
                    onBackspaceClick = { clearLastChar() },
                    onBackspaceLongClick = { clearInput() },
                    onCallClick = { initCall(uiState.value.inputNumber) },
                    onCallLongClick = { initCallWithSimSelector() },
                )
            }
        }

        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            gotContacts(contacts)
        }
    }

    override fun onResume() {
        super.onResume()
        themeVersion.update { it + 1 }
        uiState.update {
            it.copy(
                hideNumbers = config.hideDialpadNumbers,
                enableVibration = config.dialpadVibration,
            )
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode == REQUEST_CODE_SET_DEFAULT_DIALER && isDefaultDialer()) {
            dialpadValueChanged(uiState.value.inputNumber)
        }
    }

    private fun checkDialIntent(): Boolean {
        return if (
            (intent.action == Intent.ACTION_DIAL || intent.action == Intent.ACTION_VIEW) &&
            intent.data != null &&
            intent.dataString?.contains("tel:") == true
        ) {
            val number = Uri.decode(intent.dataString).substringAfter("tel:")
            updateInputNumber(number)
            true
        } else {
            false
        }
    }

    private fun gotContacts(newContacts: ArrayList<Contact>) {
        allContacts = newContacts
        val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
        if (privateContacts.isNotEmpty()) {
            allContacts.addAll(privateContacts)
            allContacts.sort()
        }

        indexedContacts = allContacts.map { contact ->
            var convertedName = KeypadHelper.convertKeypadLettersToDigits(
                contact.name.normalizeString()
            ).filterNot { it.isWhitespace() }

            if (hasRussianLocale) {
                val sb = StringBuilder(convertedName.length)
                convertedName.lowercase(Locale.getDefault()).forEach { char ->
                    sb.append(russianCharsMap.getOrElse(char) { char })
                }
                convertedName = sb.toString()
            }
            contact to convertedName
        }

        runOnUiThread {
            if (!checkDialIntent() && uiState.value.inputNumber.isEmpty()) {
                dialpadValueChanged("")
            } else {
                dialpadValueChanged(uiState.value.inputNumber)
            }
        }
    }

    private fun updateInputNumber(newValue: String) {
        uiState.update { it.copy(inputNumber = newValue) }
        dialpadValueChanged(newValue)
    }

    private fun dialpadPressed(char: Char) {
        updateInputNumber(uiState.value.inputNumber + char)
    }

    private fun clearLastChar() {
        val curr = uiState.value.inputNumber
        if (curr.isNotEmpty()) {
            updateInputNumber(curr.dropLast(1))
        }
    }

    private fun clearInput() {
        updateInputNumber("")
    }

    private fun clearInputWithDelay() {
        lifecycleScope.launch {
            delay(1000)
            clearInput()
        }
    }

    private fun dialpadValueChanged(text: String) {
        val len = text.length
        if (len > 8 && text.startsWith("*#*#") && text.endsWith("#*#*")) {
            val secretCode = text.substring(4, text.length - 4)
            if (isOreoPlus()) {
                if (isDefaultDialer()) {
                    getSystemService(TelephonyManager::class.java)?.sendDialerSpecialCode(secretCode)
                } else {
                    launchSetDefaultDialerIntent()
                }
            } else {
                val intent = Intent(SECRET_CODE_ACTION, "android_secret_code://$secretCode".toUri())
                sendBroadcast(intent)
            }
            return
        }

        val filtered = if (text.isEmpty()) {
            allContacts
        } else {
            val numberMatches = HashSet<Int>(32)
            val result = ArrayList<Contact>(32)
            for ((contact, t9Key) in indexedContacts) {
                val isNumMatch = contact.doesContainPhoneNumber(text)
                if (isNumMatch || t9Key.contains(text, true)) {
                    if (isNumMatch) numberMatches.add(contact.rawId)
                    result.add(contact)
                }
            }
            result.sortWith(compareBy { !numberMatches.contains(it.rawId) })
            result
        }

        uiState.update { it.copy(matchingContacts = filtered) }
    }

    private fun initCall(number: String, name: String? = null) {
        if (number.isNotEmpty()) {
            startCallWithConfirmationCheck(number, name ?: number)
            clearInputWithDelay()
        } else {
            RecentsHelper(this).getRecentCalls(queryLimit = 1) { recents ->
                val mostRecentNumber = recents.firstOrNull()?.phoneNumber
                if (!mostRecentNumber.isNullOrEmpty()) {
                    runOnUiThread {
                        updateInputNumber(mostRecentNumber)
                    }
                }
            }
        }
    }

    private fun initCallWithSimSelector() {
        val number = uiState.value.inputNumber
        if (areMultipleSIMsAvailable() && number.isNotEmpty()) {
            startCallWithConfirmationCheck(
                recipient = number,
                name = number,
                forceSimSelector = true,
            )
        }
    }

    private fun performLongClick(char: Char) {
        if (char == '0') {
            clearLastChar()
            dialpadPressed('+')
        } else if (char.isDigit()) {
            val id = char.digitToInt()
            if (uiState.value.inputNumber.length == 1) {
                val speedDial = speedDialValues.firstOrNull { it.id == id }
                if (speedDial?.isValid() == true) {
                    stopDialpadTone(char)
                    clearLastChar()
                    initCall(speedDial.number, speedDial.getName(this))
                }
            }
        }
    }

    private fun startDialpadTone(char: Char) {
        if (config.dialpadBeeps) {
            pressedKeys.add(char)
            toneGeneratorHelper?.startTone(char)
        }
    }

    private fun stopDialpadTone(char: Char) {
        if (config.dialpadBeeps) {
            if (!pressedKeys.remove(char)) return
            if (pressedKeys.isEmpty()) {
                toneGeneratorHelper?.stopTone()
            } else {
                startDialpadTone(pressedKeys.last())
            }
        }
    }
}
