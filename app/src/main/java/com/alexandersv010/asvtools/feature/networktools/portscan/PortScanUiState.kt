package com.alexandersv010.asvtools.feature.networktools.portscan

/** Estado de la pantalla del escáner de puertos. */
data class PortScanUiState(
    val host: String = "",
    val hostOptions: List<PortScanHostOption> = emptyList(),
    val selectedPorts: Set<Int> = PortScanPorts.commonPorts,
    val phase: PortScanPhase = PortScanPhase.IDLE,
    val progress: PortScanProgress = PortScanProgress(),
    val results: List<OpenPort> = emptyList(),
    val notice: PortScanNotice? = null,
    val isPublicHost: Boolean = false,
) {
    val isScanning: Boolean get() = phase == PortScanPhase.SCANNING

    val isHostValid: Boolean get() = PortScanValidator.isValidHost(host)

    /** El error solo aparece cuando el usuario ya escribió algo que no vale. */
    val showHostError: Boolean get() = host.isNotBlank() && !isHostValid

    val allCommonSelected: Boolean get() = selectedPorts == PortScanPorts.commonPorts

    val canScan: Boolean
        get() = isHostValid && selectedPorts.isNotEmpty() && !isScanning
}
