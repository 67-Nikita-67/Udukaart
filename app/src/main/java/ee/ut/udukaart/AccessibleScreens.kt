package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember

@Composable
fun AccessibleBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    val description =
        stringResource(R.string.c15_back)

    IconButton(
        onClick = onClick,
        modifier = modifier.sizeIn(
            minWidth = 48.dp,
            minHeight = 48.dp
        )
    ) {

        Icon(
            imageVector =
                Icons.AutoMirrored.Filled.ArrowBack,

            contentDescription = description
        )
    }
}

@Composable
fun AccessibleAlbumButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    FilledTonalButton(
        onClick = onClick,

        modifier = modifier
            .heightIn(min = 48.dp)
    ) {

        Icon(
            imageVector =
                Icons.Default.PhotoLibrary,

            contentDescription = null
        )

        Spacer(
            Modifier.width(8.dp)
        )

        Text(
            stringResource(
                R.string.c15_open_album
            )
        )
    }
}

@Composable
fun AccessiblePhotoCount(
    count: Int,
    modifier: Modifier = Modifier
) {

    Text(

        text = pluralStringResource(
            R.plurals.c15_photo_count,
            count,
            count
        ),

        modifier = modifier,

        style =
            MaterialTheme.typography.bodyLarge
    )
}

@Composable
fun AccessibleCoverage(
    city: String,
    percent: Double,
    modifier: Modifier = Modifier
) {

    val locale =
        androidx.compose.ui.platform
            .LocalConfiguration.current.locales[0]

    val progress =
        if (percent.isFinite()) {

            percent.coerceIn(
                0.0,
                100.0
            )

        } else {

            0.0
        }

    val formatted = remember(
        progress,
        locale
    ) {

        formatPercent(
            progress / 100.0,
            locale
        )
    }

    val progressDescription =
        stringResource(
            R.string.c15_coverage,
            formatted
        )

    Column(

        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .semantics {
                isTraversalGroup = true
            },

        verticalArrangement =
            Arrangement.spacedBy(8.dp)
    ) {

        Text(

            text = city,

            style =
                MaterialTheme.typography.headlineSmall,

            modifier = Modifier.semantics {

                heading()

                traversalIndex = 0f
            }
        )

        Text(

            text = progressDescription,

            modifier = Modifier.semantics {

                traversalIndex = 1f
            }
        )

        LinearProgressIndicator(

            progress = {
                (progress / 100.0)
                    .toFloat()
            },

            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { }
        )
    }
}

@Composable
fun AccessibleGpsCount(
    count: Int,
    modifier: Modifier = Modifier
) {

    Text(

        text = pluralStringResource(
            R.plurals.c15_gps_count,
            count,
            count
        ),

        modifier = modifier,

        style =
            MaterialTheme.typography.bodyMedium
    )
}