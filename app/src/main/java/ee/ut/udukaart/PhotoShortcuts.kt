package ee.ut.udukaart

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

data class PhotoShortcut(
    val id: String,
    val label: String,
    val link: String
)

fun shortcutDefinitions(
    albumLabel: String,
    mapLabel: String,
    districtLabel: String,
    city: String,
    district: String
): List<PhotoShortcut> = listOf(

    PhotoShortcut(
        id = "album",
        label = albumLabel,
        link = albumLink()
    ),

    PhotoShortcut(
        id = "map",
        label = mapLabel,
        link = mapLink()
    ),

    PhotoShortcut(
        id = "district",
        label = districtLabel,
        link = districtLink(
            city,
            district
        )
    )
)

fun updatePhotoShortcuts(
    context: Context,
    city: String,
    district: String
) {

    val definitions =
        shortcutDefinitions(
            albumLabel = context.getString(
                R.string.shortcut_album
            ),

            mapLabel = context.getString(
                R.string.shortcut_map
            ),

            districtLabel = context.getString(
                R.string.shortcut_district,
                district
            ),

            city = city,
            district = district
        )

    val max =
        ShortcutManagerCompat
            .getMaxShortcutCountPerActivity(
                context
            )

    val shortcuts =
        definitions.take(max)
            .map { definition ->

                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(definition.link),
                    context,
                    MainActivity::class.java
                )

                val icon =
                    when (definition.id) {

                        "album" ->
                            android.R.drawable.ic_menu_gallery

                        "map" ->
                            android.R.drawable.ic_menu_mapmode

                        else ->
                            android.R.drawable.ic_menu_mylocation
                    }

                ShortcutInfoCompat.Builder(
                    context,
                    definition.id
                )
                    .setShortLabel(
                        definition.label
                    )
                    .setIcon(
                        IconCompat.createWithResource(
                            context,
                            icon
                        )
                    )
                    .setIntent(intent)
                    .build()
            }

    ShortcutManagerCompat
        .setDynamicShortcuts(
            context,
            shortcuts
        )
}