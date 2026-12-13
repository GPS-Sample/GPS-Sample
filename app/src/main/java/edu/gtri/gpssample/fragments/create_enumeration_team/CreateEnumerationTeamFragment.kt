/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.fragments.create_enumeration_team

import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.mapbox.geojson.Point
import com.mapbox.maps.Style
import edu.gtri.gpssample.R
import edu.gtri.gpssample.application.MainApplication
import edu.gtri.gpssample.constants.FragmentNumber
import edu.gtri.gpssample.constants.Keys
import edu.gtri.gpssample.database.DAO
import edu.gtri.gpssample.database.models.*
import edu.gtri.gpssample.databinding.FragmentCreateEnumerationTeamBinding
import edu.gtri.gpssample.managers.MapManager
import edu.gtri.gpssample.managers.TileServer
import edu.gtri.gpssample.utils.GeoUtils
import edu.gtri.gpssample.viewmodels.ConfigurationViewModel
import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.GeometryFactory
import java.util.*

class CreateEnumerationTeamFragment : Fragment(), OnTouchListener
{
    private lateinit var study: Study
    private lateinit var mapView: View
    private lateinit var config: Config
    private lateinit var enumArea: EnumArea
    private lateinit var defaultColorList : ColorStateList
    private lateinit var sharedViewModel : ConfigurationViewModel
    private var _binding: FragmentCreateEnumerationTeamBinding? = null
    private val binding get() = _binding!!
    private var fingerPolyline: Any? = null
    private val locationUuids = ArrayList<String>()
    private val polyLinePoints = ArrayList<Point>()
    private var intersectionPolygon: Any? = null
    var tempPolygon: Any? = null

    enum class TapType {
        None,
        DrawBoundary,
        TapBoundary,
    }

