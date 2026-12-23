package com.family.recipefinder.ui.pantry

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.family.recipefinder.R
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.ui.components.ChoiceChip
import com.family.recipefinder.ui.components.FilledPillButton
import com.family.recipefinder.ui.components.RemoveChip
import com.family.recipefinder.ui.components.RoundIconButton
import com.family.recipefinder.ui.components.Screen
import com.family.recipefinder.ui.components.TextLink
import com.family.recipefinder.ui.components.pageWidth
import com.family.recipefinder.ui.components.topPadding
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantryScreen(
    state: PantryState,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onPick: (String) -> Unit,
    onToggle: (String) -> Unit,
    onToggleExpanded: () -> Unit,
    onForget: (String) -> Unit,
    onToggleRemoving: () -> Unit,
    onPreferences: (Preferences) -> Unit,
    onFind: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = AppTheme.colors
    val focus = LocalFocusManager.current
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    // While typing, matches and chips need the room more than the button does.
    val typing = WindowInsets.isImeVisible

    Screen(
        topColor = colors.header,
        bottomBar = {
            AnimatedVisibility(!typing) {
                Column {
                    PreferencesLink(state.preferences) { focus.clearFocus(); sheetOpen = true }
                    val count = state.selected.size
                    FilledPillButton(
                        text = when (count) {
                            0 -> "Pick some ingredients"
                            1 -> "Find recipes · 1 item"
                            else -> "Find recipes · $count items"
                        },
                        color = colors.terracottaButton,
                        enabled = count > 0,
                        onClick = { focus.clearFocus(); onFind() },
                    )
                }
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(colors.header)
                .pageWidth()
                .padding(top = topPadding(32.dp, belowStatusBar = 8.dp), bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Namaste", style = AppType.small, fontWeight = FontWeight.Bold, color = colors.onHeader, modifier = Modifier.weight(1f))
                RoundIconButton(R.drawable.ic_heart, "Favourites", onOpenFavourites, colors.headerButton, colors.onHeader)
                RoundIconButton(R.drawable.ic_sliders, "Settings", onOpenSettings, colors.headerButton, colors.onHeader)
            }
            Text(
                "What's in your kitchen?",
                style = AppType.screenTitle,
                color = colors.onHeader,
                modifier = Modifier.padding(vertical = 16.dp).semantics { heading() },
            )
            SearchField(query, onQueryChange, onDone = { if (query.isBlank()) focus.clearFocus() else onSubmitQuery() })
            SearchMatches(state, onPick, onSubmitQuery)
        }

        Column(Modifier.pageWidth().padding(top = 20.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            state.groups.forEach { group ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(group.title, style = AppType.bodyBold, color = colors.text, modifier = Modifier.semantics { heading() })
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        group.names.forEach { name ->
                            if (state.removing && name in state.added) {
                                RemoveChip(name, { onForget(name) })
                            } else {
                                ChoiceChip(name, name in state.selected, { onToggle(name) })
                            }
                        }
                    }
                }
            }
            if (state.loaded) {
                Column {
                    TextLink(if (state.expanded) "Show fewer ingredients" else "Show more ingredients", onToggleExpanded)
                    if (state.added.isNotEmpty()) TextLink(if (state.removing) "Done removing" else "Remove items I added", onToggleRemoving)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (sheetOpen) PreferencesSheet(state.preferences, onPreferences, onDismiss = { sheetOpen = false })
}

@Composable
private fun PreferencesLink(preferences: Preferences, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClickLabel = "Change preferences", onClick = onClick)
            .heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Preferences: ${preferences.summary}",
            style = AppType.small,
            color = colors.green,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(4.dp))
        Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onDone: () -> Unit) {
    val colors = AppTheme.colors
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = AppType.body.copy(color = colors.text),
        cursorBrush = SolidColor(colors.terracotta),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Type an ingredient" },
    ) { field ->
        Row(
            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(colors.card).padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Type an ingredient", style = AppType.body, color = colors.hint)
                field()
            }
            if (query.isNotEmpty()) {
                RoundIconButton(R.drawable.ic_close, "Clear", { onQueryChange("") }, colors.card, colors.hint)
            }
        }
    }
}

@Composable
private fun SearchMatches(state: PantryState, onPick: (String) -> Unit, onAddTyped: () -> Unit) {
    val colors = AppTheme.colors
    AnimatedVisibility(state.suggestions.isNotEmpty() || state.customEntry != null) {
        Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.card).padding(vertical = 4.dp)) {
            state.suggestions.forEach { name -> MatchRow(name) { onPick(name) } }
            state.customEntry?.let { MatchRow("Add \"$it\"", onAddTyped) }
        }
    }
}

@Composable
private fun MatchRow(text: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 44.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_plus), contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = AppType.body, color = colors.text)
    }
}
