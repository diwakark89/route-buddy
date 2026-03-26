package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thewalkersoft.routebuddy.domain.model.Point

/**
 * Persistent search bar for geocoding address input (#17).
 *
 * @param query           Current search text.
 * @param results         Geocoding results from ViewModel.
 * @param isSearching     Whether a search request is in flight.
 * @param onQueryChange   Called on text input change.
 * @param onSearch        Called when user submits the search.
 * @param onResultSelect  Called when user taps a search result.
 * @param onClear         Called to clear the search.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressSearchBar(
    query: String,
    results: List<Point>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onResultSelect: (Point) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    DockedSearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = { newQuery ->
                    onQueryChange(newQuery)
                    expanded = newQuery.isNotBlank()
                },
                onSearch = { searchQuery ->
                    onSearch(searchQuery)
                    expanded = true
                },
                expanded = expanded,
                onExpandedChange = { expanded = it },
                placeholder = { Text("Search address or place…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            onClear()
                            expanded = false
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                }
            )
        },
        expanded = expanded && (results.isNotEmpty() || isSearching),
        onExpandedChange = { expanded = it },
        colors = SearchBarDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        if (isSearching) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn {
                items(results, key = { "${it.lat},${it.lng}" }) { point ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = point.label,
                                maxLines = 2,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        modifier = Modifier.clickable {
                            onResultSelect(point)
                            expanded = false
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

