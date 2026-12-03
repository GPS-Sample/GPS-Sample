package edu.gtri.gpssample.guided_setup.model

data class WizardStep(
    val id: String,
    val pageId: String,
    val type: WizardType,

    val title: String,
    val description: String,

    val targetViewId: Int? = null,

    val advanceMode: WizardNavigationMode = WizardNavigationMode.MANUAL,

    val showPrevious: Boolean = true
)