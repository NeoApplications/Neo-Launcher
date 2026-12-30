package com.neoapps.neolauncher.allapps.search

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.android.launcher3.R
import com.neoapps.neolauncher.search.SearchProviderController
import com.neoapps.neolauncher.theme.OmegaAppTheme
import com.neoapps.neolauncher.util.prefs

class DockSearchBar(
    context: Context,
    private val onSearchTap: () -> Unit,
) : AbstractComposeView(context) {

    @Composable
    override fun Content() {
        OmegaAppTheme {
            val radius = context.prefs.profileWindowCornerRadius.getValue()
            val spController = SearchProviderController.getInstance(context)

            val searchProviderSelector by spController.searchProviderSelector.collectAsState(0)
            val searchProviders by spController.searchProvidersState.collectAsState()
            val searchProvider =
                remember { derivedStateOf { searchProviders[searchProviderSelector] } }
            val searchIcon = rememberAsyncImagePainter(searchProvider.value.displayIconId)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(radius.dp),
                    onClick = onSearchTap,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(24.dp),
                            painter = searchIcon,
                            contentDescription = stringResource(id = R.string.label_search),
                        )
                        Text(
                            text = stringResource(R.string.widgets_full_sheet_search_bar_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}