/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.fragments.primary_sample

import android.graphics.Rect
import android.os.Bundle
import android.view.*
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import edu.gtri.gpssample.R
import edu.gtri.gpssample.application.MainApplication
import edu.gtri.gpssample.constants.FieldType
import edu.gtri.gpssample.constants.FragmentNumber
import edu.gtri.gpssample.constants.Keys
import edu.gtri.gpssample.constants.SamplingMethod
import edu.gtri.gpssample.database.DAO
import edu.gtri.gpssample.database.models.Field
import edu.gtri.gpssample.database.models.Filter
import edu.gtri.gpssample.database.models.Rule
import edu.gtri.gpssample.database.models.Study
import edu.gtri.gpssample.databinding.FragmentPrimarySampleBinding
import edu.gtri.gpssample.guided_setup.GuidedSetupCard
import edu.gtri.gpssample.viewmodels.ConfigurationViewModel

class PrimarySampleFragment : Fragment() {
    private lateinit var study: Study
    private var _binding: FragmentPrimarySampleBinding? = null
    private val binding get() = _binding!!
    private lateinit var primarySampleAdapter: PrimarySampleAdapter
    private lateinit var sharedViewModel: ConfigurationViewModel
    private var wizardMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val vm: ConfigurationViewModel by activityViewModels()
        sharedViewModel = vm

        sharedViewModel.primarySampleGuidanceStep = 0
        wizardMode = arguments?.getBoolean(Keys.kWizardMode.value, false) ?: false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentPrimarySampleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedViewModel.createStudyModel.currentStudy?.value?.let { study ->
            this.study = study
        }

        primarySampleAdapter = PrimarySampleAdapter(requireContext(), study.samplingMethod)
        primarySampleAdapter.didSelectField = this::didSelectField
        primarySampleAdapter.didSelectRule = this::didSelectRule
        primarySampleAdapter.didSelectFilter = this::didSelectFilter
        primarySampleAdapter.didSelectCollectionField = this::didSelectCollectionField
        primarySampleAdapter.shouldAddField = this::shouldAddField
        primarySampleAdapter.shouldAddCollectionField = this::shouldAddCollectionField
        primarySampleAdapter.shouldAddRule = this::shouldAddRule
        primarySampleAdapter.shouldAddFilter = this::shouldAddFilter