    private var currentTapType = TapType.None

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)

        val vm : ConfigurationViewModel by activityViewModels()
        sharedViewModel = vm

        setHasOptionsMenu(true)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle? ): View?
    {
        _binding = FragmentCreateEnumerationTeamBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?)
    {
        super.onViewCreated(view, savedInstanceState)

        sharedViewModel.currentConfiguration?.value?.let { _config ->
            config = _config
        }

        sharedViewModel.createStudyModel.currentStudy?.value?.let {_study ->
            study = _study
        }

        sharedViewModel.enumAreaViewModel.currentEnumArea?.value?.let { _enumArea ->
            enumArea = _enumArea
        }

        if (enumArea.mbTilesPath.isNotEmpty())
        {
            TileServer.startServer( enumArea.mbTilesPath )
        }

        MapManager.instance().selectMap( requireActivity(), config, binding.osmMapView, binding.mapboxMapView, binding.northUpImageView, enumArea ) { mapView ->
            this.mapView = mapView

            binding.osmLabel.visibility = if (mapView is org.osmdroid.views.MapView) View.VISIBLE else View.GONE

            MapManager.instance().centerMap( enumArea, mapView )

            refreshMap()
        }

        binding.mapOverlayView.visibility = View.GONE

        binding.drawPolygonButton.backgroundTintList?.let {
            defaultColorList = it
        }

        binding.drawPolygonButton.setOnClickListener {
            if (currentTapType != TapType.None)
            {
                currentTapType = TapType.None
                binding.mapOverlayView.visibility = View.GONE
                binding.drawPolygonButton.setBackgroundTintList(defaultColorList);
                binding.tapPolygonButton.setBackgroundTintList(defaultColorList);

                refreshMap()
            }
            else
            {
                refreshMap()

                intersectionPolygon?.let {
                    MapManager.instance().removePolygon( mapView, it )
                    intersectionPolygon = null
                }

                polyLinePoints.clear()
                currentTapType = TapType.DrawBoundary
                binding.mapOverlayView.visibility = View.VISIBLE
                binding.drawPolygonButton.setBackgroundTintList( ColorStateList.valueOf(resources.getColor(android.R.color.holo_red_light)));

                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.draw_boundary), Toast.LENGTH_SHORT).show()
            }
        }

        binding.tapPolygonButton.setOnClickListener {
            if (currentTapType == TapType.TapBoundary)
            {
                currentTapType = TapType.None
                binding.mapOverlayView.visibility = View.GONE
                binding.tapPolygonButton.setBackgroundTintList(defaultColorList);
            }
            else if (currentTapType != TapType.None)
            {
                currentTapType = TapType.None
                binding.mapOverlayView.visibility = View.GONE
                binding.drawPolygonButton.setBackgroundTintList(defaultColorList);
                binding.tapPolygonButton.setBackgroundTintList(defaultColorList);

                refreshMap()
            }
            else
            {
                intersectionPolygon?.let {
                    MapManager.instance().removePolygon( mapView, it )
                    polyLinePoints.clear()
                    intersectionPolygon = null
                    refreshMap()
                }

                currentTapType = TapType.TapBoundary
                binding.mapOverlayView.visibility = View.VISIBLE
                binding.tapPolygonButton.setBackgroundTintList( ColorStateList.valueOf(resources.getColor(android.R.color.holo_red_light)));

                if (polyLinePoints.isEmpty())
                {
                    Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.tap_boundary), Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.savePolygonButton.setOnClickListener {
            tempPolygon?.let {
                val points = ArrayList<com.mapbox.geojson.Point>()
                points.addAll(polyLinePoints )
                points.add( points.first())

                if (GeoUtils.isValidPolygon( points ))
                {
                    MapManager.instance().removePolygon( mapView, it )
                    tempPolygon = null
                    refreshMap()
                    polyLinePoints.add( polyLinePoints.first())
                    createIntersectionPolygon()
                    polyLinePoints.clear()
                }
                else
                {
                    Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.invalid_polygon), Toast.LENGTH_SHORT).show()
                }
            }

        }

        binding.deleteButton.setOnClickListener {
            tempPolygon?.let {
                MapManager.instance().removePolygon( mapView, it )
                tempPolygon = null
            }

            binding.deleteButton.visibility = View.GONE
            binding.savePolygonButton.visibility = View.GONE
            polyLinePoints.clear()
            refreshMap()
        }

        binding.cancelButton.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.saveButton.setOnClickListener {
            if (tempPolygon != null)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.delete_polygon), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (binding.teamNameEditText.text.toString().length == 0)
            {
                Toast.makeText(requireActivity().applicationContext, resources.getString(R.string.team_name_message), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.saveButton.isEnabled = false
            binding.cancelButton.isEnabled = false
            binding.busyView.visibility = View.VISIBLE

            Thread {
                val polygonPoints = ArrayList<LatLon>()

                var creationDate = Date().time

                if (intersectionPolygon is MapManager.MapboxPolygon)
                {
                    val mapboxPolygon = intersectionPolygon as MapManager.MapboxPolygon
                    mapboxPolygon.polygonAnnotation?.points?.map { points ->
                        points.map { point ->
                            polygonPoints.add( LatLon( creationDate++, point.latitude(), point.longitude()))
                        }
                    }
                }
                else if (intersectionPolygon is org.osmdroid.views.overlay.Polygon)
                {
                    val osmPolygon = intersectionPolygon as org.osmdroid.views.overlay.Polygon
                    osmPolygon.points.map { point ->
                        polygonPoints.add( LatLon( creationDate++, point.latitude, point.longitude ))
                    }
                }

                if (polygonPoints.isEmpty())
                {
                    enumArea.vertices.map {
                        polygonPoints.add( LatLon( creationDate++, it.latitude, it.longitude ))
                    }
                }

                val enumerationTeam = EnumerationTeam( enumArea.uuid, binding.teamNameEditText.text.toString(), polygonPoints, locationUuids )

                DAO.enumerationTeamDAO.createOrUpdateEnumerationTeam( enumerationTeam, enumerationTeam.version )
                enumArea.enumerationTeams.add(enumerationTeam)
                requireActivity().runOnUiThread {
                    findNavController().popBackStack()
                }
            }.start()
        }

        binding.mapOverlayView.setOnTouchListener(this)
    }

    override fun onResume()
    {
        super.onResume()

        (requireActivity().application as? MainApplication)?.currentFragment = FragmentNumber.CreateEnumerationTeamFragment.value.toString() + ": " + this.javaClass.simpleName
    }

    fun refreshMap()
    {
        MapManager.instance().clearMap( mapView )

        val points = java.util.ArrayList<Point>()
        val pointList = java.util.ArrayList<java.util.ArrayList<Point>>()

        enumArea.vertices.map {
            points.add( com.mapbox.geojson.Point.fromLngLat(it.longitude, it.latitude ) )
        }

        if (points.last() != points.first())
        {
            points.add( points.first())
        }

        pointList.add( points )

        if (pointList.isNotEmpty())
        {
            MapManager.instance().createPolygon( mapView, pointList,Color.BLACK, 0x30)

            for (enumerationTeam in enumArea.enumerationTeams)
            {
                val pts = java.util.ArrayList<Point>()
                val ptList = java.util.ArrayList<java.util.ArrayList<Point>>()

                enumerationTeam.polygon.map {
                    pts.add( com.mapbox.geojson.Point.fromLngLat(it.longitude, it.latitude ) )
                }

                ptList.add( pts )

                if (ptList.isNotEmpty() && ptList[0].isNotEmpty())
                {
                    MapManager.instance().createPolygon( mapView, ptList, Color.BLACK, 0x30, Color.RED, enumerationTeam.name )
                }
            }

            val markerProperties = ArrayList<MapManager.MarkerProperty>()

            for (location in enumArea.locations)
            {
                if (!location.isLandmark)
                {
                    if (!locationBelongsToTeam( location ))
                    {
                        val point = com.mapbox.geojson.Point.fromLngLat(location.longitude, location.latitude )
                        markerProperties.add( MapManager.MarkerProperty( location, R.drawable.home_black, "" ))
                    }
                }
            }

            if (markerProperties.isNotEmpty())
            {
                MapManager.instance().loadMarkers( requireActivity(), mapView, markerProperties, null )
            }
        }
    }

    fun locationBelongsToTeam( location: Location ) : Boolean
    {
        for (team in enumArea.enumerationTeams)
        {
            for (locationUuid in team.locationUuids)
            {
                if (location.uuid == locationUuid)
                {
                    return true
                }
            }
        }

        return false
    }

    fun createTempPolygon( points: ArrayList<Point> ) : Any?
    {
        tempPolygon?.let {
            MapManager.instance().removePolygon( mapView,it )
            tempPolygon = null
        }

        val pointList = ArrayList<ArrayList<com.mapbox.geojson.Point>>()

        pointList.add( points )

        return MapManager.instance().createPolygon( mapView, pointList, Color.BLACK, 0, Color.BLACK )
    }

    override fun onTouch(p0: View?, p1: MotionEvent?): Boolean
    {
        try
        {
            p1?.let { p1 ->

                val point = MapManager.instance().getLocationFromPixelPoint( mapView, p1 )

                if (currentTapType == TapType.TapBoundary)
                {
                    if (p1.action == MotionEvent.ACTION_UP)
                    {
                        currentTapType = TapType.None
                        binding.mapOverlayView.visibility = View.GONE
                        binding.deleteButton.visibility = View.VISIBLE
                        binding.tapPolygonButton.setBackgroundTintList(defaultColorList);

                        if (polyLinePoints.count() < 2)
                        {
                            polyLinePoints.add( point )
                            MapManager.instance().createMarker(requireActivity(), mapView, point, R.drawable.location_blue, "" )
                        }
                        else
                        {
                            binding.savePolygonButton.visibility = View.VISIBLE

                            val points = ArrayList<com.mapbox.geojson.Point>()
                            points.addAll(polyLinePoints )
                            points.add( point )
                            points.add( points.first())

                            tempPolygon = createTempPolygon( points )

                            MapManager.instance().createMarker(requireActivity(), mapView, point, R.drawable.location_blue, "" )

                            polyLinePoints.add( point )
                        }

                        p0?.performClick()
                    }
                }
                else if (currentTapType == TapType.DrawBoundary)
                {
                    if (p1.action == MotionEvent.ACTION_UP)
                    {
                        currentTapType = TapType.None
                        binding.mapOverlayView.visibility = View.GONE
                        binding.drawPolygonButton.setBackgroundTintList(defaultColorList);

                        fingerPolyline?.let {
                            MapManager.instance().removePolyline( mapView, it )
                            fingerPolyline = null
                        }

                        createIntersectionPolygon()
                    }
                    else if (p1.action == MotionEvent.ACTION_MOVE)
                    {
                        polyLinePoints.add( point )

                        if (fingerPolyline == null)
                        {
                            fingerPolyline = MapManager.instance().createPolyline( mapView, polyLinePoints, Color.rgb( 0xee, 0x4e,0x8b) )
                        }
                        else
                        {
                            MapManager.instance().updatePolyline( mapView, fingerPolyline!!, point )
                        }
                    }
                }
            }
        }
        catch( ex: Exception )
        {
            Log.d( "xxx", ex.stackTraceToString())
        }

        return true
    }

    fun createIntersectionPolygon()
    {
        val points1 = GeoUtils.ArrayListOfLatLonToArrayListOfCoordinate( enumArea.vertices )

        // close the polygon, if necessary
        if (!points1.first().equals(points1.last()))
        {
            points1.add( points1[0])
        }

        // create a copy of the newly drawn polyline
        val polyList = ArrayList<Point>( polyLinePoints )

        // close the polygon
        polyList.add( polyLinePoints[0])

        val points2 = GeoUtils.ArrayListOfPointToArrayListOfCoordinate( polyList )

        // compute the intersection of the EA (points1) & the newly drawn polygon (points2)
        val geometryFactory = GeometryFactory()
        val enumAreaPolygon = geometryFactory.createPolygon(points1.toTypedArray())
        val selectionPolygon = geometryFactory.createPolygon(points2.toTypedArray())

        try {
            enumAreaPolygon.intersection( selectionPolygon )?.let { intersectedPolygon ->
                if (!intersectedPolygon.isEmpty())
                {
                    var finalSelectedPolygon = intersectedPolygon.copy()

                    // subtract any existing teams from the selection
                    for (enumTeam in enumArea.enumerationTeams)
                    {
                        val points = GeoUtils.ArrayListOfLatLonToArrayListOfCoordinate( enumTeam.polygon )

                        GeoUtils.createValidPolygon(points.toTypedArray())?.let { teamPolygon ->
                            // compute the intersection of the selected polygon with the existing team polygon
                            finalSelectedPolygon.intersection(teamPolygon)?.let { intersection ->
                                if (!intersection.isEmpty())
                                {
                                    // subtract the intersected polygon from the selectionPolygon
                                    finalSelectedPolygon.difference( intersection )?.let { remainder ->
                                        GeoUtils.createValidPolygon( remainder )?.let { validPolygon ->
                                            finalSelectedPolygon = validPolygon
                                        } ?: {
                                            throw Exception("Polygon difference failed" )
                                        }
                                    }
                                }
                            }
                        } ?: {
                            throw Exception( "Create valid team polygon failed" )
                        }
                    }

                    finalSelectedPolygon.boundary?.coordinates?.let { coordinates ->
                        val vertices = GeoUtils.ArrayListOfCoordinateToArrayListOfPoint( coordinates )

                        val pointList = java.util.ArrayList<java.util.ArrayList<Point>>()
                        pointList.add( vertices )

                        intersectionPolygon = MapManager.instance().createPolygon( mapView, pointList,Color.BLACK, 0x30 )

                        locationUuids.clear()

                        for (location in enumArea.locations)
                        {
                            if (!location.isLandmark)
                            {
                                val geometry3 = geometryFactory.createPoint( Coordinate( location.longitude, location.latitude))
                                if (finalSelectedPolygon.contains(geometry3))
                                {
                                    if (!locationBelongsToTeam( location ))
                                    {
                                        locationUuids.add( location.uuid )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        catch( ex: Exception )
        {
            Log.d( "xxx", ex.stackTraceToString())
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.menu_map_style_min, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean
    {
        when (item.itemId)
        {
            R.id.mapbox_streets ->
            {
                val sharedPreferences: SharedPreferences = requireActivity().getSharedPreferences("default", 0)
                val editor = sharedPreferences.edit()
                editor.putString( Keys.kMapStyle.value, Style.MAPBOX_STREETS )
                editor.commit()

                MapManager.instance().selectMap( requireActivity(), config, binding.osmMapView, binding.mapboxMapView, binding.northUpImageView, enumArea ) { mapView ->
                    refreshMap()
                }
            }

            R.id.satellite_streets ->
            {
                val sharedPreferences: SharedPreferences = requireActivity().getSharedPreferences("default", 0)
                val editor = sharedPreferences.edit()
                editor.putString( Keys.kMapStyle.value, Style.SATELLITE_STREETS )
                editor.commit()

                MapManager.instance().selectMap( requireActivity(), config, binding.osmMapView, binding.mapboxMapView, binding.northUpImageView, enumArea ) { mapView ->
                    refreshMap()
                }
            }
        }

        return super.onOptionsItemSelected(item)
    }

    override fun onDestroyView()
    {
        _binding = null

        super.onDestroyView()
    }
}
