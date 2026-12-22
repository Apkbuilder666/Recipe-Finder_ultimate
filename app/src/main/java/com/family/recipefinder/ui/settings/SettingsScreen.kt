package com.family.recipefinder.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.family.recipefinder.R
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiModel
import com.family.recipefinder.ui.components.BackLink
import com.family.recipefinder.ui.components.Screen
import com.family.recipefinder.ui.components.TextLink
import com.family.recipefinder.ui.components.pageWidth
import com.family.recipefinder.ui.components.topPadding
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType

@Composable
fun SettingsScreen(
    state: SettingsState,
    onBack: () -> Unit,
    onChoose: (GeminiModel) -> Unit,
    onRetry: () -> Unit,
    onSaveKey: (String) -> Boolean,
    onRemoveKey: () -> Unit,
) {
    val colors = AppTheme.colors
    Screen(topColor = colors.background) {
        Column(Modifier.pageWidth().padding(top = topPadding(24.dp))) {
            BackLink("Back", colors.green, onBack)
            Text(
                "Settings",
                style = AppType.screenTitle,
                color = colors.text,
                modifier = Modifier.padding(vertical = 16.dp).semantics { heading() },
            )
            Column(Modifier.fillMaxWidth().background(colors.card, RoundedCornerShape(24.dp)).padding(20.dp)) {
                Text("AI model", style = AppType.bodyBold, color = colors.text)
                ModelDropdown(state, onChoose, Modifier.padding(vertical = 12.dp))
                Text("Some models need billing on the app's key.", style = AppType.small, color = colors.text)
                when {
                    state.loading -> Text("Loading the list of models…", style = AppType.small, color = colors.hint)
                    state.error == AppError.KEY_MISSING -> Text(
                        "Add your API key below to load the list of models.",
                        style = AppType.small,
                        color = colors.terracotta,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    state.error != null -> {
                        Text(
                            "Couldn't load the list of models. ${state.error.message}",
                            style = AppType.small,
                            color = colors.terracotta,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        TextLink("Load again", onRetry)
                    }
                    state.chosenIsGone -> Text(
                        "This key can't use the chosen model any more. Pick another one.",
                        style = AppType.small,
                        color = colors.terracotta,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            ApiKeyCard(state, onSaveKey, onRemoveKey, Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun ApiKeyCard(state: SettingsState, onSave: (String) -> Boolean, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val focus = LocalFocusManager.current
    val links = LocalUriHandler.current
    // Plain remember on purpose: a half-typed key must not be written to the saved screen state.
    var typed by remember { mutableStateOf("") }
    var refused by remember { mutableStateOf(false) }
    fun save() {
        refused = !onSave(typed)
        if (!refused) {
            typed = ""
            focus.clearFocus()
        }
    }

    Column(
        modifier.fillMaxWidth().background(colors.card, RoundedCornerShape(24.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Gemini API key", style = AppType.bodyBold, color = colors.text)
        val status = when {
            state.ownKeyEnding != null -> {
                val works = if (state.models.isNotEmpty()) "Your key works" else "Your key is saved"
                "$works. It ends in ${state.ownKeyEnding}."
            }
            state.hasBuiltInKey -> "Using the key built into the app. Add your own to use that instead."
            else -> null
        }
        if (status != null) Text(status, style = AppType.small, color = if (state.models.isNotEmpty()) colors.green else colors.text)

        val shape = RoundedCornerShape(14.dp)
        val hint = if (state.ownKeyEnding == null) "Paste your key" else "Paste a new key"
        BasicTextField(
            value = typed,
            onValueChange = { typed = it; refused = false },
            singleLine = true,
            textStyle = AppType.body.copy(color = colors.text),
            cursorBrush = SolidColor(colors.terracotta),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (typed.isBlank()) focus.clearFocus() else save() }),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
        ) { field ->
            Row(
                Modifier.heightIn(min = 48.dp).background(colors.background, shape).border(1.dp, colors.outline, shape).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    if (typed.isEmpty()) Text(hint, style = AppType.body, color = colors.hint)
                    field()
                }
                // Inside the field, because the keyboard covers whatever is below it.
                if (typed.isNotBlank()) TextLink("Save key", ::save)
            }
        }
        if (refused) {
            Text("That doesn't look like a Gemini key. Copy the whole key and paste it again.", style = AppType.small, color = colors.terracotta)
        }
        Text("Kept only on this phone, and sent only to Google with each request.", style = AppType.small, color = colors.text)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TextLink("Get a key", {
                try {
                    links.openUri("https://aistudio.google.com/api-keys")
                } catch (_: IllegalArgumentException) {
                    // No browser on this phone.
                }
            })
            if (state.ownKeyEnding != null) TextLink("Remove key", onRemove)
        }
    }
}

@Composable
private fun ModelDropdown(state: SettingsState, onChoose: (GeminiModel) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    BoxWithConstraints(modifier) {
        val menuWidth = maxWidth
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.background)
                .border(1.dp, colors.outline, shape)
                .clickable(role = Role.DropdownList, onClickLabel = "Choose the AI model") { open = true }
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(state.chosen.label(), style = AppType.body, color = colors.text, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = colors.text, modifier = Modifier.size(14.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = colors.card,
            shape = shape,
            modifier = Modifier.width(menuWidth).heightIn(max = 420.dp),
        ) {
            // Offline there is no list, but going back to the default is always possible.
            state.models.ifEmpty { listOf(ModelRepository.DEFAULT) }.forEach { model ->
                val chosen = model.id == state.chosen.id
                DropdownMenuItem(
                    text = {
                        Box(Modifier.padding(vertical = 6.dp)) {
                            Column {
                                Text(model.label(), style = AppType.body, fontWeight = if (chosen) FontWeight.Bold else null, color = colors.text)
                                Text(model.id, style = AppType.small, color = colors.hint)
                            }
                        }
                    },
                    trailingIcon = if (chosen) {
                        { Icon(painterResource(R.drawable.ic_check), contentDescription = "Chosen", tint = colors.green, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    onClick = { open = false; onChoose(model) },
                )
            }
        }
    }
}

private fun GeminiModel.label() = if (id == ModelRepository.DEFAULT.id) "$name (default)" else name