        primarySampleAdapter.updateStudy(study)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            viewModel = sharedViewModel
        }

        if (study.subsetSampleName.isNotEmpty()) {
            binding.subsetSampleButton.visibility = View.VISIBLE
            binding.enableSubsetCheckbox.isChecked = true
        }

        if (study.samplingMethod == SamplingMethod.Structure) {
            binding.subsetLayout.visibility = View.GONE
            binding.skipReasonButton.visibility = View.VISIBLE
        }

        val callback =
            object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
                override fun onMove(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder,
                    target: RecyclerView.ViewHolder
                ): Boolean {
                    val from = viewHolder.adapterPosition
                    val to = target.adapterPosition

                    if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION)
                        return false

                    if (primarySampleAdapter.isFieldRow(from) && primarySampleAdapter.isFieldRow(to)) {
                        primarySampleAdapter.moveField(from, to)

                        study.fields.sortBy { it.index }

                        return true
                    } else if (primarySampleAdapter.isCollectionFieldRow(from) && primarySampleAdapter.isCollectionFieldRow(
                            to
                        )
                    ) {
                        primarySampleAdapter.moveCollectionField(from, to)

                        study.collectionFields.sortBy { it.index }

                        return true
                    }

                    return false
                }

                override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
            }

        ItemTouchHelper(callback).attachToRecyclerView(binding.recyclerView)

        binding.recyclerView.setAdapter(primarySampleAdapter)
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())

        binding.enableSubsetCheckbox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
                binding.subsetSampleButton.visibility = if (isChecked) View.VISIBLE else View.GONE
            }
        })

        binding.subsetSampleButton.setOnClickListener {
            findNavController().navigate(R.id.action_navigate_to_SubsetSampleFragment)
        }

        var skipReasonCount = 0
        DAO.fieldDAO.getField(study.skipFieldUuid)?.let {
            skipReasonCount = it.fieldOptions.count()
        }

        binding.skipReasonButton.setText(resources.getString(R.string.skip_reasons) + " (${skipReasonCount})")

        binding.skipReasonButton.setOnClickListener {
            if (study.skipFieldUuid.isEmpty()) {
                val field = Field(
                    null,
                    1,
                    "Skip Reasons",
                    FieldType.Checkbox,
                    false,
                    false,
                    false,
                    false,
                    false,
                    false,
                    null,
                    null,
                    ""
                )
                study.skipFieldUuid = field.uuid
                sharedViewModel.createFieldModel.setCurrentField(field)
            } else {
                DAO.fieldDAO.getField(study.skipFieldUuid)?.let { field ->
                    sharedViewModel.createFieldModel.setCurrentField(field)
                }
            }

            findNavController().navigate(R.id.action_navigate_to_CreateFieldFragment)
        }

        binding.saveButton.setOnClickListener {
            for (field in study.fields) {
                field.fields?.let { fields ->
                    if (fields.isNotEmpty()) {
                        fields.sortBy { it.index }
                    }
                }
            }

            findNavController().popBackStack()
        }

        view.post {
            if (wizardMode) {
                setupGuidance()
            }
        }
    }

    override fun onResume() {
        super.onResume()

        (requireActivity().application as? MainApplication)?.currentFragment =
            FragmentNumber.PrimarySampleFragment.value.toString() + ": " + this.javaClass.simpleName
    }

    private fun shouldAddField()
    {
        if (!wizardMode || (wizardMode && sharedViewModel.primarySampleGuidanceStep == 0))
        {
            val bundle = Bundle()
            bundle.putBoolean(Keys.kWizardMode.value, wizardMode)
            val field = Field(
                null,
                study.fields.size + 1,
                "",
                FieldType.Text,
                false,
                false,
                false,
                false,
                false,
                false,
                null,
                null,
                study.uuid
            )
            sharedViewModel.createFieldModel.setCurrentField(field)
            findNavController().navigate(R.id.action_navigate_to_CreateFieldFragment, bundle)
        }
    }

    private fun shouldAddCollectionField()
    {
        if (!wizardMode)
        {
            val field = Field(
                null,
                study.collectionFields.size + 1,
                "",
                FieldType.Text,
                false,
                false,
                false,
                false,
                false,
                false,
                null,
                null,
                study.uuid
            )
            field.isCollectionField = true
            sharedViewModel.createFieldModel.setCurrentField(field)
            findNavController().navigate(R.id.action_navigate_to_CreateFieldFragment)
        }
    }

    private fun shouldAddRule()
    {
        if (!wizardMode || (wizardMode && sharedViewModel.primarySampleGuidanceStep == 1))
        {
            sharedViewModel.createStudyModel.currentStudy?.value?.let { study ->
                if (study.fields.isEmpty()) {
                    Toast.makeText(
                        requireActivity().applicationContext,
                        resources.getString(R.string.create_field_rule_message),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val bundle = Bundle()
                    bundle.putBoolean(Keys.kWizardMode.value, wizardMode)
                    sharedViewModel.createRuleModel.createNewPrimaryRule(study)
                    findNavController().navigate(R.id.action_navigate_to_CreateRuleFragment, bundle)
                }
            }
        }
    }

    private fun shouldAddFilter()
    {
        if (!wizardMode || (wizardMode && sharedViewModel.primarySampleGuidanceStep == 2))
        {
            val bundle = Bundle()
            bundle.putBoolean(Keys.kWizardMode.value, wizardMode)
            sharedViewModel.createStudyModel.currentStudy?.value?.let { study ->
                if (study.rules.isEmpty()) {
                    Toast.makeText(
                        requireActivity().applicationContext,
                        resources.getString(R.string.create_rule_filter_message),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    sharedViewModel.createFilterModel.createNewFilter()
                    sharedViewModel.createFilterModel.createFilterAdapter.updateRules(null)
                    findNavController().navigate(R.id.action_navigate_to_CreateFilterFragment, bundle)
                }
            }
        }
    }

    private fun didSelectField(field: Field)
    {
        if (!wizardMode)
        {
            sharedViewModel.createFieldModel.setCurrentField(field)
            findNavController().navigate(R.id.action_navigate_to_CreateFieldFragment)
        }
    }

    private fun didSelectCollectionField(field: Field)
    {
        if (!wizardMode)
        {
            sharedViewModel.createFieldModel.setCurrentField(field)
            findNavController().navigate(R.id.action_navigate_to_CreateFieldFragment)
        }
    }

    private fun didSelectRule(rule: Rule)
    {
        if (!wizardMode)
        {
            val bundle = Bundle()
            sharedViewModel.setSelectedRule(rule)
            findNavController().navigate(R.id.action_navigate_to_CreateRuleFragment, bundle)
        }
    }

    private fun didSelectFilter(filter: Filter)
    {
        if (!wizardMode)
        {
            val bundle = Bundle()
            sharedViewModel.createFilterModel.setSelectedFilter(filter)
            findNavController().navigate(R.id.action_navigate_to_CreateFilterFragment, bundle)
        }
    }

    private val guidanceSteps = 4
    private var guidanceVisible = false
    private val guidanceCardGap = 10
    private val guidanceScreenMargin = 10
    private val guidanceTargetRect = Rect()

    private fun setupGuidance()
    {
        guidanceVisible = true
        binding.guidedSetupSpotlight.visibility = View.VISIBLE
        binding.guidedSetupComposeView.visibility = View.VISIBLE

        setControlsEnabled( false )

        binding.guidedSetupComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        updateGuidancePosition()
        updateGuidanceInteractionState()

        binding.guidedSetupComposeView.setContent {
            GuidedSetupCard(
                title = when (sharedViewModel.primarySampleGuidanceStep) {
                    0 -> "Define Fields"
                    1 -> "Define Rules"
                    2 -> "Define Filters"
                    3 -> "Save your Fields, Rules and Filters"
                    else -> ""
                },
                description = when (sharedViewModel.primarySampleGuidanceStep) {
                    0 -> "Tap the + button to define your Study Fields."
                    1 -> "Tap the + button to define your Study Rules."
                    2 -> "Tap the + button to define you Study Filters"
                    3 -> "Tap the Save button to save your Fields, Rules and Filters"
                    else -> ""
                },
                progress = "Study setup • ${sharedViewModel.primarySampleGuidanceStep + 1} of $guidanceSteps",
                showSkipButton = true,
                showPrevButton = sharedViewModel.primarySampleGuidanceStep > 0,
                showNextButton = sharedViewModel.primarySampleGuidanceStep < 3,
                nextEnabled = true,
                onNext = {
                    if (sharedViewModel.primarySampleGuidanceStep < guidanceSteps - 1) {
                        sharedViewModel.primarySampleGuidanceStep++
                        updateGuidancePosition()
                        updateGuidanceInteractionState()
                    } else {
                        dismissGuidance()
                    }
                },
                onPrevious = {
                    if (sharedViewModel.primarySampleGuidanceStep > 0) {
                        sharedViewModel.primarySampleGuidanceStep--
                        updateGuidancePosition()
                        updateGuidanceInteractionState()
                    }
                },
                onSkip = {
                    dismissGuidance()
                }
            )
        }

        binding.guidedSetupComposeView.visibility = View.VISIBLE

        binding.guidedSetupComposeView.post {
            updateGuidancePosition()
        }
    }

    private fun getCurrentGuidanceTarget(): View?
    {
        return when (sharedViewModel.primarySampleGuidanceStep) {
            0 -> primarySampleAdapter.fieldsView
            1 -> primarySampleAdapter.rulesView
            2 -> primarySampleAdapter.filtersView
            3 -> binding.saveButton
            else -> null
        }
    }

    private fun updateGuidanceInteractionState()
    {
        if (!guidanceVisible) {
            setControlsEnabled(true)
            return
        }

        setControlsEnabled(false)

        when (sharedViewModel.primarySampleGuidanceStep) {
            0 -> null
            else -> setControlsEnabled(true)
        }
    }

    private fun updateGuidancePosition()
    {
        if (!guidanceVisible || !wizardMode) return

        val root = binding.root as FrameLayout
        val spotlight = binding.guidedSetupSpotlight
        val card = binding.guidedSetupComposeView

        val target = getCurrentGuidanceTarget()

        if (target == null || !target.getGlobalVisibleRect(guidanceTargetRect)) {
            spotlight.clearTarget()
            card.visibility = View.GONE
            return
        }

        val rootLocation = IntArray(2)
        root.getLocationOnScreen(rootLocation)

        val density = resources.displayMetrics.density
        val gap = (guidanceCardGap * density).toInt()
        val margin = (guidanceScreenMargin * density).toInt()

        val targetTop = guidanceTargetRect.top - rootLocation[1]
        val targetBottom = guidanceTargetRect.bottom - rootLocation[1]

        val visibleWindow = Rect()
        root.getWindowVisibleDisplayFrame(visibleWindow)

        val visibleTop = maxOf(0, visibleWindow.top - rootLocation[1])
        val visibleBottom = minOf(root.height, visibleWindow.bottom - rootLocation[1])

        card.visibility = View.VISIBLE

        card.post {
            if (!guidanceVisible || !card.isShown) return@post

            val cardHeight = card.height
            if (cardHeight == 0) return@post

            val availableBelow = visibleBottom - targetBottom - gap - margin
            val availableAbove = targetTop - visibleTop - gap - margin

            val cardTop = when {
                availableBelow >= cardHeight ->
                    targetBottom + gap

                availableAbove >= cardHeight ->
                    targetTop - gap - cardHeight

                availableBelow >= availableAbove ->
                    (targetBottom + gap).coerceAtMost(visibleBottom - cardHeight - margin)

                else ->
                    (targetTop - gap - cardHeight).coerceAtLeast(visibleTop + margin)
            }

            val params = card.layoutParams as FrameLayout.LayoutParams

            params.gravity = Gravity.TOP or Gravity.START
            params.topMargin = cardTop
            params.bottomMargin = 0

            card.layoutParams = params

            spotlight.highlight(target)
        }
    }

    private fun setControlsEnabled(enabled: Boolean)
    {
        binding.enableSubsetCheckbox.isEnabled = enabled
    }

    private fun dismissGuidance()
    {
        wizardMode = false
        guidanceVisible = false

        setControlsEnabled( true )

        binding.guidedSetupSpotlight.clearTarget()
        binding.guidedSetupSpotlight.visibility = View.GONE
        binding.guidedSetupComposeView.visibility = View.GONE
    }

    override fun onDestroyView()
    {
        binding.recyclerView.adapter = null
        _binding = null

        super.onDestroyView()
    }
}