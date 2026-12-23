package com.family.recipefinder.ui.favourites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.ui.components.Art
import com.family.recipefinder.ui.components.BackLink
import com.family.recipefinder.ui.components.FilledPillButton
import com.family.recipefinder.ui.components.MessagePanel
import com.family.recipefinder.ui.components.RecipeCard
import com.family.recipefinder.ui.components.Screen
import com.family.recipefinder.ui.components.pageWidth
import com.family.recipefinder.ui.components.topPadding
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType

/** @param recipes null while they are being read from the phone. */
@Composable
fun FavouritesScreen(recipes: List<Recipe>?, photos: DishPhotos, onBack: () -> Unit, onOpen: (Recipe) -> Unit) {
    val colors = AppTheme.colors
    Screen(topColor = colors.background) {
        Column(Modifier.pageWidth().padding(top = topPadding(24.dp))) {
            BackLink("Ingredients", colors.green, onBack)
            Text(
                "Your favourites",
                style = AppType.screenTitle,
                color = colors.text,
                modifier = Modifier.padding(vertical = 16.dp).semantics { heading() },
            )
            when {
                recipes == null -> Unit
                recipes.isEmpty() -> MessagePanel(
                    Art.EMPTY_POT,
                    "No favourites yet",
                    "Save a recipe you like and it will be here, even without internet.",
                ) { FilledPillButton("Find something to cook", colors.terracottaButton, onBack) }

                else -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    recipes.forEachIndexed { index, recipe ->
                        RecipeCard(recipe, colors.bands[index % colors.bands.size], photos, showMissing = false, onClick = { onOpen(recipe) })
                    }
                }
            }
        }
    }
}
