package com.tsv3.mobile.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.databinding.FragmentTicketsMapBinding
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker

class TicketsMapFragment : Fragment() {
    private var _binding: FragmentTicketsMapBinding? = null
    private val binding get() = _binding!!
    private val markers = mutableListOf<Marker>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?) =
        FragmentTicketsMapBinding.inflate(inflater, container, false).root.also {
            _binding = FragmentTicketsMapBinding.bind(it)
        }

    override fun onViewCreated(view: View, state: Bundle?) {
        val map = binding.map
        map.setMultiTouchControls(true)
        map.controller.setZoom(12.0)
        map.controller.setCenter(GeoPoint(50.2839, 57.167))

        viewLifecycleOwner.lifecycleScope.launch {
            binding.progress.visibility = View.VISIBLE
            val box = map.boundingBox
            runCatching {
                (requireActivity().application as App).tickets.points(
                    west = box.lonWest, south = box.latSouth,
                    east = box.lonEast, north = box.latNorth, zoom = 12
                )
            }.onSuccess { points -> points.forEach { point -> addMarker(point.lat, point.lon, point.number) } }
            binding.progress.visibility = View.GONE
        }
    }

    private fun addMarker(lat: Double, lon: Double, title: String) {
        val marker = Marker(binding.map).apply {
            position = GeoPoint(lat, lon)
            this.title = title
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }
        binding.map.overlays.add(marker)
        markers.add(marker)
        binding.map.invalidate()
    }

    override fun onDestroyView() {
        binding.map.overlays.removeAll(markers)
        markers.clear()
        _binding = null
        super.onDestroyView()
    }
}
