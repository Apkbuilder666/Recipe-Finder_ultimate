package com.family.recipefinder.ui.suggestions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.ui.components.Art
import com.family.recipefinder.ui.components.BackLink
import com.family.recipefinder.ui.components.CookingLoader
import com.family.recipefinder.ui.components.FilledPillButton
import com.family.recipefinder.ui.components.MessagePanel
import com.family.recipefinder.ui.components.OutlinedPillButton
import com.family.recipefinder.ui.components.RecipeCard
import com.family.recipefinder.ui.components.Screen
import com.family.recipefinder.ui.components.pageWidth
import com.family.recipefinder.ui.components.topPadding
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType

@Composable
fun SuggestionsScreen(
    state: SuggestionsState,
    photos: DishPhotos,
    onBack: () -> Unit,
    onOpen: (Recipe) -> Unit,
    onShowDifferent: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = AppTheme.colors
    Screen(topColor = colors.background) {
        Column(Modifier.pageWidth().padding(top = topPadding(24.dp))) {
            BackLink("Ingredients", colors.green, onBack)
            AnimatedContent(
                state,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
                label = "suggestions",
            ) { shown ->
                when (shown) {
                    SuggestionsState.Loading -> Column {
                        Title("Finding dishes for you")
                        CookingLoader(Modifier.padding(top = 32.dp))
                    }

                    is SuggestionsState.Ready -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Title("Here's what you can cook", bottom = 0)
                        shown.recipes.forEachIndexed { index, recipe ->
                            RecipeCard(recipe, colors.bands[index % colors.bands.size], photos, showMissing = true, onClick = { onOpen(recipe) })
                        }
                        OutlinedPillButton("Show different dishes", onShowDifferent)
                    }

                    is SuggestionsState.Failed -> ErrorPanel(shown.error, shown.detail, onShowDifferent, onOpenSettings, onBack)

                    SuggestionsState.Empty -> MessagePanel(
                        Art.EMPTY_POT,
                        "Nothing cooking yet",
                        "Pick a few ingredients and we'll suggest some dishes.",
                    ) { FilledPillButton("Choose ingredients", colors.terracottaButton, onBack) }
                }
            }
        }
    }
}

@Composable
private fun ErrorPanel(error: AppError, detail: String?, onRetry: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val colors = AppTheme.colors
    MessagePanel(Art.TIPPED_POT, error.title, error.message) {
        when (error.action) {
            AppError.Action.RETRY -> FilledPillButton("Try again", colors.terracottaButton, onRetry)
            AppError.Action.CHANGE_MODEL -> {
                FilledPillButton("Choose another model", colors.terracottaButton, onOpenSettings)
                OutlinedPillButton("Try again", onRetry)
            }
            AppError.Action.EDIT_INGREDIENTS -> {
                FilledPillButton("Change ingredients", colors.terracottaButton, onBack)
                OutlinedPillButton("Try again", onRetry)
            }
            AppError.Action.ADD_KEY -> {
                FilledPillButton("Open Settings", colors.terracottaButton, onOpenSettings)
                OutlinedPillButton("Try again", onRetry)
            }
        }
        if (detail != null) {
            SelectionContainer {
                Text(
                    "Details: $detail",
                    style = AppType.small,
                    color = colors.hint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun Title(text: String, bottom: Int = 16) {
    Text(
        text,
        style = AppType.screenTitle,
        color = AppTheme.colors.text,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = bottom.dp).semantics { heading() },
    )
}
