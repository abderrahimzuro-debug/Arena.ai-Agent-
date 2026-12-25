package com.ilham.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilham.app.R
import com.ilham.app.prayer.LocationSource
import com.ilham.app.prayer.PrayerAlarmScheduler
import com.ilham.app.prayer.PrayerDay
import com.ilham.app.prayer.PrayerMoment
import com.ilham.app.prayer.PrayerSettings
import com.ilham.app.prayer.PrayerTimeCalculator
import com.ilham.app.prayer.PrayerViewModel
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PrayerScreen(viewModel: PrayerViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val locating by viewModel.locating.collectAsStateWithLifecycle()
    val scheduler = remember(context) { PrayerAlarmScheduler(context) }
    var exactAllowed by remember { mutableStateOf(scheduler.canScheduleExactAlarms()) }
    var notificationAllowed by remember { mutableStateOf(hasNotificationPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAllowed = scheduler.canScheduleExactAlarms()
                notificationAllowed = hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationAllowed = granted
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true || granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            viewModel.useGps()
        } else {
            viewModel.notify(R.string.gps_permission_denied)
        }
    }

    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbar.showSnackbar(context.getString(current))
        viewModel.clearMessage()
    }

    val date = remember(settings.timeZone, now) { now.atZone(settings.zone()).toLocalDate() }
    val today = remember(settings, date) { runCatching { PrayerTimeCalculator.calculate(settings, date) }.getOrNull() }
    val tomorrow = remember(settings, date) { runCatching { PrayerTimeCalculator.calculate(settings, date.plusDays(1)) }.getOrNull() }
    val next = today?.prayers?.firstOrNull { it.time.toInstant().isAfter(now) } ?: tomorrow?.prayers?.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PrayerHeader(settings, today, next, now)
        PrayerTimesCard(today, next)
        LocationCard(
            settings = settings,
            locating = locating,
            onSave = viewModel::saveLocation,
            onDeviceZone = viewModel::deviceTimeZone,
            onGps = {
                if (hasLocationPermission(context)) {
                    viewModel.useGps()
                } else {
                    locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            },
            onHanafi = viewModel::setHanafi,
        )
        AdhanCard(
            enabled = settings.adhanEnabled,
            exactAllowed = exactAllowed,
            notificationAllowed = notificationAllowed,
            onToggle = viewModel::setAdhanEnabled,
            onPreview = viewModel::previewAdhan,
            onStop = viewModel::stopAdhan,
            onExactPermission = {
                if (Build.VERSION.SDK_INT >= 31) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                    } catch (_: ActivityNotFoundException) {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                    }
                }
            },
            onNotificationPermission = {
                if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
        )
        Text(
            stringResource(R.string.offline_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
        )
    }
}

@Composable
private fun PrayerHeader(today: PrayerDay?, next: PrayerMoment?, now: Instant) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.prayer_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            if (today != null) {
                Text(stringResource(R.string.hijri_date), style = MaterialTheme.typography.bodySmall)
                Text(PrayerTimeCalculator.hijriLabel(today.date), style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(18.dp))
            if (next != null) {
                Text(stringResource(R.string.next_prayer), style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(next.prayer.label) + if (next.time.toLocalDate() != today?.date) " · ${stringResource(R.string.tomorrow)}" else "",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.remaining_time), style = MaterialTheme.typography.labelMedium)
                Text(
                    "\u200E${PrayerTimeCalculator.countdown(now, next)}\u200E",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text(stringResource(R.string.prayer_error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun PrayerTimesCard(today: PrayerDay?, next: PrayerMoment?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.today_prayers), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (today == null) {
                Text(stringResource(R.string.prayer_error), color = MaterialTheme.colorScheme.error)
            } else {
                today.prayers.forEachIndexed { index, moment ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    val isNext = moment.prayer == next?.prayer && moment.time.toLocalDate() == next?.time?.toLocalDate()
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isNext) Icons.Outlined.CheckCircle else Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(moment.prayer.label), modifier = Modifier.weight(1f), fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal)
                        Text(
                            "\u200E${moment.time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))}\u200E",
                            fontWeight = FontWeight.SemiBold,
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationCard(
    settings: PrayerSettings,
    locating: Boolean,
    onSave: (String, String, String) -> Unit,
    onDeviceZone: () -> String,
    onGps: () -> Unit,
    onHanafi: (Boolean) -> Unit,
) {
    var latitude by remember(settings.latitude) { mutableStateOf(settings.latitude.toString()) }
    var longitude by remember(settings.longitude) { mutableStateOf(settings.longitude.toString()) }
    var timeZone by remember(settings.timeZone) { mutableStateOf(settings.timeZone) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.location_settings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                when (settings.locationSource) {
                    LocationSource.DEFAULT -> stringResource(R.string.location_default)
                    LocationSource.MANUAL -> stringResource(R.string.location_manual)
                    LocationSource.GPS -> stringResource(R.string.location_gps)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(stringResource(R.string.location_coordinates, formatCoordinate(settings.latitude), formatCoordinate(settings.longitude)), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(latitude, { latitude = it }, modifier = Modifier.weight(1f), label = { Text(stringResource(R.string.latitude_label)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text))
                OutlinedTextField(longitude, { longitude = it }, modifier = Modifier.weight(1f), label = { Text(stringResource(R.string.longitude_label)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text))
            }
            OutlinedTextField(
                timeZone, { timeZone = it }, modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.timezone_label)) },
                supportingText = { Text(stringResource(R.string.timezone_hint)) }, singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { onSave(latitude, longitude, timeZone) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.save_location)) }
                OutlinedButton(onClick = { timeZone = onDeviceZone() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.device_timezone)) }
            }
            OutlinedButton(onClick = onGps, enabled = !locating, modifier = Modifier.fillMaxWidth()) {
                if (locating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (locating) R.string.locating else R.string.use_gps))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Text(stringResource(R.string.calculation_method), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.asr_method), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !settings.hanafi, onClick = { onHanafi(false) }, label = { Text(stringResource(R.string.shafii)) })
                FilterChip(selected = settings.hanafi, onClick = { onHanafi(true) }, label = { Text(stringResource(R.string.hanafi)) })
            }
        }
    }
}

@Composable
private fun AdhanCard(
    enabled: Boolean,
    exactAllowed: Boolean,
    notificationAllowed: Boolean,
    onToggle: (Boolean) -> Unit,
    onPreview: () -> Unit,
    onStop: () -> Unit,
    onExactPermission: () -> Unit,
    onNotificationPermission: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.adhan_settings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.adhan_enabled), modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            if (!exactAllowed && Build.VERSION.SDK_INT >= 31) {
                Text(stringResource(R.string.exact_alarm_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onExactPermission) { Text(stringResource(R.string.exact_alarm_action)) }
            }
            if (!notificationAllowed && Build.VERSION.SDK_INT >= 33) {
                Text(stringResource(R.string.notification_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onNotificationPermission) { Text(stringResource(R.string.notification_action)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onPreview, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.preview_adhan))
                }
                OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.stop_adhan))
                }
            }
        }
    }
}

private fun hasLocationPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun hasNotificationPermission(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.4f", value)
