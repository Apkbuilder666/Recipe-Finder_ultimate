package com.family.recipefinder.ui.pantry

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.family.recipefinder.R
import com.family.recipefinder.model.Diet
import com.family.recipefinder.model.Extras
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.ui.components.ChoiceChip
import com.family.recipefinder.ui.components.FilledPillButton
import com.family.recipefinder.ui.components.PageMargin
import com.family.recipefinder.ui.components.RoundIconButton
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesSheet(preferences: Preferences, onChange: (Preferences) -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = AppTheme.colors.background) {
        PreferencesContent(preferences, onChange, onDone = {
            scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
        })
    }
}

/** Every change is kept at once; "Done" only closes the sheet. */
@Composable
fun PreferencesContent(preferences: Preferences, onChange: (Preferences) -> Unit, onDone: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        // focusTarget: as in Screen, so that Android 8 doesn't jump to the allergy field when the sheet opens.
        Modifier.fillMaxWidth().focusTarget().verticalScroll(rememberScrollState()).padding(horizontal = PageMargin).padding(bottom = PageMargin),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Preferences", style = AppType.screenTitle, color = colors.text, modifier = Modifier.semantics { heading() })

        Choices("Diet", Diet.entries, { it.label }, { it == preferences.diet }) { onChange(preferences.copy(diet = it)) }
        Choices("Ingredients", Extras.entries, { it.label }, { it == preferences.extras }, note = "Water, salt, oil and turmeric are always assumed.") {
            onChange(preferences.copy(extras = it))
        }
        Choices("Cuisine", Preferences.CUISINES, { it }, { it == preferences.cuisine }) { onChange(preferences.copy(cuisine = it)) }
        Choices("Time", Preferences.TIMES, { if (it == null) "Any" else "Up to $it min" }, { it == preferences.maxMinutes }) {
            onChange(preferences.copy(maxMinutes = it))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Servings", style = AppType.bodyBold, color = colors.text, modifier = Modifier.weight(1f))
            fun step(by: Int) = onChange(preferences.copy(servings = (preferences.servings + by).coerceIn(Preferences.SERVINGS)))
            RoundIconButton(R.drawable.ic_minus, "Fewer servings", { step(-1) }, colors.card, colors.green)
            Text(
                "${preferences.servings}",
                style = AppType.section,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 48.dp).semantics { contentDescription = "${preferences.servings} servings" },
            )
            RoundIconButton(R.drawable.ic_plus, "More servings", { step(1) }, colors.card, colors.green)
        }

        fun toggleAllergy(name: String) = onChange(
            preferences.copy(allergies = if (name in preferences.allergies) preferences.allergies - name else preferences.allergies + name),
        )
        Choices(
            "Allergies",
            (Preferences.COMMON_ALLERGIES + preferences.allergies).distinct(),
            { it },
            { it in preferences.allergies },
            note = "AI can miss allergens. Always check every ingredient yourself.",
            onPick = ::toggleAllergy,
        )
        AllergyField { if (it !in preferences.allergies) toggleAllergy(it) }

        FilledPillButton("Done", colors.greenButton, onDone)
    }
}

@Composable
private fun <T> Choices(
    title: String,
    options: List<T>,
    label: (T) -> String,
    isSelected: (T) -> Boolean,
    note: String? = null,
    onPick: (T) -> Unit,
) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = AppType.bodyBold, color = colors.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { ChoiceChip(label(it), isSelected(it), { onPick(it) }) }
        }
        if (note != null) Text(note, style = AppType.small, color = colors.text)
    }
}

@Composable
private fun AllergyField(onAdd: (String) -> Unit) {
    val colors = AppTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    fun submit() {
        val name = text.trim().take(30).replaceFirstChar { it.uppercase() }
        if (name.any { it.isLetter() }) onAdd(name)
        text = ""
    }
    val shape = RoundedCornerShape(24.dp)
    BasicTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        textStyle = AppType.body.copy(color = colors.text),
        cursorBrush = SolidColor(colors.terracotta),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Another allergy" },
    ) { field ->
        Row(
            Modifier.heightIn(min = 48.dp).background(colors.card, shape).border(1.dp, colors.outline, shape).padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text("Another allergy", style = AppType.body, color = colors.hint)
                field()
            }
            if (text.isNotBlank()) RoundIconButton(R.drawable.ic_plus, "Add allergy", ::submit, colors.card, colors.green)
        }
    }
}
