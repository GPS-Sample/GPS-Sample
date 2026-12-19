/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import edu.gtri.gpssample.constants.*
import edu.gtri.gpssample.database.DAO
import edu.gtri.gpssample.database.models.*
import edu.gtri.gpssample.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.Integer.min
import java.util.*
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random

class SamplingViewModel : ViewModel()
{
    private var _currentStudy : MutableLiveData<Study>? = null
    private var _currentConfig : MutableLiveData<Config>? = null
    private var _currentEnumArea : MutableLiveData<EnumArea>? = null
    private var _currentSampledItemsForSampling : ArrayList<EnumerationItem> = ArrayList()

    sealed interface SampleState
    {
        object Idle : SampleState
        object NoEligibleSamples : SampleState
        object SampleGenerated : SampleState
    }

    sealed interface SamplePageState
    {
        object PreviewPage : SamplePageState
        object DuplicatePage : SamplePageState
        object GeofenceViolationPage : SamplePageState
        object GenerateSamplePage : SamplePageState
        object SampleGeneratedPage : SamplePageState
    }

    private val _sampleState = MutableStateFlow<SampleState>(SampleState.Idle )
    val sampleState: StateFlow<SampleState> = _sampleState.asStateFlow()
    private val _samplePageState = MutableStateFlow<SamplePageState>(SamplePageState.PreviewPage )
    val samplePageState: StateFlow<SamplePageState> = _samplePageState.asStateFlow()

    var currentConfig : LiveData<Config>?
        get(){
            return _currentConfig
        }
        set(value){
            _currentConfig = MutableLiveData(value?.value)
        }

    var currentStudy : LiveData<Study>?
        get(){
          return _currentStudy
        }
        set(value){
            _currentStudy = MutableLiveData(value?.value)
        }

    var currentEnumArea : LiveData<EnumArea>?
        get(){
            return _currentEnumArea
        }
        set(value){
            _currentEnumArea = MutableLiveData(value?.value)
        }

    fun setSampleState( state: SampleState )
    {
        _sampleState.value = state
    }

    fun setSamplePageState( state: SamplePageState )
    {
        _samplePageState.value = state
    }

