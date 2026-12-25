package com.example.game

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DojoSprites(
    val dojoBackdrop: ImageBitmap,
    val bomb: ImageBitmap,
    val fruits: Map<FruitKind, ImageBitmap>,
)

@Composable
fun rememberDojoSprites(): DojoSprites? {
    val context = LocalContext.current
    var sprites by remember { mutableStateOf<DojoSprites?>(null) }

    LaunchedEffect(context) {
        if (sprites == null) {
            sprites = withContext(Dispatchers.Default) {
                loadDojoSprites(context)
            }
        }
    }
    return sprites
}

private fun loadDojoSprites(context: Context): DojoSprites {
    fun decode(resId: Int): ImageBitmap {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts).asImageBitmap()
    }

    val appleBitmap = decode(R.drawable.sprite_apple)
    val fruitMap = mapOf(
        FruitKind.APPLE to appleBitmap,
        FruitKind.GOLDEN_APPLE to appleBitmap,
        FruitKind.ORANGE to decode(R.drawable.sprite_orange),
        FruitKind.WATERMELON to decode(R.drawable.sprite_watermelon),
        FruitKind.STRAWBERRY to decode(R.drawable.sprite_strawberry),
        FruitKind.PINEAPPLE to decode(R.drawable.sprite_pineapple),
    )
    return DojoSprites(
        dojoBackdrop = decode(R.drawable.img_dojo_backdrop),
        bomb = decode(R.drawable.sprite_bomb),
        fruits = fruitMap,
    )
}
