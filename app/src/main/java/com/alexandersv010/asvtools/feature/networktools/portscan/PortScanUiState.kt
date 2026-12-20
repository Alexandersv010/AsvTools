package com.alexandersv010.asvtools.feature.networktools.portscan

data class PortScanUiState(
    val host: String = "",
    val hostOptions: List<PortScanHostOption> = emptyList(),
    val selectedPorts: Set<Int> = PortScanPorts.commonPorts,
    val customPortsText: String = "",
    val customPorts: Set<Int> = emptySet(),
    val customPortsInvalid: Boolean = false,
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

    /** El campo libre solo avisa cuando hay texto y no se puede leer. */
    val showCustomPortsError: Boolean
        get() = customPortsText.isNotBlank() && customPortsInvalid

    val allCommonSelected: Boolean get() = selectedPorts == PortScanPorts.commonPorts

    val totalSelectedPorts: Int get() = selectedPorts.size + customPorts.size

    val canScan: Boolean
        get() = isHostValid && !customPortsInvalid && totalSelectedPorts > 0 && !isScanning
}
