package com.example.model

enum class AssistantPersona(
    val displayName: String,
    val badgeLabel: String,
    val subtitle: String
) {
    ORBY("Orby", "ORBY", "Companheiro ágil e expressivo"),
    NEXUS("Nexus", "NEXUS", "Núcleo tático e analítico"),
    AURORA("Aurora", "AURORA", "Precisão prática, lucidez e leveza");

    fun next(): AssistantPersona = when (this) {
        ORBY -> NEXUS
        NEXUS -> AURORA
        AURORA -> ORBY
    }
}
