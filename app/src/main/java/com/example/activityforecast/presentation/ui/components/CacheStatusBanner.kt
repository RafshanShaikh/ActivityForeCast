package com.example.activityforecast.presentation.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.DataSource

// Banner displaying whether forecast data is live from Open-Meteo network or loaded from local Room cache.
@Composable
fun CacheStatusBanner(
    dataSource: DataSource,
    isStaleFallback: Boolean,
    fetchedAtEpochMillis: Long,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        isStaleFallback -> MaterialTheme.colorScheme.tertiaryContainer
        dataSource == DataSource.CACHE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val contentColor = when {
        isStaleFallback -> MaterialTheme.colorScheme.onTertiaryContainer
        dataSource == DataSource.CACHE -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val context = LocalContext.current
    val title = stringResource(
        when {
            isStaleFallback -> R.string.cache_status_offline
            dataSource == DataSource.CACHE -> R.string.cache_status_cached
            else -> R.string.cache_status_live
        }
    )
    val updatedSubtitle = stringResource(
        R.string.cache_status_updated_subtitle,
        DateFormatter.formatLastUpdated(context, fetchedAtEpochMillis)
    )

    // Banner surface container
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        // Banner content row layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cloud status indicator icon
            Icon(
                imageVector = if (isStaleFallback || dataSource == DataSource.CACHE) {
                    Icons.Rounded.CloudOff
                } else {
                    Icons.Rounded.CloudDone
                },
                contentDescription = title,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            // Cache status text details column
            Column(modifier = Modifier.weight(1f)) {
                // Primary cache status title text (e.g. Live, Cached, Offline)
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
                // Last updated timestamp subtitle text
                Text(
                    text = updatedSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
            // Manual refresh icon button
            IconButton(onClick = onRefreshClick) {
                // Refresh vector icon
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cache_refresh_content_description),
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