    fun validateRule(rule : Rule, fieldData : FieldData) : Boolean
    {
        var validRule = false

        DAO.fieldDAO.getField( fieldData.fieldUuid )?.let { field ->
            when (field.type) {
                FieldType.Checkbox ->
                {
                    validRule = true

                    rule.operator.let { operator ->
                        when (operator)
                        {
                            Operator.Contains ->
                            {
                                for (ruleOption in rule.fieldDataOptions)
                                {
                                    for (fieldOption in fieldData.fieldDataOptions)
                                    {
                                        if (ruleOption.value && ruleOption.name == fieldOption.name)
                                        {
                                            if (validRule)
                                            {
                                                validRule = fieldOption.value
                                            }
                                            break
                                        }
                                    }
                                }
                            }

                            Operator.Equal ->
                            {
                                var actualRuleName = ""
                                var expectedRuleName = ""

                                // find the single ruleOption that was checked
                                for (ruleOption in rule.fieldDataOptions)
                                {
                                    if (ruleOption.value)
                                    {
                                        expectedRuleName = ruleOption.name
                                        break
                                    }
                                }

                                // find the field options that were checked
                                // if more than one, then set not valid
                                for (fieldOption in fieldData.fieldDataOptions)
                                {
                                    if (fieldOption.value)
                                    {
                                        if (actualRuleName.isEmpty())
                                        {
                                            actualRuleName = fieldOption.name
                                        }
                                        else
                                        {
                                            validRule = false
                                        }
                                    }
                                }

                                // if we found a single rule that was checked
                                // verify that it's the expected rule
                                if (validRule && actualRuleName != expectedRuleName)
                                {
                                    validRule = false
                                }
                            }

                            Operator.NotEqual ->
                            {
                                var actualRuleName = ""
                                var expectedRuleName = ""

                                // find the single ruleOption that was checked
                                for (ruleOption in rule.fieldDataOptions)
                                {
                                    if (ruleOption.value)
                                    {
                                        expectedRuleName = ruleOption.name
                                        break
                                    }
                                }

                                // find the field option that matches the expected
                                // verify that the field option is Not checked
                                for (fieldOption in fieldData.fieldDataOptions)
                                {
                                    if (fieldOption.name == expectedRuleName)
                                    {
                                        if (fieldOption.value)
                                        {
                                            validRule = false
                                        }
                                    }
                                }
                            }

                            else -> {}
                        }
                    }
                }

                FieldType.Number, FieldType.Date -> {
                    // we allow for all of the rule operators
                    // convert string to int
                    try {
                        var ruleNumber = rule.value.toDouble()

                        if (field.type == FieldType.Date)
                        {
                            // unix time is stored as a string in the rule.value property
                            val ruleUnixTime = ruleNumber.toLong()

                            // default to use both date & time fields of the Date for comparison
                            ruleNumber = ruleUnixTime.toDouble()

                            val ruleDate = Date( ruleUnixTime )

                            // if date not checked, clear the date so that comparison is based only on time
                            if (!field.date)
                            {
                                ruleNumber = DateUtils.clearDate(( ruleDate )).time.toDouble()
                            }

                            // if time not checked, clear the time so that comparison is based only on date
                            if (!field.time)
                            {
                                ruleNumber = DateUtils.clearTime(( ruleDate )).time.toDouble()
                            }

                            fieldData.dateValue?.let { fieldUnixTime ->
                                // this is sort of a hack, the fieldUnixTime is saved in the fieldData.numberValue
                                // so that the code below this block works as is.  should probably make a fun out of the
                                // code block below and pass the number value
                                fieldData.numberValue = fieldUnixTime.toDouble()

                                val fieldDate = Date( fieldUnixTime )

                                if (!field.date)
                                {
                                    fieldData.numberValue = DateUtils.clearDate(( fieldDate )).time.toDouble()
                                }
                                if (!field.time)
                                {
                                    fieldData.numberValue = DateUtils.clearTime(( fieldDate )).time.toDouble()
                                }
                            }
                        }

                        // this is the code block mentioned above
                        fieldData.numberValue?.let { number ->
                            rule.operator?.let { operator ->
                                when (operator) {
                                    Operator.Equal -> {
                                        val epsilon = 0.000001
                                        validRule = Math.abs(number - ruleNumber) < epsilon
                                    }
                                    Operator.GreaterThan -> {
                                        validRule = (number > ruleNumber)
                                    }
                                    Operator.GreaterThanOrEqual -> {
                                        validRule = (number >= ruleNumber)
                                    }
                                    Operator.LessThanOrEqual -> {
                                        validRule = (number <= ruleNumber)
                                    }
                                    Operator.LessThan -> {
                                        validRule = (number < ruleNumber)
                                    }
                                    Operator.NotEqual -> {
                                        validRule = (number != ruleNumber)
                                    }
                                    else->{
                                        validRule = false
                                    }
                                }
                            }
                        }
                    }catch (ex : Exception){
                        Log.d("XXXXXX", ex.toString())
                    }
                }

                FieldType.Text ->
                {
                    rule.operator?.let { operator ->
                        if (operator == Operator.Equal)
                        {
                            validRule = fieldData.textValue.equals(rule.value) ?: false
                        }
                        else if (operator == Operator.NotEqual)
                        {
                            validRule = !(fieldData.textValue.equals(rule.value) ?: false)
                        }
                        else if (operator == Operator.Contains)
                        {
                            validRule = rule.value.contains( fieldData.textValue)
                        }
                    }
                }

                FieldType.Dropdown ->
                {
                    rule.operator?.let { operator ->
                        if (operator == Operator.Equal)
                        {
                            validRule = fieldData.textValue.equals(rule.value) ?: false
                        }
                        else if (operator == Operator.NotEqual)
                        {
                            validRule = !(fieldData.textValue.equals(rule.value) ?: false)
                        }
                    }
                }

                else -> {
                    validRule = fieldData.textValue?.equals(rule.value) ?: false
                }
            }
        }

        return validRule
    }

