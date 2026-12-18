package com.tsv3.mobile.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.databinding.FragmentAnalyticsBinding
import com.tsv3.mobile.data.network.UnauthorizedException
import com.tsv3.mobile.data.network.dto.BarItem
import com.tsv3.mobile.data.network.dto.PercentBar
import com.tsv3.mobile.data.network.dto.TicketStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AnalyticsFragment : Fragment() {
    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!
    private var loadJob: Job? = null

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        FragmentAnalyticsBinding.inflate(inflater, c, false).root.also { _binding = FragmentAnalyticsBinding.bind(it) }

    override fun onViewCreated(view: View, state: Bundle?) {
        val host = requireActivity() as MainActivity
        viewLifecycleOwner.lifecycleScope.launch {
            val cat = runCatching { (requireActivity().application as App).tickets.catalogs() }
                .getOrElse { com.tsv3.mobile.data.network.dto.Catalogs(TicketStatus.ALL, TicketStatus.ALL) }
            FilterPanel(binding.filters.root).setup(cat, host.filters.value!!) { host.applyFilters(it) }
        }
        host.filters.observe(viewLifecycleOwner) { load() }
        host.refreshTick.observe(viewLifecycleOwner) { load() }
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            binding.progress.visibility = View.VISIBLE
            try {
                val f = (requireActivity() as MainActivity).filters.value!!
                val s = (requireActivity().application as App).tickets.analytics(f)
                binding.kpi.text = "Всего: ${s.total}   •   Новые: ${s.newCount}   •   В работе: ${s.inProgress}   •   " +
                        "Завершено: ${s.completed} (${s.completedPercent}%)   •   Просрочки: ${s.overdue}   •   " +
                        "Средний срок: ${s.avgDays ?: "—"} дн. (по ${s.avgBasis})"
                binding.sections.removeAllViews()
                addSection("Топ-5 категорий по количеству заявок", s.topCategories)
                addSection("Просроченные заявки по службам", s.overdueByService)
                addSection("Доля просроченных заявок по службам, %",
                    s.overduePercent.map { BarItem(it.service, it.overdue, it.percent) })
                addSection("Заявки по исполнителям", s.byAssignee)
                addSection("Заявки по месяцам", s.byMonth)
            } catch (e: Exception) {
                binding.kpi.text = e.message ?: getString(R.string.error_generic)
                if (e is UnauthorizedException) (requireActivity() as MainActivity).handleError(e)
            } finally { binding.progress.visibility = View.GONE }
        }
    }

    private fun addSection(title: String, bars: List<BarItem>) {
        val section = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_section, binding.sections, false)
        section.findViewById<TextView>(R.id.sectionTitle).text = title
        val container = section.findViewById<LinearLayout>(R.id.sectionBars)
        if (bars.isEmpty()) {
            val empty = TextView(requireContext()).apply {
                text = getString(R.string.no_data)
                setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.muted))
                textSize = 13f
            }
            container.addView(empty)
        }
        bars.take(20).forEach { bar ->
            val row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_bar, container, false)
            row.findViewById<TextView>(R.id.barLabel).text = bar.label
            row.findViewById<TextView>(R.id.barValue).text =
                if (bar.percent > 0 && title.contains("%")) "${bar.percent}%" else "${bar.count}"
            row.findViewById<ProgressBar>(R.id.barTrack).progress = bar.percent.toInt().coerceIn(0, 100)
            container.addView(row)
        }
        binding.sections.addView(section)
    }

    override fun onDestroyView() { loadJob?.cancel(); _binding = null; super.onDestroyView() }
}
