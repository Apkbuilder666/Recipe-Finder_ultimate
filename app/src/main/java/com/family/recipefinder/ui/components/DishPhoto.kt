package com.family.recipefinder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.dp
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.data.photo.PhotoResult
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType
import java.net.URLEncoder

/** Null while looking. */
@Composable
private fun rememberPhoto(photos: DishPhotos, recipe: Recipe, keep: Boolean): PhotoResult? {
    val result by produceState(photos.peek(recipe), recipe.id, keep) { value = photos.find(recipe, keep) }
    return result
}

/** The photo strip of a card. It folds away when there is no photo, leaving the card as it was. */
@Composable
fun CardPhoto(photos: DishPhotos, recipe: Recipe, keep: Boolean) {
    val result = rememberPhoto(photos, recipe, keep)
    AnimatedVisibility(result == null || result is PhotoResult.Found, exit = shrinkVertically(tween(300))) {
        Picture(result as? PhotoResult.Found, Modifier.fillMaxWidth().aspectRatio(2f))
    }
}

/** The large photo on the recipe page, with the credit that its licence asks for. */
@Composable
fun RecipePhoto(photos: DishPhotos, recipe: Recipe, keep: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val links = LocalUriHandler.current
    val result = rememberPhoto(photos, recipe, keep)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (result) {
            null, is PhotoResult.Found -> {
                val found = result as? PhotoResult.Found
                Picture(found, Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).aspectRatio(4f / 3f))
                if (found != null) {
                    Text("A real photo of ${found.photo.dish}. Yours may look different.", style = AppType.small, color = colors.text)
                    TextLink("Photo: ${found.photo.author} · ${found.photo.licence} · Wikimedia Commons", { links.open(found.photo.pageUrl) }, style = AppType.small)
                }
            }

            PhotoResult.NotFound, PhotoResult.Failed -> {
                Text(
                    if (result == PhotoResult.NotFound) "We found no real photo that is surely this dish." else "The photo couldn't be loaded.",
                    style = AppType.small,
                    color = colors.text,
                )
                TextLink("Look for photos on the web", {
                    links.open("https://www.google.com/search?udm=2&q=" + URLEncoder.encode("${recipe.title} dish", "UTF-8"))
                })
            }
        }
    }
}

@Composable
private fun Picture(found: PhotoResult.Found?, modifier: Modifier) {
    val colors = AppTheme.colors
    Crossfade(found, modifier, tween(350), label = "photo") { shown ->
        if (shown == null) {
            Box(Modifier.fillMaxSize().background(colors.outline.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                Text("Looking for a photo…", style = AppType.small, color = colors.text, modifier = Modifier.padding(8.dp))
            }
        } else {
            Image(
                remember(shown) { shown.bitmap.asImageBitmap() },
                contentDescription = "Photo of ${shown.photo.dish}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Does nothing on a phone without a browser. */
fun UriHandler.open(url: String) {
    try {
        openUri(url)
    } catch (_: IllegalArgumentException) {
        // No app can open links.
    }
}
