package com.family.recipefinder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.family.recipefinder.R
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType

@Composable
fun FilledPillButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val background by animateColorAsState(if (enabled) color else AppTheme.colors.outline, label = "button")
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = AppType.button,
            color = if (enabled) Color.White else AppTheme.colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun OutlinedPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val green = AppTheme.colors.green
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(2.dp, green, RoundedCornerShape(26.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppType.bodyBold, color = green, textAlign = TextAlign.Center)
    }
}

/** A green text link with a full-size touch area. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, style: TextStyle = AppType.bodyBold) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 44.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = style, color = AppTheme.colors.green)
    }
}

@Composable
fun BackLink(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back to", tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = AppType.bodyBold, color = color)
    }
}

@Composable
fun RoundIconButton(icon: Int, label: String, onClick: () -> Unit, background: Color, tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.size(44.dp).clip(CircleShape).background(background).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** White when off; saffron with a tick when on. */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val background by animateColorAsState(if (selected) colors.saffron else colors.card, label = "chip")
    val border by animateColorAsState(if (selected) colors.saffron else colors.outline, label = "chip border")
    val content by animateColorAsState(if (selected) colors.onBand else colors.text, label = "chip text")
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .toggleable(selected, role = Role.Checkbox) { onClick() }
            .padding(horizontal = 19.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(selected, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = content,
                modifier = Modifier.padding(end = 3.dp).size(13.dp),
            )
        }
        Text(text, style = AppType.chip, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = content)
    }
}

/** An ingredient that a tap takes off the Pantry. */
@Composable
fun RemoveChip(text: String, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(colors.card)
            .border(1.5.dp, colors.terracotta, shape)
            .clickable(role = Role.Button, onClickLabel = "Remove $text", onClick = onRemove)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, style = AppType.chip, color = colors.terracotta)
        Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = colors.terracotta, modifier = Modifier.size(12.dp))
    }
}

/** The rounded card with a coloured title band. [showMissing] is off for favourites, where the pantry may have changed. */
@Composable
fun RecipeCard(
    recipe: Recipe,
    band: Color,
    photos: DishPhotos,
    showMissing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, ambientColor = SHADOW, spotColor = SHADOW)
            .clip(shape)
            .background(colors.card)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            recipe.title,
            style = AppType.cardTitle,
            color = colors.onBand,
            modifier = Modifier.fillMaxWidth().background(band).padding(20.dp),
        )
        CardPhoto(photos, recipe, keep = !showMissing)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val kind = if (recipe.isVeg) "Veg" else "Non-veg"
            Text("${recipe.minutes} min · ${recipe.difficulty.label} · $kind", style = AppType.body, color = colors.text)
            if (showMissing) {
                val missing = recipe.missing
                Text(
                    if (missing.isEmpty()) "You have everything" else "Missing: " + missing.joinToString(", ") { it.lowercase() },
                    style = AppType.bodyBold,
                    color = if (missing.isEmpty()) colors.green else colors.terracotta,
                )
            }
        }
    }
}

private val SHADOW = Color(0x802B2118)
