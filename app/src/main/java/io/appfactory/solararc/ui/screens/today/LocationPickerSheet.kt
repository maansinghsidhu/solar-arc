package io.appfactory.solararc.ui.screens.today

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.WorldCity
import io.appfactory.solararc.platform.GpsLocationHelper
import io.appfactory.solararc.ui.components.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    locations: List<SavedLocation>,
    searchQuery: String,
    searchResults: List<WorldCity>,
    onQueryChange: (String) -> Unit,
    onSelectSaved: (String) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onPinCity: (WorldCity) -> Unit,
    onRequestGps: () -> Unit,
    onGpsPermissionDenied: () -> Unit,
    onAddCustomPin: (String, Double, Double, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }

    val gpsPermLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val granted = grants.values.any { it }
            if (granted) onRequestGps() else onGpsPermissionDenied()
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LocationSheetBody(
            locations = locations,
            searchQuery = searchQuery,
            searchResults = searchResults,
            onQueryChange = onQueryChange,
            onSelectSaved = onSelectSaved,
            onDeleteSaved = onDeleteSaved,
            onPinCity = onPinCity,
            onRequestGps = {
                if (GpsLocationHelper.hasLocationPermission(context)) {
                    onRequestGps()
                } else {
                    gpsPermLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }
            },
            onOpenCustomDialog = { showCustomDialog = true },
            onDismiss = onDismiss,
        )
    }

    if (showCustomDialog) {
        CustomPinDialog(
            onConfirm = { name, lat, lon, tz ->
                onAddCustomPin(name, lat, lon, tz)
                showCustomDialog = false
                onDismiss()
            },
            onDismiss = { showCustomDialog = false },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LocationSheetBody(
    locations: List<SavedLocation>,
    searchQuery: String,
    searchResults: List<WorldCity>,
    onQueryChange: (String) -> Unit,
    onSelectSaved: (String) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onPinCity: (WorldCity) -> Unit,
    onRequestGps: () -> Unit,
    onOpenCustomDialog: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Keep synchronous local state so fast IME / automated input never drops keystrokes while
    // catalog search results stream asynchronously from Dispatchers.Default.
    var localQuery by rememberSaveable { mutableStateOf(searchQuery) }
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.loc_sheet_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = localQuery,
            onValueChange = { next ->
                localQuery = next
                onQueryChange(next)
            },
            modifier = Modifier.fillMaxWidth().testTag("input_city_search"),
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.loc_cd_search))
            },
            placeholder = { Text(stringResource(R.string.loc_search_placeholder)) },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRequestGps,
                modifier = Modifier.weight(1f).testTag("btn_use_gps"),
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.loc_btn_gps), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onOpenCustomDialog,
                modifier = Modifier.weight(1f).testTag("btn_add_custom_pin"),
            ) {
                Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.loc_btn_custom_pin), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        LocationListPanel(
            locations = locations,
            searchQuery = searchQuery,
            searchResults = searchResults,
            onSelectSaved = onSelectSaved,
            onDeleteSaved = onDeleteSaved,
            onPinCity = onPinCity,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun LocationListPanel(
    locations: List<SavedLocation>,
    searchQuery: String,
    searchResults: List<WorldCity>,
    onSelectSaved: (String) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onPinCity: (WorldCity) -> Unit,
    onDismiss: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (searchQuery.isBlank()) {
            item {
                Text(
                    text = stringResource(R.string.loc_section_saved_pins, locations.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(locations, key = { it.id }) { loc ->
                SavedPinRow(
                    location = loc,
                    canDelete = locations.size > 1,
                    onSelect = {
                        onSelectSaved(loc.id)
                        onDismiss()
                    },
                    onDelete = { onDeleteSaved(loc.id) },
                )
            }
            item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
        }
        item {
            Text(
                text =
                if (searchQuery.isBlank()) {
                    stringResource(R.string.loc_section_world_catalog)
                } else {
                    stringResource(R.string.loc_section_matches, searchResults.size)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        items(searchResults, key = { it.id }) { city ->
            WorldCityRow(
                city = city,
                onClick = {
                    onPinCity(city)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun SavedPinRow(location: SavedLocation, canDelete: Boolean, onSelect: () -> Unit, onDelete: () -> Unit) {
    val coords = Formatters.formatCoordinatePair(location.latitudeDeg, location.longitudeDeg)
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .testTag("saved_loc_${location.id}")
            .clickable(onClick = onSelect),
        shape = MaterialTheme.shapes.small,
        color =
        if (location.isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(location.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${location.subtitle} · $coords",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (location.isActive) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.loc_cd_active),
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("btn_delete_pin_${location.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.loc_cd_delete_pin),
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldCityRow(city: WorldCity, onClick: () -> Unit) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .testTag("city_row_${city.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${city.name}, ${city.countryCode}", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${city.region} · ${Formatters.formatCoordinatePair(city.latitude, city.longitude)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.loc_badge_pin),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CustomPinDialog(onConfirm: (String, Double, Double, String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var latText by rememberSaveable { mutableStateOf("45.5152") }
    var lonText by rememberSaveable { mutableStateOf("-122.6784") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.loc_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.loc_field_name)) },
                    singleLine = true,
                    modifier = Modifier.testTag("input_pin_name"),
                )
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text(stringResource(R.string.loc_field_lat)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.testTag("input_pin_lat"),
                )
                OutlinedTextField(
                    value = lonText,
                    onValueChange = { lonText = it },
                    label = { Text(stringResource(R.string.loc_field_lon)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.testTag("input_pin_lon"),
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.trim().replace(',', '.').toDoubleOrNull()
                    val lon = lonText.trim().replace(',', '.').toDoubleOrNull()
                    if (!isValidCoordinate(lat, lon)) {
                        errorMsg = context.getString(R.string.loc_error_invalid_coords)
                    } else {
                        onConfirm(
                            name.ifBlank { context.getString(R.string.loc_default_custom_name) },
                            lat!!,
                            lon!!,
                            "",
                        )
                    }
                },
                modifier = Modifier.testTag("btn_save_custom_pin"),
            ) { Text(stringResource(R.string.loc_btn_save_pin)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_custom_pin")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun isValidCoordinate(lat: Double?, lon: Double?): Boolean =
    lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0
