/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.constants

enum class Keys( val value: String ) {
    kRole("Role"),
    kSSID("SSID"),
    kPass("Pass"),
    kError("Error"),
    kPayload("Payload"),
    kRequest("Request"),
    kEditMode("EditMode"),
    kUserName("UserName"),
    kZoomLevel("ZoomLevel"),
    kIpAddress("IpAddress"),
    kWizardMode("WizardMode"),
    kMapStyle("MAPBOX_STREETS"),
    kIsSubsetRule("IsSubsetRule"),
    kIsOnBoarding("IsOnBoarding"),
    kTermsAccepted("TermsAccepted"),
    kDeveloperMode( "DeveloperMode"),
    kViewPreference("ViewPreference"),
    kCollectionMode("CollectionMode"),
    kReviewDuplicate("ReviewDuplicate"),
    kStartSubaddress( "StartSubaddress"),
    kIsMultiHousehold("IsMultiHousehold"),
    kGpsAccuracyIsGood("GpsAccuracyIsGood"),
    kGpsLocationIsGood("GpsLocationIsGood"),
    kCollectionEditMode("CollectionEditMode"),
    kLaunchSurveyRequest("LaunchSurveyRequest"),
    kReviewFenceViolation("ReviewFenceViolation"),
    kAdditionalInfoRequest("AdditionalInfoRequest"),
    kFragmentResultListener("FragmentResultListener")
}