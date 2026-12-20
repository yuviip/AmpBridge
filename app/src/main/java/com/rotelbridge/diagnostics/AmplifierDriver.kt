package com.rotelbridge.diagnostics

internal enum class AmplifierCommand { VOLUME_UP, VOLUME_DOWN, TOGGLE_MUTE, POWER_ON, POWER_OFF }
internal data class VolumeScale(val minimum: Int, val maximum: Int, val unit: String) {
    init { require(minimum < maximum && unit.isNotBlank()) }
    fun contains(value: Int) = value in minimum..maximum
}
internal data class DeviceDescriptor(
    val driverId: String,
    val displayName: String,
    val endpoint: String,
    val capabilities: Set<AmplifierCommand>,
    val volumeScale: VolumeScale?,
    val identity: EndpointRecoveryAdmission.Identity? = null
)
internal data class AmplifierStatus(val volume: Int? = null, val muted: Boolean? = null, val poweredOn: Boolean? = null)
internal sealed interface AmplifierOutcome {
    data class Observed(val status: AmplifierStatus) : AmplifierOutcome
    object Uncertain : AmplifierOutcome
    object Unsupported : AmplifierOutcome
}
internal interface AmplifierDriver {
    val descriptor: DeviceDescriptor
    fun readStatus(): AmplifierStatus
    fun sendOnce(command: AmplifierCommand): AmplifierOutcome
}
internal class DriverRegistry(drivers: List<AmplifierDriver>) {
    private val byId = drivers.associateBy { it.descriptor.driverId }
    init { require(byId.size == drivers.size) }
    fun select(id: String): AmplifierDriver? = byId[id]
}
