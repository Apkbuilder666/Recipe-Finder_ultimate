package com.family.recipefinder.ui.recipe

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.family.recipefinder.R
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.model.RecipeIngredient
import com.family.recipefinder.ui.components.Art
import com.family.recipefinder.ui.components.BackLink
import com.family.recipefinder.ui.components.FilledPillButton
import com.family.recipefinder.ui.components.MessagePanel
import com.family.recipefinder.ui.components.OutlinedPillButton
import com.family.recipefinder.ui.components.RecipePhoto
import com.family.recipefinder.ui.components.Screen
import com.family.recipefinder.ui.components.pageWidth
import com.family.recipefinder.ui.components.topPadding
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType

const val EXPERIMENTAL_NOTE = "AI instructions can be wrong. Check times and doneness."

@Composable
fun RecipeScreen(
    recipe: Recipe,
    photos: DishPhotos,
    isSaved: Boolean,
    backLabel: String,
    onBack: () -> Unit,
    onSetSaved: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    // Which ingredients are ticked off, by position: a dish can list the same item twice.
    var ticked by rememberSaveable(recipe.id) { mutableStateOf(emptyList<Int>()) }

    Screen(
        topColor = colors.saffron,
        bottomBar = {
            Spacer(Modifier.height(12.dp))
            if (isSaved) {
                OutlinedPillButton("Remove from favourites", { onSetSaved(false) }, Modifier.heightIn(min = 56.dp))
            } else {
                FilledPillButton("Save to favourites", colors.greenButton, { onSetSaved(true) })
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(colors.saffron)
                .pageWidth()
                .padding(top = topPadding(20.dp), bottom = 24.dp),
        ) {
            BackLink(backLabel, colors.onBand, onBack)
            Text(
                recipe.title,
                style = AppType.recipeTitle,
                color = colors.onBand,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp).semantics { heading() },
            )
            Text("${recipe.minutes} min · Serves ${recipe.servings} · AI-generated", style = AppType.bodyBold, color = colors.onBand)
        }

        Column(Modifier.pageWidth()) {
            RecipePhoto(photos, recipe, keep = isSaved, modifier = Modifier.padding(top = 20.dp))
            Text(
                "Ingredients",
                style = AppType.section,
                color = colors.text,
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
            )
            recipe.ingredients.forEachIndexed { index, ingredient ->
                IngredientRow(ingredient, index in ticked) { on -> ticked = if (on) ticked + index else ticked - index }
            }
            HowToMake(recipe.steps)
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** The badge and the note are part of the section itself, so no recipe, new or saved, can show steps without them. */
@Composable
private fun HowToMake(steps: List<String>) {
    val colors = AppTheme.colors
    Row(
        Modifier.padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("How to make", style = AppType.section, color = colors.text, modifier = Modifier.semantics { heading() })
        Text(
            "Experimental",
            style = AppType.badge,
            color = colors.onBadge,
            modifier = Modifier.background(colors.badge, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
    Text(EXPERIMENTAL_NOTE, style = AppType.small, color = colors.terracotta, modifier = Modifier.padding(vertical = 8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEachIndexed { index, step ->
            Row(
                Modifier.fillMaxWidth().background(colors.card, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 14.5.dp).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("${index + 1}", style = AppType.cardTitle, color = colors.terracotta)
                Text(step, style = AppType.step, color = colors.text, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun IngredientRow(ingredient: RecipeIngredient, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    val fill by animateColorAsState(if (checked) colors.greenButton else colors.card, label = "tick")
    val shape = RoundedCornerShape(4.dp)
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 44.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.padding(start = 4.dp).size(16.dp).background(fill, shape).border(1.5.dp, if (checked) fill else colors.hint, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
        }
        Text(ingredient.label, style = AppType.body, color = colors.text)
    }
}

@Composable
fun RecipeMissingScreen(onBack: () -> Unit) {
    val colors = AppTheme.colors
    Screen(topColor = colors.background) {
        Column(Modifier.pageWidth().padding(top = topPadding(24.dp))) {
            BackLink("Back", colors.green, onBack)
            MessagePanel(Art.EMPTY_POT, "This recipe isn't here any more", "Go back and choose another one.")
        }
    }
}