    fun beginSampling()
    {
        _sampleState.value = SampleState.Idle

        currentStudy?.value?.let { study ->
            when( study.samplingMethod )
            {
                SamplingMethod.SimpleRandom ->
                {
                    _currentSampledItemsForSampling.clear()

                    currentConfig?.value?.let { config ->
                        for (enumArea in config.enumAreas)
                        {
                            for (location in enumArea.locations)
                            {
                                if (!location.isLandmark && location.enumerationItems.isNotEmpty())
                                {
                                    for (enumerationItem in location.enumerationItems)
                                    {
                                        if (enumerationItem.reviewStatus != ReviewStatus.Exclude && !_currentSampledItemsForSampling.contains(enumerationItem))
                                        {
                                            _currentSampledItemsForSampling.add(enumerationItem)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val numSamples = drawSample( study.sampleSize, study.sampleType )
                    val numSubsetSamples = drawSubsetSample( study.subsetSampleSize, study.subsetSampleType )

                    if (numSamples + numSubsetSamples > 0)
                    {
                        _sampleState.value = SampleState.SampleGenerated
                    }
                    else
                    {
                        _sampleState.value = SampleState.NoEligibleSamples
                    }
                }

                SamplingMethod.Cluster,
                SamplingMethod.Structure,
                SamplingMethod.SelfWeighted ->
                {
                    performClusterSampling()
                }

                SamplingMethod.Strata ->
                {
                    performStrataSampling()
                }

                SamplingMethod.Systematic ->
                {
                    performSystematicSampling()
                }
                else -> {}
            }
        }
    }

    fun drawSample( studySampleSize: Int, studySampleType: SampleType, isPrimarySample: Boolean = true ) : Int
    {
        var sampleSize = 0
        val validSamples : ArrayList<EnumerationItem> = ArrayList()

        currentStudy?.value?.let { study ->
            for (sampleItem in _currentSampledItemsForSampling)
            {
                sampleItem.samplingState = SamplingState.NotSampled
                sampleItem.enumerationEligibleForSampling = false

                // find and remove items that are not valid
                if (sampleItem.enumerationState == EnumerationState.Enumerated)
                {
                    if (study.filters.isEmpty())
                    {
                        sampleItem.enumerationEligibleForSampling = true
                        validSamples.add(sampleItem)
                        continue
                    }

                    var validSample = true

                    for (filter in study.filters)
                    {
                        var validRule = false

                        filter.rule?.let { rule ->
                            DAO.fieldDAO.getField( rule.fieldUuid )?.let { field ->
                                for (fieldData in sampleItem.fieldDataList) {
                                    DAO.fieldDAO.getField( fieldData.fieldUuid )?.let { f ->
                                        if (field.name.equals( f.name )) {
                                            validRule = validateRule( rule, fieldData )
                                        }
                                    }
                                    if (validRule)
                                    {
                                        break
                                    }
                                }
                            }

                            var filterOperator = rule.filterOperator

                            while (filterOperator != null)
                            {
                                filterOperator.rule?.let { nextRule ->
                                    DAO.fieldDAO.getField( nextRule.fieldUuid )?.let { nextField ->
                                        for (fieldData in sampleItem.fieldDataList)
                                        {
                                            DAO.fieldDAO.getField( fieldData.fieldUuid )?.let { f ->
                                                if (nextField.name.equals( f.name ))
                                                {
                                                    val nextRuleValid = validateRule( nextRule, fieldData )

                                                    when (filterOperator!!.connector)
                                                    {
                                                        Connector.AND-> {
                                                            validRule = (validRule && nextRuleValid)
                                                        }
                                                        Connector.OR-> {
                                                            validRule = (validRule || nextRuleValid)
                                                        }
                                                        Connector.NOT-> {
                                                            validRule = (validRule && !nextRuleValid)
                                                        }
                                                        else-> {
                                                            validRule = false
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    filterOperator = nextRule.filterOperator
                                }
                            }
                        }

                        if (!validRule)
                        {
                            validSample = false
                            break;
                        }
                    }

                    if (validSample)
                    {
                        sampleItem.enumerationEligibleForSampling = true
                        validSamples.add(sampleItem)
                    }
                }
            }

            when (studySampleType)
            {
                SampleType.NumberHouseholds ->
                {
                    sampleSize =  min(studySampleSize,validSamples.size)
                }
                SampleType.PercentHouseholds ->
                {
                    sampleSize = (studySampleSize.toDouble() / 100.0 * validSamples.size.toDouble()).roundToInt()
                }
                else -> {}
            }
        }

        currentStudy?.value?.let { study ->
            if (study.samplingMethod == SamplingMethod.Systematic)
            {
                val samplingInterval = validSamples.count().toDouble() / sampleSize

                if (sampleSize > 0 && sampleSize <= validSamples.count())
                {
                    val startValue = Random.nextDouble(0.0, samplingInterval)

                    var sampleIndex = 1

                    for (sampleNumber in 0 until sampleSize)
                    {
                        val samplePosition = startValue + sampleNumber * samplingInterval
                        val selectedIndex = ceil(samplePosition).toInt()

                        if (selectedIndex in 1..validSamples.size)
                        {
                            validSamples[selectedIndex - 1].sampleIndex = sampleIndex++
                            validSamples[selectedIndex - 1].samplingState = SamplingState.Sampled
                        }
                    }
                }
            }
            else
            {
                validSamples.shuffled()
                    .take(sampleSize )
                    .forEach { it.samplingState = SamplingState.Sampled }
            }
        }

        return sampleSize
    }

    fun drawSubsetSample( studySampleSize: Int, studySampleType: SampleType, isPrimarySample: Boolean = true ) : Int
    {
        var sampleSize = 0
        val validSamples : ArrayList<EnumerationItem> = ArrayList()

        currentStudy?.value?.let { study ->
            if (study.subsetRules.isEmpty() || study.subsetFilters.isEmpty())
            {
                return 0
            }

            for (sampleItem in _currentSampledItemsForSampling)
            {
                sampleItem.subsetSamplingState = SamplingState.NotSampled
                sampleItem.enumerationEligibleForSubsetSampling = false

                // find and remove items that are not valid
                if (sampleItem.enumerationState == EnumerationState.Enumerated)
                {
                    if (study.subsetFilters.isEmpty())
                    {
                        sampleItem.enumerationEligibleForSubsetSampling = true
                        validSamples.add(sampleItem)
                        continue
                    }

                    var validSample = true

                    for (filter in study.subsetFilters)
                    {
                        var validRule = false

                        filter.rule?.let { rule ->
                            DAO.fieldDAO.getField( rule.fieldUuid )?.let { field ->
                                for (fieldData in sampleItem.fieldDataList) {
                                    DAO.fieldDAO.getField( fieldData.fieldUuid )?.let { f ->
                                        if (field.name.equals( f.name )) {
                                            validRule = validateRule( rule, fieldData )
                                        }
                                    }
                                    if (validRule)
                                    {
                                        break
                                    }
                                }
                            }

                            var filterOperator = rule.filterOperator

                            while (filterOperator != null)
                            {
                                filterOperator.rule?.let { nextRule ->
                                    DAO.fieldDAO.getField( nextRule.fieldUuid )?.let { nextField ->
                                        for (fieldData in sampleItem.fieldDataList)
                                        {
                                            DAO.fieldDAO.getField( fieldData.fieldUuid )?.let { f ->
                                                if (nextField.name.equals( f.name ))
                                                {
                                                    val nextRuleValid = validateRule( nextRule, fieldData )

                                                    when (filterOperator!!.connector)
                                                    {
                                                        Connector.AND-> {
                                                            validRule = (validRule && nextRuleValid)
                                                        }
                                                        Connector.OR-> {
                                                            validRule = (validRule || nextRuleValid)
                                                        }
                                                        Connector.NOT-> {
                                                            validRule = (validRule && !nextRuleValid)
                                                        }
                                                        else-> {
                                                            validRule = false
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    filterOperator = nextRule.filterOperator
                                }
                            }
                        }

                        if (!validRule)
                        {
                            validSample = false
                            break;
                        }
                    }

                    if (validSample)
                    {
                        sampleItem.enumerationEligibleForSubsetSampling = true
                        validSamples.add(sampleItem)
                    }
                }
            }

            when (studySampleType)
            {
                SampleType.NumberHouseholds ->
                {
                    sampleSize =  min(studySampleSize,validSamples.size)
                }
                SampleType.PercentHouseholds ->
                {
                    sampleSize = (studySampleSize.toDouble() / 100.0 * validSamples.size.toDouble()).roundToInt()
                }
                else -> {}
            }

            validSamples.shuffled()
                .take(sampleSize )
                .forEach { it.samplingState = SamplingState.Sampled }
        }

        return sampleSize
    }

    fun performSystematicSampling()
    {
        currentEnumArea?.value?.let { enumArea ->

            _currentSampledItemsForSampling.clear()

            for (enumerationTeam in enumArea.enumerationTeams)
            {
                val locations = ArrayList<Location>()

                for (locationUuid in enumerationTeam.locationUuids)
                {
                    enumArea.locations.find { it.uuid == locationUuid } ?.let { location ->
                        locations.add( location )
                    }
                }

                val enumerationItems = ArrayList<EnumerationItem>()

                for (location in locations)
                {
                    if (!location.isLandmark && location.enumerationItems.isNotEmpty())
                    {
                        for (enumerationItem in location.enumerationItems)
                        {
                            if(enumerationItem.reviewStatus != ReviewStatus.Exclude)
                            {
                                enumerationItems.add( enumerationItem )
                            }
                        }
                    }
                }

                enumerationItems.sortBy { it.enumerationDate }

                _currentSampledItemsForSampling.addAll(enumerationItems )
            }

            currentStudy?.value?.let { study ->
                var numSamples = study.sampleSize

                numSamples = drawSample(numSamples, study.sampleType )

                val numSubsetSamples = drawSubsetSample(study.subsetSampleSize, study.subsetSampleType )

                if (numSamples + numSubsetSamples > 0)
                {
                    _sampleState.value = SampleState.SampleGenerated
                }
                else
                {
                    _sampleState.value = SampleState.NoEligibleSamples
                }
            }
        }
    }

    fun performClusterSampling()
    {
        currentEnumArea?.value?.let { enumArea ->

            _currentSampledItemsForSampling.clear()

            for (location in enumArea.locations)
            {
                if (!location.isLandmark && location.enumerationItems.isNotEmpty())
                {
                    for (sampledItem in location.enumerationItems)
                    {
                        if(sampledItem.reviewStatus != ReviewStatus.Exclude && !_currentSampledItemsForSampling.contains(sampledItem))
                        {
                            _currentSampledItemsForSampling.add(sampledItem)
                        }
                    }
                }
            }

            currentStudy?.value?.let { study ->
                var numSamples = study.sampleSize + study.maxReplacements

                numSamples = drawSample( numSamples, study.sampleType )

                val numSubsetSamples = drawSubsetSample( study.subsetSampleSize, study.subsetSampleType )

                if (numSamples + numSubsetSamples > 0)
                {
                    _sampleState.value = SampleState.SampleGenerated
                }
                else
                {
                    _sampleState.value = SampleState.NoEligibleSamples
                }
            }
        }
    }

    fun performStrataSampling()
    {
        currentEnumArea?.value?.let { enumArea ->

            _currentSampledItemsForSampling.clear()

            for (location in enumArea.locations)
            {
                if (!location.isLandmark && location.enumerationItems.isNotEmpty())
                {
                    for (sampledItem in location.enumerationItems)
                    {
                        if(sampledItem.reviewStatus != ReviewStatus.Exclude && !_currentSampledItemsForSampling.contains(sampledItem))
                        {
                            _currentSampledItemsForSampling.add(sampledItem)
                        }
                    }
                }
            }

            val strata = DAO.strataDAO.getStrata( enumArea.strataUuid )

            if (strata == null)
            {
                _sampleState.value = SampleState.NoEligibleSamples
            }
            else
            {
                currentStudy?.value?.let { study ->
                    val numSamples = drawSample(strata.sampleSize, strata.sampleType )
                    val numSubsetSamples = drawSubsetSample( study.subsetSampleSize, study.subsetSampleType )

                    if (numSamples + numSubsetSamples > 0)
                    {
                        _sampleState.value = SampleState.SampleGenerated
                    }
                    else
                    {
                        _sampleState.value = SampleState.NoEligibleSamples
                    }
                }
            }
        }
    }
}