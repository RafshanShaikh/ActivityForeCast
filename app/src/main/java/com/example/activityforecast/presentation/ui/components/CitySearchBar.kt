package com.example.activityforecast.presentation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.activityforecast.R
import com.example.activityforecast.domain.model.City
import com.example.activityforecast.domain.validation.CitySearchValidationError
import com.example.activityforecast.domain.validation.CitySearchValidator
import com.example.activityforecast.presentation.state.SearchUiState
import kotlin.math.roundToInt

// Reusable city search bar with real-time validation, trailing clear action, and geocoding suggestion dropdown.
@Composable
fun CitySearchBar(
    query: String,
    validationError: CitySearchValidationError?,
    showMinLengthHelper: Boolean,
    searchState: SearchUiState,
    isDropdownExpanded: Boolean,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSubmitSearch: () -> Unit,
    onRetrySearch: () -> Unit,
    onDismissDropdown: () -> Unit,
    onSelectCity: (City) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val hasValidationError = validationError != null

    // Search bar container column
    Column(modifier = modifier.fillMaxWidth()) {
        // Outlined text input field for typing city names
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = hasValidationError,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                // Placeholder text displayed when input is empty
                Text(
                    text = stringResource(R.string.search_city_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                // Search or error status icon
                Icon(
                    imageVector = if (hasValidationError) Icons.Rounded.ErrorOutline else Icons.Rounded.Search,
                    contentDescription = stringResource(
                        if (hasValidationError) {
                            R.string.search_invalid_content_description
                        } else {
                            R.string.search_city_content_description
                        }
                    ),
                    tint = if (hasValidationError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            },
            trailingIcon = {
                when {
                    searchState is SearchUiState.Loading -> {
                        // Loading spinner shown while performing geocoding search
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    query.isNotEmpty() -> {
                        // Clear text icon button
                        IconButton(onClick = onClearQuery) {
                            // Clear icon
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.search_clear_content_description)
                            )
                        }
                    }
                }
            },
            supportingText = if (validationError != null || showMinLengthHelper) {
                {
                    // Validation error or helper guidance text
                    Text(
                        // Shows RED error string if invalid, OR GRAY helper prompt ("Enter 2+ letters") if single character
                        text = validationError?.let {
                            ErrorMessageFormatter.validationMessageFor(it)
                        } ?: stringResource(
                            R.string.search_min_length_helper,
                            CitySearchValidator.MIN_LETTER_COUNT
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (validationError != null) {
                            MaterialTheme.colorScheme.error  // RED text for errors
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant // GRAY text for neutral helper
                        }
                    )
                }
            } else {
                null
            },
            //Configures soft keyboard capitalization and Search Action button
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,// Capitalizes first letter of city names
                imeAction = ImeAction.Search// Changes keyboard Enter key to 'Search' magnifying glass icon
            ),
            //Handles soft keyboard 'Search' button click
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus() // Hides soft keyboard
                    onSubmitSearch() // Triggers search submit
                }
            ),
            //Customizes background and border colors for focused, unfocused, and error states
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                errorContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                errorBorderColor = MaterialTheme.colorScheme.error
            )
        )

        // Animated visibility container for suggestion dropdown
        AnimatedVisibility(
            visible = !hasValidationError && isDropdownExpanded && searchState !is SearchUiState.Idle
        ) {
            // Dropdown card surface elevation container
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                when (searchState) {
                    SearchUiState.Idle -> Unit
                    SearchUiState.Loading -> {
                        // Dropdown loading progress indicator row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Circular loading spinner
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            // Loading state status text
                            Text(
                                text = stringResource(R.string.search_loading_locations),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is SearchUiState.Empty -> {
                        // No matches found message layout row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Empty results notice text
                            Text(
                                text = stringResource(R.string.search_no_matches, searchState.query),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            // Dismiss dropdown button
                            TextButton(onClick = onDismissDropdown) {
                                // Dismiss button text label
                                Text(stringResource(R.string.action_close))
                            }
                        }
                    }
                    is SearchUiState.Error -> {
                        // Search error message layout column
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Search error title text
                            Text(
                                text = ErrorMessageFormatter.titleFor(searchState.error),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            // Search error detail description text
                            Text(
                                text = ErrorMessageFormatter.messageFor(searchState.error),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // Error action button row container
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                // Dismiss error dropdown button
                                TextButton(onClick = onDismissDropdown) {
                                    // Button text
                                    Text(stringResource(R.string.action_dismiss))
                                }
                                // Retry search button
                                TextButton(onClick = onRetrySearch) {
                                    // Refresh icon
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(16.dp)
                                    )
                                    // Retry button text
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                    is SearchUiState.Results -> {
                        // Matching city suggestion list column
                        Column(modifier = Modifier.fillMaxWidth()) {
                            searchState.cities.forEachIndexed { index, city ->
                                // Individual city suggestion result row
                                CitySuggestionRow(
                                    city = city,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSelectCity(city)  // Passes selected city to ViewModel
                                    }
                                )
                                // Adds a horizontal divider line between suggestion items
                                if (index < searchState.cities.lastIndex) {
                                    // Divider between suggestion items
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Single city suggestion item row within the search dropdown list.
@Composable
private fun CitySuggestionRow(
    city: City,
    onClick: () -> Unit
) {
    // Clickable suggestion item row container
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Location pin icon
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        // City details text column
        Column(modifier = Modifier.weight(1f)) {
            // City name title text
            Text(
                text = city.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (city.locationSubtitle.isNotBlank()) {
                // Country/State subtitle text
                Text(
                    text = city.locationSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (city.elevation != 0.0) {
            // Elevation metric text badge
            Text(
                text = stringResource(R.string.elevation_meters, city.elevation.roundToInt()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
