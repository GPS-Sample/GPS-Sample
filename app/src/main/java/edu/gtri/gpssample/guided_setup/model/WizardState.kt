package edu.gtri.gpssample.guided_setup.model

data class WizardState(
    val wizardId: String? = null,

    val status: WizardStatus =
        WizardStatus.INACTIVE,

    val currentPageId: String? = null,

    val currentStepId: String? = null,

    val completedSteps: Set<String> = emptySet(),

    val returnDestinationId: Int? = null,

    val previousStatus: WizardStatus? = null
)