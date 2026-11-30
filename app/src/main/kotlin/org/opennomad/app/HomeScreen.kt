package org.opennomad.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.opennomad.battery.BatteryViewModel
import org.opennomad.core.DefaultCatalog
import org.opennomad.core.DownloadViewModel
import org.opennomad.compass.CompassViewModel
import org.opennomad.survival.SurvivalViewModel

/**
 * TELA DE TESTE. Só observa o estado e chama ações. Sem lógica.
 * Substitua pelo seu visual quando quiser.
 */
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val compassVm: CompassViewModel = viewModel(factory = CompassViewModel.factory(context))
    val batteryVm: BatteryViewModel = viewModel(factory = BatteryViewModel.factory(context))
    val downloadsVm: DownloadViewModel =
        viewModel(factory = DownloadViewModel.factory(context, DefaultCatalog.modules))
    val downloads by downloadsVm.state.collectAsStateWithLifecycle()
    val survivalVm: SurvivalViewModel = viewModel(factory = SurvivalViewModel.factory(context))
    val survival by survivalVm.state.collectAsStateWithLifecycle()
    var showGuide by rememberSaveable { mutableStateOf(false) }
    val compass by compassVm.state.collectAsStateWithLifecycle()
    val battery by batteryVm.state.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> compassVm.onLocationPermissionResult(granted) }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            compassVm.onLocationPermissionResult(true)
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    if (showGuide) {
        SurvivalScreen(
            state = survival,
            onQueryChange = survivalVm::onQueryChange,
            onOpenChapter = survivalVm::openChapter,
            onCloseChapter = survivalVm::closeChapter,
            onToggleCheck = survivalVm::toggleCheck,
            onExit = { showGuide = false }
        )
    } else Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Open Nomad", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = { showGuide = true }) { Text("Guia de sobrevivência") }

        Text("Bússola", style = MaterialTheme.typography.titleLarge)
        if (!compass.isCompassAvailable) {
            Text("Este aparelho não tem sensor de bússola.")
        }
        Text(
            String.format("%.0f° %s", compass.headingDegrees, compass.direction),
            style = MaterialTheme.typography.displaySmall
        )
        Text(if (compass.isTrueNorth) "Norte verdadeiro" else "Norte magnético (aguardando GPS)")
        Text("Precisão do sensor: " + compass.accuracy.name)

        Text("Localização", style = MaterialTheme.typography.titleLarge)
        if (!compass.hasLocationPermission) {
            Text("Sem permissão de localização.")
        }
        Text(compass.coordinatesDecimal ?: "Aguardando GPS...")
        Text(compass.coordinatesDms ?: "")
        compass.altitudeMeters?.let { Text(String.format("Altitude: %.0f m", it)) }
        compass.locationAccuracyMeters?.let { Text(String.format("Precisão do GPS: %.0f m", it)) }

        Text("Bateria", style = MaterialTheme.typography.titleLarge)
        if (!battery.isReady) {
            Text("Lendo...")
        } else {
            val charging = if (battery.isCharging) " (carregando)" else ""
            Text(battery.percent.toString() + "%" + charging)
            battery.temperatureCelsius?.let { Text(String.format("Temperatura: %.1f °C", it)) }
            val drain = battery.averageDrainPercentPerHour
            val minutes = battery.estimatedRemainingMinutes
            if (drain != null && minutes != null) {
                Text(String.format("Consumo médio: %.1f%% por hora", drain))
                Text(String.format("Duração estimada: %dh %02dmin", minutes / 60, minutes % 60))
            } else if (!battery.isCharging) {
                Text("Duração estimada: coletando dados (alguns minutos)...")
            }
        }

        DownloadsSection(
            state = downloads,
            onStart = downloadsVm::start,
            onPause = downloadsVm::pause,
            onDelete = downloadsVm::delete
        )
    }
}
