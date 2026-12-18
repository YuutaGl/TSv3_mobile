package com.tsv3.mobile.ui.main

import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.databinding.FragmentTicketsMapBinding
import com.tsv3.mobile.data.network.UnauthorizedException
import com.tsv3.mobile.data.network.dto.MapPoint
import com.tsv3.mobile.data.network.dto.TicketStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class TicketsMapFragment : Fragment() {
    private var _binding: FragmentTicketsMapBinding? = null
    private val binding get() = _binding!!
    private val markers = mutableListOf<Marker>()
    private var loadJob: Job? = null
    private var locationOverlay: MyLocationNewOverlay? = null
    private var lastBox: BoundingBox? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?) =
        FragmentTicketsMapBinding.inflate(inflater, container, false).root.also {
            _binding = FragmentTicketsMapBinding.bind(it)
        }

    override fun onViewCreated(view: View, state: Bundle?) {
        val map = binding.map
        map.setMultiTouchControls(true)
        map.controller.setZoom(DEFAULT_ZOOM)
        map.controller.setCenter(GeoPoint(DEFAULT_LAT, DEFAULT_LON))

        locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(requireContext()), map)
            .apply { enableMyLocation(); enableFollowLocation() }
        map.overlays.add(locationOverlay)

        map.addMapListener(object : org.osmdroid.events.MapListener {
            override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                scheduleLoad()
                return false
            }
            override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                scheduleLoad()
                return false
            }
        })

        binding.reloadMap.setOnClickListener { loadPoints(force = true) }
        binding.myLocation.setOnClickListener { goToMyLocation() }

        val host = requireActivity() as MainActivity
        host.query.observe(viewLifecycleOwner) { scheduleLoad() }
        host.statusFilter.observe(viewLifecycleOwner) { scheduleLoad() }
        host.refreshTick.observe(viewLifecycleOwner) { loadPoints(force = true) }
        loadPoints(force = true)
    }

    /** Движение карты дёргает запрос только после паузы — не шлём SQL на каждый кадр. */
    private fun scheduleLoad() {
        loadJob?.cancel()
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(SETTLE_DELAY_MS)
            loadPoints(force = false)
        }
    }

    private fun loadPoints(force: Boolean) {
        loadJob?.cancel()
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            val box = binding.map.boundingBox ?: return@launch
            if (!force && lastBox != null && boxesClose(lastBox!!, box)) return@launch
            lastBox = box
            binding.progress.visibility = View.VISIBLE
            binding.pointsCount.setText(R.string.map_loading)
            try {
                val host = requireActivity() as MainActivity
                val response = (requireActivity().application as App).tickets.points(
                    west = box.lonWest, south = box.latSouth,
                    east = box.lonEast, north = box.latNorth,
                    zoom = binding.map.zoomLevelDouble.toInt(),
                    status = host.statusFilter.value?.takeIf { it.isNotBlank() },
                    query = host.query.value?.takeIf { it.length >= 2 }
                )
                renderMarkers(response.points)
                binding.pointsCount.text = if (response.truncated) {
                    getString(R.string.map_truncated, response.points.size, response.totalInView)
                } else {
                    getString(R.string.map_points, response.points.size)
                }
            } catch (e: Exception) {
                binding.pointsCount.text = e.message ?: getString(R.string.error_generic)
                if (e is UnauthorizedException) (requireActivity() as MainActivity).handleError(e)
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun renderMarkers(points: List<MapPoint>) {
        val map = binding.map
        map.overlays.removeAll(markers)
        markers.clear()
        points.forEach { point ->
            val marker = Marker(map).apply {
                position = GeoPoint(point.lat, point.lon)
                title = point.number
                snippet = point.address
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = ContextCompat.getDrawable(
                    requireContext(), when (TicketStatus.tone(point.status)) {
                        "new" -> R.drawable.pin_new
                        "work" -> R.drawable.pin_work
                        "done" -> R.drawable.pin_done
                        "overdue" -> R.drawable.pin_overdue
                        else -> R.drawable.pin_other
                    }
                )
                setOnMarkerClickListener { _, _ ->
                    TicketDetailsDialog.newInstance(
                        number = point.number, status = point.status, address = point.address,
                        category = point.category, createdAt = point.createdAt,
                        description = point.description
                    ).show(childFragmentManager, "map_ticket_details")
                    true
                }
            }
            map.overlays.add(marker)
            markers.add(marker)
        }
        map.invalidate()
    }

    private fun goToMyLocation() {
        val overlay = locationOverlay ?: return
        val location: Location? = overlay.lastFix
        if (location == null) {
            Toast.makeText(requireContext(), R.string.location_denied, Toast.LENGTH_SHORT).show()
            return
        }
        binding.map.controller.animateTo(GeoPoint(location.latitude, location.longitude), ZOOM_MY_LOCATION, 600L)
    }

    private fun boxesClose(a: BoundingBox, b: BoundingBox): Boolean {
        val eps = 0.0005
        return Math.abs(a.latNorth - b.latNorth) < eps && Math.abs(a.latSouth - b.latSouth) < eps &&
                Math.abs(a.lonWest - b.lonWest) < eps && Math.abs(a.lonEast - b.lonEast) < eps
    }

    override fun onDestroyView() {
        loadJob?.cancel()
        binding.map.overlays.removeAll(markers)
        markers.clear()
        locationOverlay?.disableMyLocation()
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val DEFAULT_LAT = 50.2839
        const val DEFAULT_LON = 57.1670
        const val DEFAULT_ZOOM = 12.0
        const val ZOOM_MY_LOCATION = 16.0
        const val SETTLE_DELAY_MS = 550L
    }
}
