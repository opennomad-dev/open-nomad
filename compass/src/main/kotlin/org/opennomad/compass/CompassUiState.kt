package org.opennomad.compass

/**
 * MANUAL DA INTERFACE: estado da bússola/GPS.
 *
 * Como usar na tela:
 *   val vm: CompassViewModel = viewModel(factory = CompassViewModel.factory(context))
 *   val state by vm.state.collectAsStateWithLifecycle()
 *   // Ao abrir a tela, avise o resultado da permissão ACCESS_FINE_LOCATION:
 *   vm.onLocationPermissionResult(granted)
 *
 * Campos:
 * - headingDegrees: direção em graus, 0..360 (0 = Norte, 90 = Leste). Gire a agulha por -headingDegrees.
 * - direction: "N", "NE", "E", "SE", "S", "SW", "W" ou "NW".
 * - isTrueNorth: true = norte verdadeiro (usa GPS para corrigir). false = norte magnético.
 * - latitude / longitude / altitudeMeters / locationAccuracyMeters: null até o GPS dar a primeira posição.
 * - coordinatesDecimal: ex. "-23.55052, -46.63331" (null sem GPS).
 * - coordinatesDms: ex. "23°33'02"S 46°37'60"W" (null sem GPS).
 * - accuracy: qualidade do sensor. LOW/UNRELIABLE = mostrar aviso de calibração.
 * - hasLocationPermission: false = mostrar botão/aviso para pedir permissão.
 * - isCompassAvailable: false = aparelho sem sensor, esconda a bússola.
 *
 * Observação: a leitura é mais confiável com o celular na horizontal (deitado, tela para cima).
 */
data class CompassUiState(
    val headingDegrees: Float = 0f,
    val direction: String = "N",
    val isTrueNorth: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val locationAccuracyMeters: Float? = null,
    val coordinatesDecimal: String? = null,
    val coordinatesDms: String? = null,
    val accuracy: SensorAccuracy = SensorAccuracy.UNKNOWN,
    val hasLocationPermission: Boolean = false,
    val isCompassAvailable: Boolean = true
)
