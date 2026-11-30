package org.opennomad.battery

/** De onde a bateria está recebendo energia. */
enum class PowerSource { NONE, AC, USB, WIRELESS }

/**
 * MANUAL DA INTERFACE: estado da bateria.
 *
 * Como usar na tela:
 *   val vm: BatteryViewModel = viewModel(factory = BatteryViewModel.factory(context))
 *   val state by vm.state.collectAsStateWithLifecycle()
 *
 * Campos:
 * - isReady: false até chegar a primeira leitura (mostre "lendo...").
 * - percent: 0..100.
 * - isCharging: true se estiver carregando (ou cheia na tomada).
 * - powerSource: NONE, AC, USB ou WIRELESS.
 * - temperatureCelsius: null se o aparelho não informar.
 * - averageDrainPercentPerHour: consumo médio em % por hora. null enquanto coleta dados
 *   (precisa de alguns minutos descarregando) ou se estiver carregando.
 * - estimatedRemainingMinutes: duração estimada em minutos. null nas mesmas condições.
 */
data class BatteryUiState(
    val isReady: Boolean = false,
    val percent: Int = 0,
    val isCharging: Boolean = false,
    val powerSource: PowerSource = PowerSource.NONE,
    val temperatureCelsius: Float? = null,
    val averageDrainPercentPerHour: Float? = null,
    val estimatedRemainingMinutes: Int? = null
)
