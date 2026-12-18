package com.tsv3.mobile.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.databinding.FragmentTicketsListBinding
import com.tsv3.mobile.data.network.UnauthorizedException
import com.tsv3.mobile.data.network.dto.TicketItem
import com.tsv3.mobile.data.network.dto.TicketStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TicketsListFragment : Fragment() {
    private var _binding: FragmentTicketsListBinding? = null
    private val binding get() = _binding!!
    private var searchJob: Job? = null
    private var activeStatus = ""
    private val items = mutableListOf<TicketItem>()
    private val adapter = TicketAdapter(items) { openDetails(it) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?) =
        FragmentTicketsListBinding.inflate(inflater, container, false).root.also {
            _binding = FragmentTicketsListBinding.bind(it)
        }

    override fun onViewCreated(view: View, state: Bundle?) {
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        buildFilterChips()

        binding.refresh.setColorSchemeColors(
            ContextCompat.getColor(requireContext(), R.color.accent)
        )
        binding.refresh.setOnRefreshListener { triggerLoad() }

        val host = requireActivity() as MainActivity
        host.query.observe(viewLifecycleOwner) { triggerLoad() }
        host.statusFilter.observe(viewLifecycleOwner) { status ->
            activeStatus = status
            for (i in 0 until binding.filterChips.childCount) {
                val chip = binding.filterChips.getChildAt(i) as Chip
                chip.isChecked = chip.tag == status
            }
            triggerLoad()
        }
        host.refreshTick.observe(viewLifecycleOwner) { triggerLoad() }
        triggerLoad()
    }

    private fun buildFilterChips() {
        val values = listOf("" to R.string.filter_all) + TicketStatus.ALL.map { it to 0 }
        values.forEachIndexed { index, (status, labelRes) ->
            val chip = Chip(requireContext()).apply {
                text = if (labelRes != 0) getString(labelRes) else status
                tag = status
                isCheckable = true
                isChecked = index == 0
                setChipBackgroundColorResource(R.color.bg_panel_soft)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text))
                setOnCheckedChangeListener { _, checked ->
                    if (checked) (requireActivity() as MainActivity).statusFilter.value = status
                }
            }
            binding.filterChips.addView(
                chip,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { if (index > 0) marginStart = 8 }
            )
        }
    }

    private fun triggerLoad() {
        val q = (requireActivity() as MainActivity).query.value.orEmpty()
        searchJob?.cancel()
        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(if (q.length >= 2) 300L else 60L)
            load(q)
        }
    }

    private suspend fun load(query: String) {
        if (query.length < 2) {
            items.clear()
            adapter.notifyDataSetChanged()
            binding.empty.visibility = View.VISIBLE
            binding.refresh.isRefreshing = false
            return
        }
        binding.progress.visibility = View.VISIBLE
        try {
            val repo = (requireActivity().application as App).tickets
            val found = repo.search(query)
            items.clear()
            items.addAll(found.filter { activeStatus.isEmpty() || it.status == activeStatus })
            binding.empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            adapter.notifyDataSetChanged()
        } catch (e: Exception) {
            binding.empty.visibility = View.VISIBLE
            if (e is UnauthorizedException) (requireActivity() as MainActivity).handleError(e)
            else binding.empty.text = e.message ?: getString(R.string.error_generic)
        } finally {
            binding.progress.visibility = View.GONE
            binding.refresh.isRefreshing = false
        }
    }

    private fun openDetails(item: TicketItem) {
        TicketDetailsDialog.newInstance(
            number = item.number, status = item.status, address = item.address,
            category = item.category, createdAt = item.createdAt
        ).show(childFragmentManager, "ticket_details")
    }

    override fun onDestroyView() {
        searchJob?.cancel()
        _binding = null
        super.onDestroyView()
    }

    private class TicketAdapter(
        private val data: List<TicketItem>,
        private val onClick: (TicketItem) -> Unit
    ) : RecyclerView.Adapter<TicketAdapter.Holder>() {

        class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val number: TextView = view.findViewById(R.id.number)
            val address: TextView = view.findViewById(R.id.address)
            val status: TextView = view.findViewById(R.id.status)
            val category: TextView = view.findViewById(R.id.category)
            val createdAt: TextView = view.findViewById(R.id.createdAt)
        }

        override fun onCreateViewHolder(parent: ViewGroup, type: Int): Holder =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_ticket, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = data[position]
            holder.number.text = item.number.ifBlank { "Заявка" }
            holder.address.text = item.address.ifBlank { "Адрес не указан" }
            holder.status.text = item.status
            holder.category.text = item.category.ifBlank { "Без категории" }
            holder.createdAt.text = item.createdAt
            holder.status.setBackgroundResource(
                when (TicketStatus.tone(item.status)) {
                    "new" -> R.drawable.bg_status_new
                    "work" -> R.drawable.bg_status_work
                    "done" -> R.drawable.bg_status_done
                    "overdue" -> R.drawable.bg_status_overdue
                    else -> R.drawable.bg_badge
                }
            )
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = data.size
    }
}
