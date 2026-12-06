/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.fragments.create_filter

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import edu.gtri.gpssample.R
import edu.gtri.gpssample.application.MainApplication
import edu.gtri.gpssample.constants.FragmentNumber
import edu.gtri.gpssample.constants.Keys
import edu.gtri.gpssample.database.models.Rule
import edu.gtri.gpssample.databinding.FragmentCreateFilterBinding
import edu.gtri.gpssample.fragments.ManageStudies.CreateFilterAdapter
import edu.gtri.gpssample.guided_setup.GuidedSetupCard
import edu.gtri.gpssample.ui.compose.ComposableConfirmationDialogHost
import edu.gtri.gpssample.viewmodels.ConfigurationViewModel

class CreateFilterFragment : Fragment()
{
    private var _binding: FragmentCreateFilterBinding? = null
    private val binding get() = _binding!!
    private lateinit var createFilterAdapter: CreateFilterAdapter
    private lateinit var sharedViewModel : ConfigurationViewModel
    private var isSubsetRule : Boolean = true
    private lateinit var composableConfirmationDialogHost: ComposableConfirmationDialogHost
    private var wizardMode = false

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        val vm : ConfigurationViewModel by activityViewModels()
        sharedViewModel = vm
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View?
    {
        _binding = FragmentCreateFilterBinding.inflate(inflater, container, false)

        wizardMode = arguments?.getBoolean(Keys.kWizardMode.value, false) ?: false

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?)
    {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            // Specify the fragment as the lifecycle owner
            lifecycleOwner = viewLifecycleOwner

            // Assign the view model to a property in the binding class
            viewModel = sharedViewModel

            // Assign the fragment
            createFilterFragment = this@CreateFilterFragment
            this.executePendingBindings()
        }

        composableConfirmationDialogHost = ComposableConfirmationDialogHost()

        binding.dialogComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        binding.dialogComposeView.setContent {
            composableConfirmationDialogHost.Content()
        }

        arguments?.getBoolean( Keys.kIsSubsetRule.value)?.let { isSubsetRule ->
            this.isSubsetRule = isSubsetRule
        }

        createFilterAdapter = sharedViewModel.createFilterModel.createFilterAdapter
        createFilterAdapter.shouldEditFilterRule = this::shouldEditFilterRule
        createFilterAdapter.shouldDeleteFilterRule = this::shouldDeleteFilterRule

        sharedViewModel.createFilterRuleModel.createFilterAdapter = createFilterAdapter

        binding.recyclerView.itemAnimator = DefaultItemAnimator()
        //binding.recyclerView.adapter = createFilterAdapter
        binding.recyclerView.layoutManager = LinearLayoutManager(activity )

        binding.addConditionButton.setOnClickListener {
            if (isSubsetRule)
            {
                sharedViewModel.createNewSubsetFilterRule()
            }
            else
            {
                sharedViewModel.createNewPrimaryFilterRule()
            }

            dismissGuidance()

            val bundle = Bundle()
            findNavController().navigate(R.id.action_navigate_to_SelectRuleDialogFragment, bundle)
        }

        binding.deleteImageView.setOnClickListener {
            sharedViewModel.createStudyModel.currentStudy?.value?.let { study ->
                sharedViewModel.createFilterModel.deleteSelectedFilter( study )
                findNavController().popBackStack()
            }
        }

        binding.cancelButton.setOnClickListener {
            sharedViewModel.primarySampleGuidanceStep++
            findNavController().popBackStack()
        }

