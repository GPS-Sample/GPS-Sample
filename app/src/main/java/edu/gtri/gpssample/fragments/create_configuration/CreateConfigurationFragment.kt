/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.fragments.create_configuration

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.location.LocationServices
import com.mapbox.geojson.Point
import edu.gtri.gpssample.R
import edu.gtri.gpssample.application.MainApplication
import edu.gtri.gpssample.constants.*
import edu.gtri.gpssample.database.DAO
import edu.gtri.gpssample.database.models.Study
import edu.gtri.gpssample.databinding.FragmentCreateConfigurationBinding
import edu.gtri.gpssample.guided_setup.GuidedSetupCard
import edu.gtri.gpssample.managers.MapManager
import edu.gtri.gpssample.ui.compose.ComposableNotificationDialogHost
import edu.gtri.gpssample.viewmodels.ConfigurationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.views.MapView
import java.util.UUID
import android.graphics.Rect
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import android.view.ViewTreeObserver
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import androidx.collection.emptyLongSet

class CreateConfigurationFragment : Fragment()
{
    private var _binding: FragmentCreateConfigurationBinding? = null
    private val binding get() = _binding!!
    private var wizardMode = false
    private lateinit var sharedViewModel : ConfigurationViewModel
    private lateinit var manageStudiesAdapter: ManageStudiesAdapter
    private lateinit var composableNotificationDialogHost: ComposableNotificationDialogHost
    private var guidanceVisible by mutableStateOf(true)
    private var nameTextWatcher: TextWatcher? = null
    private var passwordTextWatcher: TextWatcher? = null
    private val configurationGuidanceSteps = 6
    private val guidanceTargetRect = Rect()
    private val guidanceCardGap = 10

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)

        wizardMode = arguments?.getBoolean(Keys.kWizardMode.value, false) ?: false

        val vm : ConfigurationViewModel by activityViewModels()
        sharedViewModel = vm
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View?
    {
        _binding = FragmentCreateConfigurationBinding.inflate(inflater, container, false)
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
            createConfigurationFragment = this@CreateConfigurationFragment
        }

        composableNotificationDialogHost = ComposableNotificationDialogHost()

        binding.dialogComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        binding.dialogComposeView.setContent {
            composableNotificationDialogHost.Content()
        }

        if (wizardMode) {
            val screenHeight = resources.displayMetrics.heightPixels
            binding.guidanceScrollSpacer.layoutParams = binding.guidanceScrollSpacer.layoutParams.apply {
                height = screenHeight
            }
        }
        else
        {
            binding.guidanceScrollSpacer.layoutParams = binding.guidanceScrollSpacer.layoutParams.apply {
                height = 0
            }
        }

        binding.minGpsPrecisionEditText.setInputType(InputType.TYPE_CLASS_NUMBER)

        binding.minGpsPrecisionTip.setOnClickListener {
            var gpsAccuracyHint = resources.getString( R.string.gpsaccuracy_hint1_3 ) + "\n\n"
            gpsAccuracyHint += resources.getString( R.string.gpsaccuracy_hint2_3 ) + "\n"
            gpsAccuracyHint += resources.getString( R.string.gpsaccuracy_hint3_3 )

            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = gpsAccuracyHint)
        }

        binding.encryptionPasswordTip.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.encryption_hint))
        }

        binding.supervisorEditTip.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.supervisor_edit_tip))
        }

        binding.manualEntryTip.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.manual_hint))
        }

        binding.subaddressTip.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.subaddress_hint))
        }

        binding.autoIncrementTip.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.autoincrement_hint))
        }

        binding.proximityWarningHint.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.proximity_hint))
        }

        binding.geofenceHint.setOnClickListener {
            composableNotificationDialogHost.show(title = resources.getString(R.string.info), message = resources.getString(R.string.geofence_hint))
        }

        binding.cancelButton.setOnClickListener {
            findNavController().popBackStack()
        }

        val items = ArrayList<String>()
        val mapEngines = resources.getTextArray( R.array.map_engines )

        for (mapEngine in mapEngines)
        {
            items.add( mapEngine.toString() )
        }

        binding.mapEngineSpinner.adapter = ArrayAdapter<String>(requireContext(), android.R.layout.simple_spinner_dropdown_item, items )

        binding.mapEngineSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener
        {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long)
            {
                // Note! OnItemSelected fires automatically when the fragment is created
                sharedViewModel.currentConfiguration?.value?.let { config ->
                    config.mapEngineIndex = position
//                    MapManager.instance().selectMap( requireActivity(), config, binding.osmMapView, binding.mapboxMapView, binding.northUpImageView, null ) { mapView ->
//                        binding.osmLabel.visibility = if (mapView is MapView) View.VISIBLE else View.GONE
//
//                        if (ContextCompat.checkSelfPermission(requireActivity(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
//                        {
//                            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
//
//                            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
//                                if (location != null)
//                                {
//                                    val point = Point.fromLngLat( location.longitude, location.latitude )
//                                    MapManager.instance().centerMap( point, mapView )
//                                }
//                            }
//                        }
//                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

//        binding.mapOverlayView.setOnClickListener {
//            binding.addEnumerationAreaButton.performClick()
//        }

        sharedViewModel.currentConfiguration?.value?.let { config ->
            binding.mapEngineSpinner.setSelection(config.mapEngineIndex)

            if (!config.proximityWarningIsEnabled)
            {
                binding.proximityWarningLayout.visibility = View.GONE
            }
            if (!config.geofenceIsEnabled)
            {
                binding.geofenceLayout.visibility = View.GONE
            }
        }

        binding.saveButton.setOnClickListener {

            if (binding.configNameEditText.text.toString().isEmpty())
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.enter_name), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (binding.minGpsPrecisionEditText.text.toString().isEmpty())
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.desired_gps_position), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (binding.encryptionPasswordEditText.text.toString().length < 6)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.min_password_required), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            sharedViewModel.currentConfiguration?.value?.let { config ->
                if (DAO.configDAO.nameExists( config ))
                {
                    Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.name_already_exists), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (config.minGpsPrecision == 0)
                {
                    Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.desired_gps_position), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                binding.progressOverlayView.visibility = View.VISIBLE

                viewLifecycleOwner.lifecycleScope.launch {
                    withContext(Dispatchers.IO)
                    {
                        DAO.configDAO.createOrUpdateConfig( config,UUID.randomUUID().toString())
                    }

                    // back on the main thread...
                    binding.progressOverlayView.visibility = View.GONE

                    findNavController().popBackStack()
                }
            }
        }

        binding.proximityWarningEnabledSwitch.setOnClickListener {
            if (binding.proximityWarningEnabledSwitch.isChecked)
            {
                binding.proximityWarningLayout.visibility = View.VISIBLE
            }
            else
            {
                binding.proximityWarningLayout.visibility = View.GONE
            }
        }

        binding.geofenceSwitch.setOnClickListener {
            if (binding.geofenceSwitch.isChecked)
            {
                binding.geofenceLayout.visibility = View.VISIBLE
            }
            else
            {
                binding.geofenceLayout.visibility = View.GONE
            }
        }

        binding.addEnumerationAreaButton.setOnClickListener {
            binding.progressOverlayView.visibility = View.VISIBLE

            sharedViewModel.currentConfiguration?.value?.let { config ->
                if (config.enumAreas.isEmpty())
                {
                    config.enumAreas = DAO.enumAreaDAO.getEnumAreas( config )
                }
            }

            binding.progressOverlayView.visibility = View.GONE

            val bundle = Bundle()
            bundle.putBoolean( Keys.kEditMode.value, true )
            bundle.putBoolean( Keys.kWizardMode.value, wizardMode )

            findNavController().navigate(R.id.action_navigate_to_CreateEnumerationAreaFragment,bundle)
        }

        binding.addStudyButton.setOnClickListener{
            val bundle = Bundle()
            bundle.putBoolean( Keys.kWizardMode.value, wizardMode )
            sharedViewModel.createStudyModel.createNewStudy()
            findNavController().navigate(R.id.action_navigate_to_CreateStudyFragment,bundle)
        }

        manageStudiesAdapter = ManageStudiesAdapter(listOf<Study>())
        manageStudiesAdapter.didSelectStudy = this::didSelectStudy

        binding.studiesRecycler.itemAnimator = DefaultItemAnimator()
        binding.studiesRecycler.adapter = manageStudiesAdapter
        binding.studiesRecycler.layoutManager = LinearLayoutManager(activity )

        if (wizardMode)
        {
            setupConfigurationGuidance()
        }
    }

    override fun onResume()
    {
        super.onResume()

        (requireActivity().application as? MainApplication)?.currentFragment = FragmentNumber.CreateConfigurationFragment.value.toString() + ": " + this.javaClass.simpleName

        manageStudiesAdapter.updateStudies(sharedViewModel.currentConfiguration?.value?.studies)
    }

    private fun didSelectStudy(study: Study)
    {
        sharedViewModel.createStudyModel.setCurrentStudy(study)
        findNavController().navigate(R.id.action_navigate_to_CreateStudyFragment)
    }

    private fun setConfigurationControlsEnabled(enabled: Boolean)
    {
        binding.configNameEditText.isEnabled = enabled
        binding.mapEngineSpinner.isEnabled = enabled
        binding.distanceFormatSpinner.isEnabled = enabled
        binding.dateFormatSpinner.isEnabled = enabled
        binding.timeFormatSpinner.isEnabled = enabled

        binding.minGpsPrecisionEditText.isEnabled = enabled
        binding.encryptionPasswordEditText.isEnabled = enabled

        binding.supervisorEditSwitch.isEnabled = enabled
        binding.locationSwitch.isEnabled = enabled
        binding.subaddressRequiredSwitch.isEnabled = enabled
        binding.autoSubaddressSwitch.isEnabled = enabled
        binding.proximityWarningEnabledSwitch.isEnabled = enabled
        binding.geofenceSwitch.isEnabled = enabled

        binding.proximityWarningEditText.isEnabled = enabled
        binding.geofenceEditText.isEnabled = enabled

        binding.addStudyButton.isEnabled = enabled
        binding.saveButton.isEnabled = enabled
        binding.cancelButton.isEnabled = enabled

        setGuidanceScrollingEnabled( enabled )
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setGuidanceScrollingEnabled(enabled: Boolean)
    {
        binding.configScrollView.setOnTouchListener { _, _ ->
            !enabled
        }
    }

    private fun scrollTargetToTop(target: View, onComplete: () -> Unit)
    {
        val scrollView = binding.configScrollView

        scrollView.post {
            val targetLocation = IntArray(2)
            val scrollLocation = IntArray(2)

            target.getLocationOnScreen(targetLocation)
            scrollView.getLocationOnScreen(scrollLocation)

            val topPadding = (20 * resources.displayMetrics.density).toInt()

            val destinationY = (
                    scrollView.scrollY +
                            targetLocation[1] -
                            scrollLocation[1] -
                            topPadding
                    ).coerceAtLeast(0)

            scrollView.smoothScrollTo(0, destinationY)

            scrollView.postDelayed({
                onComplete()
            }, 300)
        }
    }

    private fun showGuidanceStep()
    {
        val target = getCurrentGuidanceTarget() ?: return

        scrollTargetToTop(target) {
            target.requestFocus()
            updateGuidancePosition()
        }

        updateGuidanceInteractionState()
    }

    private fun getCurrentGuidanceTarget(): View?
    {
        if (sharedViewModel.guidanceStep == 5)
        {
            binding.guidanceScrollSpacer.layoutParams = binding.guidanceScrollSpacer.layoutParams.apply {
                height = 0
            }
        }
        
        return when (sharedViewModel.guidanceStep) {
            0 -> binding.configNameLayout
            1 -> binding.mapEngineLayout
            2 -> binding.encryptionPasswordLayout
            3 -> binding.enumerationAreaLayout
            4 -> binding.studyLayout
            5 -> binding.saveButton
            else -> null
        }
    }

    private fun updateGuidanceInteractionState()
    {
        if (!guidanceVisible)
        {
            setConfigurationControlsEnabled(true)
            return
        }

        setConfigurationControlsEnabled(false)

        when (sharedViewModel.guidanceStep)
        {
            0 -> binding.configNameEditText.isEnabled = true
            1 -> binding.mapEngineSpinner.isEnabled = true
            2 -> binding.encryptionPasswordEditText.isEnabled = true
            3 -> binding.addEnumerationAreaButton.isEnabled = true
            4 -> binding.addStudyButton.isEnabled = true
            5 -> binding.saveButton.isEnabled = true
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

        if (target == null || !target.getGlobalVisibleRect(guidanceTargetRect))
        {
            spotlight.clearTarget()
            card.visibility = View.GONE
            return
        }

        val rootLocation = IntArray(2)
        root.getLocationOnScreen(rootLocation)

        val density = resources.displayMetrics.density
        val gap = (guidanceCardGap * density).toInt()

        // Convert the target rectangle into root-layout coordinates.
        val targetTop = guidanceTargetRect.top - rootLocation[1]
        val targetBottom = guidanceTargetRect.bottom - rootLocation[1]

        // Use the visible window area so the keyboard is accounted for.
        val visibleWindow = Rect()
        root.getWindowVisibleDisplayFrame(visibleWindow)

        // Make sure the Compose card is visible and has been measured.
        card.visibility = View.VISIBLE

        card.post {
            if (!guidanceVisible || !card.isShown) return@post

            val cardHeight = card.height
            if (cardHeight == 0) return@post

            var cardTop = targetBottom + gap

            if (sharedViewModel.guidanceStep == 5)
            {
                cardTop = targetTop - cardHeight - gap
            }

            val params = card.layoutParams as FrameLayout.LayoutParams

            if (params.topMargin != cardTop || params.gravity != (Gravity.TOP or Gravity.START))
            {
                params.gravity = Gravity.TOP or Gravity.START
                params.topMargin = cardTop
                params.bottomMargin = 0
                card.layoutParams = params
            }

            spotlight.highlight(target)
        }
    }

    private var configurationNameValid by mutableStateOf(false)
    private var passwordValid by mutableStateOf(false)

    private fun configurationNameIsValid(): Boolean
    {
        return !binding.configNameEditText.text.toString().trim().isEmpty()
    }

    private fun passwordIsValid(): Boolean
    {
        return !binding.encryptionPasswordEditText.text.toString().trim().isEmpty()
    }

    private fun setupConfigurationGuidance()
    {
        configurationNameValid = configurationNameIsValid()
        passwordValid = passwordIsValid()

        binding.guidedSetupComposeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        updateGuidanceInteractionState()

        binding.guidedSetupComposeView.setContent {
            if (guidanceVisible)
            {
                GuidedSetupCard(
                    title = when (sharedViewModel.guidanceStep) {
                        0 -> "Name your Configuration"
                        1 -> "Select a Map Engine"
                        2 -> "Set an Encryption Password"
                        3 -> "Create the Enumeration Area"
                        4 -> "Create the Study"
                        5 -> "Save your Configuration"
                        else -> ""
                    },
                    description = when (sharedViewModel.guidanceStep) {
                        0 -> "Enter a name that will help you identify this Configuration later."
                        1 -> "Choose the Map Engine you want to use."
                        2 -> "Enter an encryption password for your Configuration."
                        3 -> "Tap the + button to begin the creation of your Enumeration Area."
                        4 -> "Tap the + button to begin the creation of your Study."
                        5 -> "Tap the Save button to save your Configuration."
                        else -> ""
                    },
                    progress = "Configuration setup • ${sharedViewModel.guidanceStep + 1} of $configurationGuidanceSteps",
                    showPrevButton = sharedViewModel.guidanceStep > 0,
                    showNextButton = sharedViewModel.guidanceStep < 3,
                    nextEnabled = when (sharedViewModel.guidanceStep) {
                        0 -> configurationNameValid
                        2 -> passwordValid
                        else -> true
                    },
                    onNext = {
                        if (sharedViewModel.guidanceStep < configurationGuidanceSteps - 1)
                        {
                            sharedViewModel.guidanceStep++
                            showGuidanceStep()
                        }
                        else
                        {
                            dismissConfigurationGuidance()
                        }
                    },
                    onPrevious = {
                        if (sharedViewModel.guidanceStep > 0)
                        {
                            sharedViewModel.guidanceStep--
                            showGuidanceStep()
                        }
                    },
                    onSkip = {
                        dismissConfigurationGuidance()
                    }
                )
            }
        }

        binding.guidedSetupComposeView.visibility = View.VISIBLE

        nameTextWatcher = object : TextWatcher
        {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int)
            {
                configurationNameValid = !s.toString().trim().isEmpty()
            }
        }

        passwordTextWatcher = object : TextWatcher
        {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int)
            {
                passwordValid = s.toString().trim().count() >= 6
            }
        }

        binding.guidedSetupComposeView.visibility = View.VISIBLE
        binding.configNameEditText.addTextChangedListener(nameTextWatcher)
        binding.encryptionPasswordEditText.addTextChangedListener(passwordTextWatcher)
        binding.guidedSetupComposeView.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START)

        showGuidanceStep()
    }

    private fun dismissConfigurationGuidance()
    {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)

        wizardMode = false
        guidanceVisible = false

        binding.guidedSetupSpotlight.clearTarget()
        binding.guidedSetupComposeView.visibility = View.GONE

        binding.guidanceScrollSpacer.layoutParams = binding.guidanceScrollSpacer.layoutParams.apply {
            height = 0
        }

        updateGuidanceInteractionState()
    }

    override fun onDestroyView()
    {
        binding.studiesRecycler.adapter = null

        nameTextWatcher?.let {
            binding.configNameEditText.removeTextChangedListener(it)
        }

        nameTextWatcher = null

        passwordTextWatcher?.let {
            binding.encryptionPasswordEditText.removeTextChangedListener(it)
        }

        passwordTextWatcher = null

        binding.guidedSetupSpotlight.clearTarget()

        _binding = null

        super.onDestroyView()
    }
}