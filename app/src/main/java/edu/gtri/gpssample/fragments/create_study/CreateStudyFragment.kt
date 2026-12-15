/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.fragments.create_study

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Rect
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import edu.gtri.gpssample.R
import edu.gtri.gpssample.application.MainApplication
import edu.gtri.gpssample.constants.FieldType
import edu.gtri.gpssample.constants.FragmentNumber
import edu.gtri.gpssample.constants.Keys
import edu.gtri.gpssample.constants.SampleType
import edu.gtri.gpssample.constants.SamplingMethod
import edu.gtri.gpssample.database.models.Field
import edu.gtri.gpssample.database.models.FieldOption
import edu.gtri.gpssample.databinding.FragmentCreateStudyBinding
import edu.gtri.gpssample.database.models.Study
import edu.gtri.gpssample.guided_setup.GuidedSetupCard
import edu.gtri.gpssample.ui.compose.ComposableConfirmationDialogHost
import edu.gtri.gpssample.ui.compose.ComposableNotificationDialogHost
import edu.gtri.gpssample.viewmodels.ConfigurationViewModel
import java.util.UUID

class CreateStudyFragment : Fragment()
{
    private lateinit var study: Study
    private var _binding: FragmentCreateStudyBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedViewModel : ConfigurationViewModel
    private lateinit var composableNotificationDialogHost: ComposableNotificationDialogHost
    private lateinit var composableConfirmationDialogHost: ComposableConfirmationDialogHost
    private var wizardMode = false

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)

        val vm : ConfigurationViewModel by activityViewModels()
        sharedViewModel = vm

        wizardMode = arguments?.getBoolean(Keys.kWizardMode.value, false) ?: false

        val sharedPreferences: SharedPreferences = requireActivity().getSharedPreferences("default", Context.MODE_PRIVATE)
        if (sharedPreferences.getBoolean( Keys.kDeveloperMode.value, false ))
        {
            setHasOptionsMenu(true)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View?
    {
        _binding = FragmentCreateStudyBinding.inflate(inflater, container, false)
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
            createStudyFragment = this@CreateStudyFragment
        }

        composableNotificationDialogHost = ComposableNotificationDialogHost()
        composableConfirmationDialogHost = ComposableConfirmationDialogHost()

        binding.dialogComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        binding.dialogComposeView.setContent {
            composableNotificationDialogHost.Content()
            composableConfirmationDialogHost.Content()
        }

        ArrayAdapter.createFromResource(
            requireActivity(),
            R.array.sampling_methods,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.samplingMethodSpinner.adapter = adapter
        }

        ArrayAdapter.createFromResource(
            requireActivity(),
            R.array.collection_apps,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.collectionAppSpinner.adapter = adapter
        }

        sharedViewModel.createStudyModel.currentStudy?.value?.let { study ->
            this.study = study
        } ?: run {
            binding.deleteImageView.visibility = View.GONE
        }

        resources.getStringArray(R.array.collection_apps ).forEachIndexed { i, app ->
            if (study.collectionApp == app)
            {
                binding.collectionAppSpinner.setSelection(i)
            }
        }

        sharedViewModel.createStudyModel.samplingMethod.observe( viewLifecycleOwner, androidx.lifecycle.Observer { samplingMethod ->
            binding.samplingTypeSpinner.isEnabled = true
            when(study.samplingMethod)
            {
                SamplingMethod.SimpleRandom -> {
                    binding.sampleSizeTextView.text = resources.getString(R.string.simple_random_sampling_label)
                }
                SamplingMethod.Cluster,
                SamplingMethod.Structure -> {
                    binding.sampleSizeTextView.text = resources.getString(R.string.cluster_sampling_label)
                }
                SamplingMethod.Systematic -> {
                    study.sampleType = SampleType.NumberHouseholds
                    binding.samplingTypeSpinner.setSelection(0)
                    binding.samplingTypeSpinner.isEnabled = false
                    binding.sampleSizeTextView.text = resources.getString(R.string.cluster_sampling_label)
                }
                else -> {
                }
            }
        })

        binding.collectionAppTip.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.collection_app_hint))
        }

        binding.samplingMethodTip.setOnClickListener {
            var samplingHint = resources.getString( R.string.sampling_hint_1_11 ) + "\n\n"
            samplingHint += resources.getString( R.string.sampling_hint_2_11 ) + "\n"
            samplingHint += resources.getString( R.string.sampling_hint_3_11 ) + "\n\n"
            samplingHint += resources.getString( R.string.sampling_hint_4_11 ) + "\n"
            samplingHint += resources.getString( R.string.sampling_hint_5_11 ) + "\n\n"
            samplingHint += resources.getString( R.string.sampling_hint_6_11 ) + "\n"
            samplingHint += resources.getString( R.string.sampling_hint_7_11 ) + "\n\n"
            samplingHint += resources.getString( R.string.sampling_hint_8_11 ) + "\n"
            samplingHint += resources.getString( R.string.sampling_hint_9_11 ) + "\n\n"
            samplingHint += resources.getString( R.string.sampling_hint_10_11 ) + "\n"
            samplingHint += resources.getString( R.string.sampling_hint_11_11 )

            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = samplingHint )
        }

        binding.deleteImageView.setOnClickListener {
            composableConfirmationDialogHost.show(
                title = resources.getString(R.string.please_confirm),
                message = resources.getString(R.string.delete_study_message),
                leftButtonText = resources.getString(R.string.no),
                rightButtonText = resources.getString(R.string.yes),
                destructive = true
            ) { selection ->
                if (selection == resources.getString(R.string.yes)) {
                    sharedViewModel.deleteCurrentStudy()
                    findNavController().popBackStack()
                }
            }
        }

        binding.primarySampleButton.setOnClickListener {
            if (study.samplingMethod == SamplingMethod.Strata)
            {
                findNavController().navigate( R.id.action_navigate_to_StrataSampleFragment )
            }
            else
            {
                guidanceStep++
                val bundle = Bundle()
                bundle.putBoolean( Keys.kWizardMode.value, wizardMode )
                findNavController().navigate(R.id.action_navigate_to_PrimarySampleFragment,bundle )
            }
        }

        binding.saveButton.setOnClickListener {
            if (study.name.isEmpty())
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.enter_name), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (study.sampleSize == 0)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.sample_size_error), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.collectionAppSpinner.selectedItem?.let {
                study.collectionApp = it.toString()
            }

            if (study.samplingMethod != SamplingMethod.Structure)
            {
                study.maxReplacements = 0
            }

            study.version = UUID.randomUUID().toString()

            sharedViewModel.addStudy()

            sharedViewModel.guidanceStep++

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

        (requireActivity().application as? MainApplication)?.currentFragment = FragmentNumber.CreateStudyFragment.value.toString() + ": " + this.javaClass.simpleName
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.menu_auto_generate_study, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_autogen_study ->
            {
                sharedViewModel.currentConfiguration?.value?.let { config ->
                    if (config.studies.isEmpty())
                    {
                        composableConfirmationDialogHost.show(
                            title = resources.getString(R.string.please_confirm),
                            message = "Auto generate the study?",
                            leftButtonText = resources.getString(R.string.no),
                            rightButtonText = resources.getString(R.string.yes),
                            destructive = true
                        ) { selection ->
                            if (selection == resources.getString(R.string.yes)) {
                                val studyName = "Test-Study"
                                val study = Study( studyName, SamplingMethod.Cluster, 10000, SampleType.NumberHouseholds )

                                val noteField = Field( null, 1, "Note", FieldType.Note, false, false, false, false, false, false, null, null,study.uuid)
                                val textField = Field( null, 2, "Text", FieldType.Text, false, false, false, false, false, false, null, null,study.uuid)
                                val numberField = Field( null, 3, "Number", FieldType.Number, false, false, true, false, false, false, null, null,study.uuid)
                                val dateField = Field( null, 4, "Date", FieldType.Date, false, false, false, false, true, false, null, null,study.uuid)
                                val checkBoxField = Field( null, 5, "Checkbox", FieldType.Checkbox, false, false, false, false, false, false, null, null,study.uuid)
                                val dropDownField = Field( null, 6, "Dropdown", FieldType.Dropdown, false, false, false, false, false, false, null, null,study.uuid)

                                checkBoxField.fieldOptions.add( FieldOption("CB 1" ))
                                checkBoxField.fieldOptions.add( FieldOption("CB 2" ))
                                checkBoxField.fieldOptions.add( FieldOption("CB 3" ))

                                dropDownField.fieldOptions.add( FieldOption("DD 1" ))
                                dropDownField.fieldOptions.add( FieldOption("DD 2" ))
                                dropDownField.fieldOptions.add( FieldOption("DD 3" ))

                                study.fields.add( noteField )
                                study.fields.add( textField )
                                study.fields.add( numberField )
                                study.fields.add( dateField )
                                study.fields.add( checkBoxField )
                                study.fields.add( dropDownField )

                                config.studies.add( study )

                                findNavController().popBackStack()
                            }
                        }
                    }
                }
            }
        }

        return super.onOptionsItemSelected(item)
    }

    private var guidanceStep by mutableStateOf(0)
    private val guidanceSteps = 4
    private var guidanceVisible = false
    private val guidanceCardGap = 24
    private val guidanceScreenMargin = 10
    private val guidanceTargetRect = Rect()
    private var nameTextWatcher: TextWatcher? = null
    private var sampleSizeTextWatcher: TextWatcher? = null
    private var studyNameValid by mutableStateOf(false)
    private var sampleSizeValid by mutableStateOf(false)

    private fun studyNameIsValid(): Boolean
    {
        return !binding.studyNameEditText.text.toString().trim().isEmpty()
    }

    private fun sampleSizeIsValid(): Boolean
    {
        return !binding.sampleSizeEditText.text.toString().trim().isEmpty()
    }

    private fun setupGuidance()
    {
        guidanceVisible = true
        binding.guidedSetupSpotlight.visibility = View.VISIBLE
        binding.guidedSetupComposeView.visibility = View.VISIBLE

        studyNameValid = studyNameIsValid()
        sampleSizeValid = sampleSizeIsValid()

        binding.guidedSetupComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        updateGuidancePosition()
        updateGuidanceInteractionState()

        binding.guidedSetupComposeView.setContent {
            GuidedSetupCard(
                title = when (guidanceStep) {
                    0 -> "Name your Study"
                    1 -> "Define the Sample Size"
                    2 -> "Setup the Primary Sample"
                    3 -> "Save your Study"
                    else -> ""
                },
                description = when (guidanceStep) {
                    0 -> "Enter a name that will help you identify this Study later."
                    1 -> "Enter the number of households to sample."
                    2 -> "Tap the Primary Sample button to setup the Primary Sample."
                    3 -> "Tap the Save button to save your Study."
                    else -> ""
                },
                progress = "Study setup • ${guidanceStep + 1} of $guidanceSteps",
                showSkipButton = true,
                showPrevButton = guidanceStep > 0,
                showNextButton = guidanceStep < 2,
                nextEnabled = when (guidanceStep) {
                    0 -> studyNameValid
                    1 -> sampleSizeValid
                    else -> true
                },
                onNext = {
                    if (guidanceStep < guidanceSteps - 1)
                    {
                        guidanceStep++
                        updateGuidancePosition()
                        updateGuidanceInteractionState()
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
                studyNameValid = !s.toString().trim().isEmpty()
            }
        }

        sampleSizeTextWatcher = object : TextWatcher
        {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int)
            {
                sampleSizeValid = !s.toString().trim().isEmpty()
            }
        }

        binding.studyNameEditText.addTextChangedListener(nameTextWatcher)
        binding.sampleSizeEditText.addTextChangedListener(sampleSizeTextWatcher)

        binding.guidedSetupComposeView.post {
            updateGuidancePosition()
        }
    }

    private fun getCurrentGuidanceTarget(): View? {
        return when (guidanceStep) {
            0 -> binding.studyNameLayout
            1 -> binding.sampleSizeGuidedLayout
            2 -> binding.primarySampleButton
            3 -> binding.saveButton
            else -> null
        }
    }

    private fun setControlsEnabled(enabled: Boolean)
    {
        binding.studyNameEditText.isEnabled = enabled
        binding.studyNameEditText.isEnabled = enabled
        binding.samplingMethodSpinner.isEnabled = enabled
        binding.sampleSizeEditText.isEnabled = enabled
        binding.samplingTypeSpinner.isEnabled = enabled
        binding.collectionAppSpinner.isEnabled = enabled
        binding.primarySampleButton.isEnabled = enabled
        binding.saveButton.isEnabled = enabled
    }

    private fun updateGuidanceInteractionState()
    {
        if (!guidanceVisible)
        {
            setControlsEnabled(true)
            return
        }

        setControlsEnabled(false)

        when (guidanceStep)
        {
            0 -> binding.studyNameEditText.isEnabled = true
            1 -> {
                binding.sampleSizeEditText.isEnabled = true
                binding.samplingTypeSpinner.isEnabled = true
            }
            2 -> binding.primarySampleButton.isEnabled = true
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

    private fun dismissGuidance()
    {
        wizardMode = false
        guidanceVisible = false
        setControlsEnabled(true)

        binding.guidedSetupSpotlight.clearTarget()
        binding.guidedSetupSpotlight.visibility = View.GONE
        binding.guidedSetupComposeView.visibility = View.GONE
    }

    override fun onDestroyView()
    {
        nameTextWatcher?.let {
            binding.studyNameEditText.removeTextChangedListener(it)
        }

        sampleSizeTextWatcher?.let {
            binding.sampleSizeEditText.removeTextChangedListener(it)
        }

        _binding = null

        super.onDestroyView()
    }
}
