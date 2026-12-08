/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.fragments.create_field

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import edu.gtri.gpssample.R
import edu.gtri.gpssample.application.MainApplication
import edu.gtri.gpssample.constants.FieldType
import edu.gtri.gpssample.constants.FieldTypeConverter
import edu.gtri.gpssample.constants.FragmentNumber
import edu.gtri.gpssample.constants.Keys
import edu.gtri.gpssample.constants.SamplingMethod
import edu.gtri.gpssample.database.DAO
import edu.gtri.gpssample.databinding.FragmentCreateFieldBinding
import edu.gtri.gpssample.database.models.Field
import edu.gtri.gpssample.database.models.FieldOption
import edu.gtri.gpssample.database.models.Study
import edu.gtri.gpssample.guided_setup.GuidedSetupCard
import edu.gtri.gpssample.ui.compose.ComposableDatePickerDialogHost
import edu.gtri.gpssample.ui.compose.ComposableInputDialogHost
import edu.gtri.gpssample.ui.compose.ComposableNotificationDialogHost
import edu.gtri.gpssample.utils.DateUtils
import edu.gtri.gpssample.viewmodels.ConfigurationViewModel
import java.util.*

class CreateFieldFragment : Fragment()
{
    private var _binding: FragmentCreateFieldBinding? = null
    private val binding get() = _binding!!
    private lateinit var field: Field
    private lateinit var study: Study
    private lateinit var checkboxLayout: LinearLayout
    private lateinit var checkboxRecyclerView: RecyclerView
    private lateinit var dropdownRecyclerView: RecyclerView
    private lateinit var createFieldCheckboxAdapter: CreateFieldCheckboxAdapter
    private lateinit var createFieldDropdownAdapter: CreateFieldDropdownAdapter
    private lateinit var dropdownLayout: LinearLayout
    private lateinit var sharedViewModel : ConfigurationViewModel
    private lateinit var composableInputDialogHost: ComposableInputDialogHost
    private lateinit var composableDatePickerDialogHost: ComposableDatePickerDialogHost
    private lateinit var composableNotificationDialogHost: ComposableNotificationDialogHost
    private var isBlockField = false
    private var wizardMode = false

    val fieldTypes : Array<String>
        get() {
            val array: Array<String> = Array(6)
            { i ->
                when (i) {
                    0 -> getString(R.string.text)
                    1 -> getString(R.string.number)
                    2 -> getString(R.string.date)
                    3 -> getString(R.string.checkbox)
                    4 -> getString(R.string.dropdown)
                    5 -> getString(R.string.note)
                    else -> String()
                }
            }
            return array
        }

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)

        val vm : ConfigurationViewModel by activityViewModels()
        sharedViewModel = vm
        sharedViewModel.createFieldModel.fieldTypes = fieldTypes

        sharedViewModel.createFieldModel.currentField?.value?.type?.let { fieldType ->
            sharedViewModel.createFieldModel.fieldTypePosition.value = FieldTypeConverter.toIndex( fieldType )
        }