        binding.saveButton.setOnClickListener {

            if (binding.nameEditText.text.toString().length == 0)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.enter_name), Toast.LENGTH_SHORT).show()

                return@setOnClickListener
            }

            sharedViewModel.createFilterModel.currentFilter?.value?.let { filter ->
                filter.rule?.let { rule ->
                    if (rule.isSubsetRule)
                    {
                        sharedViewModel.addSubsetFilter()
                    }
                    else
                    {
                        sharedViewModel.addPrimaryFilter()
                    }
                }
            }

            sharedViewModel.primarySampleGuidanceStep++
            findNavController().popBackStack()
        }

        if (wizardMode)
        {
            setupGuidance()
        }
    }

    override fun onResume()
    {
        super.onResume()
        (requireActivity().application as? MainApplication)?.currentFragment = FragmentNumber.CreateFilterFragment.value.toString() + ": " + this.javaClass.simpleName
        //val filterRules = DAO.filterRuleDAO.getFilterRules( study_uuid, filter.uuid )
       // createFilterAdapter.updateFilterRules(filterRules)
    }

    fun shouldEditFilterRule( filterRule: Rule )
    {
       // SelectRuleDialog( activity!!, study_uuid, filter.uuid, filterRule,this )
    }

    fun shouldDeleteFilterRule( firstRule: Rule, previousRule: Rule? )
    {
        var isOnlyRule = false
        var isLastRule = false

        if (previousRule == null && firstRule.filterOperator == null)
        {
            isOnlyRule = true
        }
        else if (previousRule != null && firstRule.filterOperator == null)
        {
            isLastRule = true
        }

        if (isOnlyRule || isLastRule)
        {
            composableConfirmationDialogHost.show(
                title = resources.getString(R.string.please_confirm),
                message = resources.getString(R.string.delete_filter_message),
                leftButtonText = resources.getString(R.string.no),
                rightButtonText = resources.getString(R.string.yes),
                destructive = true
            ) { selection ->
                if (selection == resources.getString(R.string.yes)) {
                    if (isOnlyRule)
                    {
                        sharedViewModel.createFilterModel.currentFilter?.value?.let{ filter->
                            filter.rule = null
                            createFilterAdapter.updateRules(filter.rule )
                        }
                    }
                    else if (isLastRule)
                    {
                        previousRule?.filterOperator = null
                        sharedViewModel.createFilterModel.currentFilter?.value?.let{ filter->
                            createFilterAdapter.updateRules(filter.rule )
                        }
                    }
                }
            }
        }
    }

    private var guidanceStep by mutableStateOf(0)
    private val guidanceSteps = 2
    private var guidanceVisible = false
    private val guidanceCardGap = 10
    private val guidanceScreenMargin = 10
    private val guidanceTargetRect = Rect()
    private var nameTextWatcher: TextWatcher? = null
    private var nameValid by mutableStateOf(false)
    private fun nameIsValid(): Boolean
    {
        return !binding.nameEditText.text.toString().trim().isEmpty()
    }

    private fun setupGuidance()
    {
        guidanceVisible = true
        binding.guidedSetupSpotlight.visibility = View.VISIBLE
        binding.guidedSetupComposeView.visibility = View.VISIBLE

        binding.guidedSetupComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        nameValid = nameIsValid()

        updateGuidancePosition()
        updateGuidanceInteractionState()

        binding.guidedSetupComposeView.setContent {
            GuidedSetupCard(
                title = when (guidanceStep) {
                    0 -> "Name your Filter"
                    1 -> "Add Condition"
                    else -> ""
                },
                description = when (guidanceStep) {
                    0 -> "Enter the name of your Filter."
                    1 -> "Add the Condition for your Filter"
                    else -> ""
                },
                progress = "Filter setup • ${guidanceStep + 1} of $guidanceSteps",
                showSkipButton = true,
                showPrevButton = guidanceStep > 0,
                showNextButton = guidanceStep < 1,
                nextEnabled = when (guidanceStep) {
                    0 -> nameValid
                    else -> true
                },
                onNext = {
                    if (guidanceStep < guidanceSteps - 1)
                    {
                        guidanceStep++
                        updateGuidancePosition()
                        updateGuidanceInteractionState()

                        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
                    }
                    else
                    {
                        dismissGuidance()
                    }
                },
                onPrevious = {
                    if (guidanceStep > 0)
                    {
                        guidanceStep--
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

        nameTextWatcher = object : TextWatcher
        {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int)
            {
                nameValid = !s.toString().trim().isEmpty()
            }
        }

        binding.nameEditText.addTextChangedListener(nameTextWatcher)

        binding.guidedSetupComposeView.post {
            updateGuidancePosition()
        }
    }

    private fun getCurrentGuidanceTarget(): View? {
        return when (guidanceStep) {
            0 -> binding.filterNameLayout
            1 -> binding.addConditionButton
            else -> null
        }
    }

    private fun setConfigurationControlsEnabled(enabled: Boolean)
    {
    }

    private fun updateGuidanceInteractionState()
    {
        if (!guidanceVisible)
        {
            setConfigurationControlsEnabled(true)
            return
        }

        setConfigurationControlsEnabled(false)

        when (guidanceStep)
        {
            0 -> null
            else -> setConfigurationControlsEnabled(true)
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

    private fun dismissGuidance()
    {
        guidanceVisible = false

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