package com.xekep.space.ui

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import com.xekep.space.ui.space.SpaceWordmark
import com.xekep.space.ui.space.MenuCosmos
import com.xekep.space.ui.space.rememberMenuPhase
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import java.util.Locale

enum class AppLanguage(val tag: String, val nativeName: String) {
    English("en", "English"), Russian("ru", "Русский"), French("fr", "Français"),
    German("de", "Deutsch"), Chinese("zh-Hans", "简体中文");

    companion object {
        fun forLocale(locale: Locale?): AppLanguage = entries.firstOrNull {
            Locale.forLanguageTag(it.tag).language == locale?.language
        } ?: English
    }
}

class LanguageSettings(context: Context) {
    private val preferences = context.getSharedPreferences("space_language", Context.MODE_PRIVATE)
    var hasChosen by mutableStateOf(preferences.getBoolean("chosen", false)); private set

    fun choose(language: AppLanguage) {
        preferences.edit().putBoolean("chosen", true).apply()
        hasChosen = true
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }
}

@Composable
private fun LanguageChoices(current: AppLanguage, onChoose: (AppLanguage) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { language ->
            val active = language == current
            Surface(onClick = { onChoose(language) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("language-${language.tag}")
                    .semantics { selected = active; role = Role.RadioButton },
                color = if (active) Color(0xFF233340) else Color(0xC0060910),
                contentColor = if (active) Color(0xFFFFBD6B) else MaterialTheme.colorScheme.onSurface) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(language.nativeName, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (active) Text("✓", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun FirstLaunchLanguagePicker(settings: LanguageSettings) {
    val current = AppLanguage.forLocale(LocalConfiguration.current.locales[0])
    Box(Modifier.fillMaxSize().testTag("first-language-screen"), contentAlignment = Alignment.BottomCenter) {
        MenuCosmos(Modifier.fillMaxSize(), rememberMenuPhase())
        Column(Modifier.safeDrawingPadding().padding(22.dp).widthIn(max=380.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SpaceWordmark()
            Text(stringResource(R.string.choose_language), color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            LanguageChoices(current, settings::choose)
        }
    }
}

@Composable
fun LanguageMenuButton(modifier: Modifier = Modifier.fillMaxWidth()) {
    val context = LocalContext.current
    val settings = remember(context) { LanguageSettings(context) }
    val current = AppLanguage.forLocale(LocalConfiguration.current.locales[0])
    var choosing by remember { mutableStateOf(false) }
    val languageLabel = stringResource(R.string.language_setting, current.nativeName)
    TextButton(onClick = { choosing = true }, modifier = modifier.testTag("menu-language")
        .semantics { contentDescription = languageLabel }) {
        Canvas(Modifier.size(18.dp)) {
            val stroke = Stroke(1.25.dp.toPx())
            drawCircle(Color.White, style=stroke)
            drawOval(Color.White,Offset(size.width*.29f,0f),Size(size.width*.42f,size.height),style=stroke)
            drawLine(Color.White,Offset(0f,center.y),Offset(size.width,center.y),stroke.width)
        }
        Spacer(Modifier.width(8.dp))
        Text(current.nativeName,style=MaterialTheme.typography.labelLarge,color=Color.White)
    }
    if (choosing) AlertDialog(onDismissRequest = { choosing = false },
        title = { Text(stringResource(R.string.choose_language)) },
        text = {
            Box(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                LanguageChoices(current) { choosing = false; settings.choose(it) }
            }
        },
        confirmButton = {}, dismissButton = {
            TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) }
        })
}