//        wizardMode = arguments?.getBoolean(Keys.kWizardMode.value, false) ?: false
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View?
    {
        _binding = FragmentCreateFieldBinding.inflate(inflater, container, false)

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
            createFieldFragment = this@CreateFieldFragment
            this.executePendingBindings()
        }

        composableInputDialogHost = ComposableInputDialogHost()
        composableDatePickerDialogHost = ComposableDatePickerDialogHost()
        composableNotificationDialogHost = ComposableNotificationDialogHost()

        binding.dialogComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        binding.dialogComposeView.setContent {
            composableInputDialogHost.Content()
            composableDatePickerDialogHost.Content()
            composableNotificationDialogHost.Content()
        }

        sharedViewModel.createStudyModel.currentStudy?.value?.let { study ->
            this.study = study
        }

        sharedViewModel.createFieldModel.currentField?.value?.let { field ->
            this.field = field
        }

        field.parentUUID?.let {
            isBlockField = true
            binding.blockButtonLayout.visibility = View.VISIBLE
            binding.normalButtonLayout.visibility = View.GONE
        }

        field.fields?.let {
            binding.fieldBlockContainerCheckBox.isChecked = true
        }

        binding.fieldIndexEditText.setText( "${field.index}.")

        binding.beginBlockTip.setOnClickListener {
            composableNotificationDialogHost.show(title = "", message = resources.getString(R.string.field_block_hint))
        }

        binding.fieldBlockContainerCheckBox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener
        {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean)
            {
                if (isChecked)
                {
                    if (field.fields == null)
                    {
                        field.fields = ArrayList<Field>()
                    }
                    binding.saveButton.text = resources.getString(R.string.next)
                }
                else
                {
                    field.fields = null
                    binding.saveButton.text = resources.getString(R.string.save)
                }
            }
        })

        binding.deleteImageView.setOnClickListener {
            sharedViewModel.createStudyModel.currentStudy?.value?.let  { study ->

                sharedViewModel.createFieldModel.deleteCurrentField( study )
                findNavController().popBackStack()
            }
        }

        checkboxLayout = view.findViewById(R.id.layout_field_checkbox)
        checkboxRecyclerView = checkboxLayout.findViewById<RecyclerView>( R.id.checkbox_recycler_view )
        createFieldCheckboxAdapter = CreateFieldCheckboxAdapter( field.fieldOptions )
        createFieldCheckboxAdapter.shouldDeleteCheckboxFieldOption = this::shouldDeleteCheckboxFieldOption
        checkboxRecyclerView.adapter = createFieldCheckboxAdapter
        checkboxRecyclerView.layoutManager = LinearLayoutManager(activity)
        checkboxRecyclerView.recycledViewPool.setMaxRecycledViews(0, 0 );

        dropdownLayout = view.findViewById(R.id.layout_field_dropdown)
        dropdownRecyclerView = dropdownLayout.findViewById<RecyclerView>( R.id.dropdown_recycler_view )
        createFieldDropdownAdapter = CreateFieldDropdownAdapter( field.fieldOptions )
        createFieldDropdownAdapter.shouldDeleteDropdownFieldOption = this::shouldDeleteDropdownFieldOption
        dropdownRecyclerView.adapter = createFieldDropdownAdapter
        dropdownRecyclerView.recycledViewPool.setMaxRecycledViews(0, 0 );
        dropdownRecyclerView.layoutManager = LinearLayoutManager(activity)

        val minimumNumberCheckBox = view.findViewById<CheckBox>(R.id.minimum_number_checkBox)
        val maximumNumberCheckBox = view.findViewById<CheckBox>(R.id.maximum_number_checkBox)
        val minimumNumberEditText = view.findViewById<EditText>(R.id.minimum_number_edit_text)
        val maximumNumberEditText = view.findViewById<EditText>(R.id.maximum_number_edit_text)

        minimumNumberCheckBox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener
        {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean)
            {
                if (isChecked)
                {
                    minimumNumberEditText.visibility = View.VISIBLE
                }
                else
                {
                    minimumNumberEditText.visibility = View.GONE
                }
            }
        })

        maximumNumberCheckBox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener
        {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean)
            {
                if (isChecked)
                {
                    maximumNumberEditText.visibility = View.VISIBLE
                }
                else
                {
                    maximumNumberEditText.visibility = View.GONE
                }
            }
        })

        val minimumDateCheckBox = view.findViewById<CheckBox>(R.id.minimum_date_checkBox)
        val maximumDateCheckBox = view.findViewById<CheckBox>(R.id.maximum_date_checkBox)
        val minimumDateLayout = view.findViewById<LinearLayout>(R.id.minimum_date_layout)
        val maximumDateLayout = view.findViewById<LinearLayout>(R.id.maximum_date_layout)
        val minimumDateEditText = view.findViewById<EditText>(R.id.minimum_date_edit_text)
        val maximumDateEditText = view.findViewById<EditText>(R.id.maximum_date_edit_text)
        val minimumDateCalendarButton = view.findViewById<Button>(R.id.minimum_date_calendar_button)
        val maximumDateCalendarButton = view.findViewById<Button>(R.id.maximum_date_calendar_button)

        val dateCheckBox = view.findViewById<CheckBox>(R.id.date_checkBox)

        dateCheckBox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener
        {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean)
            {
                minimumDateEditText.setText("")
                maximumDateEditText.setText("")

                if (isChecked)
                {
                    field.date = true
                    minimumDateCheckBox.visibility = View.VISIBLE
                    maximumDateCheckBox.visibility = View.VISIBLE
                }
                else
                {
                    field.date = false
                    minimumDateCheckBox.isChecked = false
                    maximumDateCheckBox.isChecked = false
                    minimumDateCheckBox.visibility = View.GONE
                    maximumDateCheckBox.visibility = View.GONE
                }
            }
        })

        minimumDateCheckBox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener
        {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean)
            {
                if (isChecked)
                {
                    minimumDateLayout.visibility = View.VISIBLE
                }
                else
                {
                    minimumDateLayout.visibility = View.GONE
                }
            }
        })

        maximumDateCheckBox.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener
        {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean)
            {
                if (isChecked)
                {
                    maximumDateLayout.visibility = View.VISIBLE
                }
                else
                {
                    maximumDateLayout.visibility = View.GONE
                }
            }
        })

        minimumDateCalendarButton.setOnClickListener {
            composableDatePickerDialogHost.show(date = Date()) { date ->
                date?.let {
                    sharedViewModel.currentConfiguration?.value?.let { config ->
                        field.minimum = date.time.toDouble()
                        minimumDateEditText.setText( DateUtils.dateString( date, config.dateFormat ))
                    }
                }
            }
        }

        maximumDateCalendarButton.setOnClickListener {
            composableDatePickerDialogHost.show(date = Date()) { date ->
                date?.let {
                    sharedViewModel.currentConfiguration?.value?.let { config ->
                        field.maximum = date.time.toDouble()
                        maximumDateEditText.setText( DateUtils.dateString( date, config.dateFormat ))
                    }
                }
            }
        }

        if (field.type == FieldType.Date)
        {
            field.minimum?.let {
                val date = Date( it.toLong())
                minimumDateCheckBox.isChecked = true
                minimumDateCheckBox.visibility = View.VISIBLE
                minimumDateLayout.visibility = View.VISIBLE
                sharedViewModel.currentConfiguration?.value?.let { config ->
                    minimumDateEditText.setText( DateUtils.dateString( date, config.dateFormat ))
                }
            }

            field.maximum?.let {
                val date = Date( it.toLong())
                maximumDateCheckBox.isChecked = true
                maximumDateCheckBox.visibility = View.VISIBLE
                maximumDateLayout.visibility = View.VISIBLE
                sharedViewModel.currentConfiguration?.value?.let { config ->
                    maximumDateEditText.setText( DateUtils.dateString( date, config.dateFormat ))
                }
            }
        }

        // respond to changes to the FieldType dropdown
        sharedViewModel.createFieldModel.fieldType.observe( viewLifecycleOwner, androidx.lifecycle.Observer { fieldType ->

            val textLayout = view.findViewById<LinearLayout>(R.id.layout_field_text)
            val numberLayout = view.findViewById<LinearLayout>(R.id.layout_field_number)
            val dateLayout = view.findViewById<LinearLayout>(R.id.layout_field_date)

            binding.fieldBlockContainerLayout.visibility = View.GONE

            minimumNumberCheckBox.isChecked = false
            maximumNumberCheckBox.isChecked = false
            minimumNumberEditText.visibility = View.GONE
            maximumNumberEditText.visibility = View.GONE

            minimumDateCheckBox.isChecked = false
            maximumDateCheckBox.isChecked = false
            minimumDateLayout.visibility = View.GONE
            maximumDateLayout.visibility = View.GONE

            minimumDateCheckBox.visibility = View.GONE
            maximumDateCheckBox.visibility = View.GONE

            when (fieldType)
            {
                FieldType.Note -> {
                    textLayout.visibility = View.GONE
                    numberLayout.visibility = View.GONE
                    dateLayout.visibility = View.GONE
                    checkboxLayout.visibility = View.GONE
                    dropdownLayout.visibility = View.GONE
                }
                FieldType.Text -> {
                    textLayout.visibility = View.VISIBLE
                    numberLayout.visibility = View.GONE
                    dateLayout.visibility = View.GONE
                    checkboxLayout.visibility = View.GONE
                    dropdownLayout.visibility = View.GONE
                }
                FieldType.Number -> {
                    if (!isBlockField)
                    {
                        binding.fieldBlockContainerLayout.visibility = View.VISIBLE
                    }
                    textLayout.visibility = View.GONE
                    numberLayout.visibility = View.VISIBLE
                    dateLayout.visibility = View.GONE
                    checkboxLayout.visibility = View.GONE
                    dropdownLayout.visibility = View.GONE

                    field.minimum?.let {
                        minimumNumberCheckBox.isChecked = true
                        minimumNumberEditText.visibility = View.VISIBLE
                        minimumNumberEditText.setText(it.toInt().toString())
                    }

                    field.maximum?.let {
                        maximumNumberCheckBox.isChecked = true
                        maximumNumberEditText.visibility = View.VISIBLE
                        maximumNumberEditText.setText(it.toInt().toString())
                    }
                }
                FieldType.Date -> {
                    textLayout.visibility = View.GONE
                    numberLayout.visibility = View.GONE
                    dateLayout.visibility = View.VISIBLE
                    checkboxLayout.visibility = View.GONE
                    dropdownLayout.visibility = View.GONE

                    field.minimum?.let {
                        val date = Date( it.toLong())
                        minimumDateCheckBox.isChecked = true
                        minimumDateCheckBox.visibility = View.VISIBLE
                        minimumDateLayout.visibility = View.VISIBLE
                        sharedViewModel.currentConfiguration?.value?.let { config ->
                            minimumDateEditText.setText( DateUtils.dateString( date, config.dateFormat ))
                        }
                    }

                    field.maximum?.let {
                        val date = Date( it.toLong())
                        maximumDateCheckBox.isChecked = true
                        maximumDateCheckBox.visibility = View.VISIBLE
                        maximumDateLayout.visibility = View.VISIBLE
                        sharedViewModel.currentConfiguration?.value?.let { config ->
                            maximumDateEditText.setText( DateUtils.dateString( date, config.dateFormat ))
                        }
                    }
                }
                FieldType.Checkbox -> {
                    textLayout.visibility = View.GONE
                    numberLayout.visibility = View.GONE
                    dateLayout.visibility = View.GONE
                    checkboxLayout.visibility = View.VISIBLE
                    dropdownLayout.visibility = View.GONE
                }
                FieldType.Dropdown -> {
                    textLayout.visibility = View.GONE
                    numberLayout.visibility = View.GONE
                    dateLayout.visibility = View.GONE
                    checkboxLayout.visibility = View.GONE
                    dropdownLayout.visibility = View.VISIBLE
                }
                else -> {}
            }
        })

        if (study.samplingMethod == SamplingMethod.Structure && field.uuid == study.skipFieldUuid)
        {
            sharedViewModel.createFieldModel.onFieldTypeSelected(null,null, 3, 0)
            binding.deleteImageView.visibility = View.GONE
            binding.fieldTypeLayout.visibility = View.GONE
            checkboxLayout.findViewById<CheckBox>(R.id.pii_checkBox).visibility = View.GONE
            checkboxLayout.findViewById<CheckBox>(R.id.required_checkBox).visibility = View.GONE
        }

        val checkboxAddAnotherButton = checkboxLayout.findViewById<Button>(R.id.add_another_button)

        checkboxAddAnotherButton.setOnClickListener {
            composableInputDialogHost.show(
                title = null,
                description = resources.getString(R.string.option_item_name),
                text = "",
                onResult = { text ->
                    if (text.isNotEmpty()) {
                        val fieldOption = FieldOption( text )
                        field.fieldOptions.add( fieldOption )
                        createFieldCheckboxAdapter.updateFieldOptions( field.fieldOptions )
                    }
                }
            )
        }

        val dropdownAddAnotherButton = dropdownLayout.findViewById<Button>(R.id.add_another_button)

        dropdownAddAnotherButton.setOnClickListener {
            composableInputDialogHost.show(
                title = null,
                description = resources.getString(R.string.option_item_name),
                text = "",
                onResult = { text ->
                    if (text.isNotEmpty()) {
                        val fieldOption = FieldOption( text )
                        field.fieldOptions.add( fieldOption )
                        createFieldDropdownAdapter.updateFieldOptions( field.fieldOptions )
                    }
                }
            )
        }

        binding.saveButton.setOnClickListener {
            if (study.samplingMethod == SamplingMethod.Structure && field.uuid == study.skipFieldUuid)
            {
                DAO.fieldDAO.createOrUpdateField( field, field.version )
                findNavController().popBackStack()
                return@setOnClickListener
            }

            if (field.type == FieldType.Date && !field.date && !field.time)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString( R.string.select_date_type), Toast.LENGTH_LONG).show()
            }
            else
            {
                field.studyUuid = study.uuid

                if (field.type == FieldType.Number)
                {
                    if (minimumNumberCheckBox.isChecked)
                    {
                        minimumNumberEditText.text.toString().toDoubleOrNull()?.let {
                            field.minimum = it
                        }
                    }
                    else
                    {
                        field.minimum = null
                    }

                    if (maximumNumberCheckBox.isChecked)
                    {
                        maximumNumberEditText.text.toString().toDoubleOrNull()?.let {
                            field.maximum = it
                        }
                    }
                    else
                    {
                        field.maximum = null
                    }
                }

                if (field.type == FieldType.Date)
                {
                    if (!minimumDateCheckBox.isChecked)
                    {
                        field.minimum = null
                    }
                    if (!maximumDateCheckBox.isChecked)
                    {
                        field.maximum = null
                    }
                }

                if (field.minimum != null && field.maximum !=null && field.minimum!! > field.maximum!!)
                {
                    Toast.makeText(requireActivity().applicationContext, resources.getString( R.string.min_greater_than_max ), Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }

                if (field.isCollectionField)
                {
                    if (!study.collectionFields.contains (field))
                    {
                        study.collectionFields.add( field )
                    }
                }
                else
                {
                    if (!study.fields.contains (field))
                    {
                        study.fields.add( field )
                    }
                }

                if (field.fields == null)
                {
                    sharedViewModel.primarySampleGuidanceStep++
                    findNavController().popBackStack()
                }
                else
                {
                    field.version = UUID.randomUUID().toString()
                    sharedViewModel.createFieldModel.setParentField( field )

                    field.fields?.let { fields ->
                        val childField = Field( field.uuid, fields.size+1,"", FieldType.Text, false, false, false, false, false, false, null, null,study.uuid )
                        childField.isCollectionField = field.isCollectionField
                        fields.add( childField )
                        sharedViewModel.createFieldModel.setCurrentField( childField )
                        findNavController().navigate( R.id.action_navigate_to_CreateFieldFragment )
                    }
                }
            }
        }

        binding.cancelButton.setOnClickListener {
            sharedViewModel.primarySampleGuidanceStep++
            findNavController().popBackStack()
        }

        binding.addAnotherButton.setOnClickListener {
            if (binding.fieldNameEditText.text.isEmpty())
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString( R.string.enter_name), Toast.LENGTH_LONG).show()
            }
            else
            {
                field.studyUuid = study.uuid

                minimumNumberEditText.text.toString().toDoubleOrNull()?.let {
                    field.minimum = it
                }

                maximumNumberEditText.text.toString().toDoubleOrNull()?.let {
                    field.maximum = it
                }

                if (minimumDateEditText.tag is Double)
                {
                    field.minimum = minimumDateEditText.tag as Double
                }

                if (maximumDateEditText.tag is Double)
                {
                    field.maximum = maximumDateEditText.tag as Double
                }

                if (field.minimum != null && field.maximum !=null && field.minimum!! > field.maximum!!)
                {
                    Toast.makeText(requireActivity().applicationContext, resources.getString( R.string.min_greater_than_max ), Toast.LENGTH_LONG).show()
                }
                else
                {
                    sharedViewModel.createFieldModel.parentField?.value?.let { parentField ->
                        parentField.fields?.let { fields ->
                            val childField = Field( parentField.uuid, fields.size+1, "", FieldType.Text, false, false, false, false, false, false, null, null,study.uuid )
                            childField.isCollectionField = parentField.isCollectionField
                            fields.add( childField )
                            sharedViewModel.createFieldModel.setCurrentField( childField )
                            findNavController().navigate( R.id.action_navigate_to_CreateFieldFragment )
                        }
                    }
                }
            }
        }

        binding.endBlockButton.setOnClickListener {
            minimumNumberEditText.text.toString().toDoubleOrNull()?.let {
                field.minimum = it
            }

            maximumNumberEditText.text.toString().toDoubleOrNull()?.let {
                field.maximum = it
            }

            if (minimumDateEditText.tag is Double)
            {
                field.minimum = minimumDateEditText.tag as Double
            }

            if (maximumDateEditText.tag is Double)
            {
                field.maximum = maximumDateEditText.tag as Double
            }

            if (field.minimum != null && field.maximum !=null && field.minimum!! > field.maximum!!)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString( R.string.min_greater_than_max ), Toast.LENGTH_LONG).show()
            }
            else
            {
                if (study.samplingMethod == SamplingMethod.Strata)
                {
                    findNavController().popBackStack( R.id.StrataSampleFragment, false )
                }
                else
                {
                    findNavController().popBackStack( R.id.PrimarySampleFragment, false )
                }
            }
        }

        if (wizardMode)
        {
            setupGuidance()
        }
    }

    override fun onResume()
    {
        super.onResume()
        (requireActivity().application as? MainApplication)?.currentFragment = FragmentNumber.CreateFieldFragment.value.toString() + ": " + this.javaClass.simpleName
    }

    private fun shouldDeleteCheckboxFieldOption(fieldOption: FieldOption)
    {
        field.fieldOptions.remove(fieldOption)
        createFieldCheckboxAdapter.updateFieldOptions( field.fieldOptions )
    }

    private fun shouldDeleteDropdownFieldOption(fieldOption: FieldOption)
    {
        field.fieldOptions.remove(fieldOption)
        createFieldDropdownAdapter.updateFieldOptions( field.fieldOptions )
    }

    private var guidanceStep by mutableStateOf(0)
    private val guidanceSteps = 3
    private var guidanceVisible = false
    private val guidanceCardGap = 10
    private val guidanceScreenMargin = 10
    private val guidanceTargetRect = Rect()
    private var nameTextWatcher: TextWatcher? = null
    private var nameValid by mutableStateOf(false)
    private fun nameIsValid(): Boolean
    {
        return !binding.fieldNameEditText.text.toString().trim().isEmpty()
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
                    0 -> "Name your Field"
                    1 -> "Select the Field Type"
                    2 -> "Save your Field"
                    else -> ""
                },
                description = when (guidanceStep) {
                    0 -> "Enter the name of your Field."
                    1 -> "Select the type of this Field."
                    2 -> "Tap the Save button to save your Field."
                    else -> ""
                },
                progress = "Field setup • ${guidanceStep + 1} of $guidanceSteps",
                showSkipButton = true,
                showPrevButton = guidanceStep > 0,
                showNextButton = guidanceStep < 2,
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

                        if (guidanceStep == 2)
                        {
                            val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                            imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
                        }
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

        binding.fieldNameEditText.addTextChangedListener(nameTextWatcher)

        binding.guidedSetupComposeView.post {
            updateGuidancePosition()
        }
    }

    private fun getCurrentGuidanceTarget(): View? {
        return when (guidanceStep) {
            0 -> binding.fieldNameGuidedLayout
            1 -> binding.fieldTypeLayout
            2 -> binding.saveButton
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
        nameTextWatcher?.let {
            binding.fieldNameEditText.removeTextChangedListener(it)
        }

        checkboxRecyclerView.adapter = null
        dropdownRecyclerView.adapter = null

        _binding = null

        super.onDestroyView()
    }
}
