package com.tsv3.mobile.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.databinding.FragmentTicketsListBinding
import com.tsv3.mobile.data.network.dto.TicketItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TicketsListFragment : Fragment() {
    private var _binding: FragmentTicketsListBinding? = null
    private val binding get() = _binding!!
    private var searchJob: Job? = null
    private val items = mutableListOf<TicketItem>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?) =
        FragmentTicketsListBinding.inflate(inflater, container, false).root.also {
            _binding = FragmentTicketsListBinding.bind(it)
        }

    override fun onViewCreated(view: View, state: Bundle?) {
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = TicketAdapter(items)
        (activity as MainActivity).query.observe(viewLifecycleOwner) { q ->
            searchJob?.cancel()
            searchJob = viewLifecycleOwner.lifecycleScope.launch {
                delay(300)
                load(q)
            }
        }
    }

    private suspend fun load(query: String) {
        if (query.length < 2) {
            items.clear()
            binding.recycler.adapter?.notifyDataSetChanged()
            binding.empty.visibility = View.VISIBLE
            return
        }
        binding.progress.visibility = View.VISIBLE
        runCatching { (requireActivity().application as App).tickets.search(query) }
            .onSuccess { result ->
                items.clear(); items.addAll(result)
                binding.empty.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
            }
            .onFailure { binding.empty.visibility = View.VISIBLE }
        binding.recycler.adapter?.notifyDataSetChanged()
        binding.progress.visibility = View.GONE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private class TicketAdapter(private val data: List<TicketItem>) :
        RecyclerView.Adapter<TicketAdapter.Holder>() {
        class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val number: TextView = view.findViewById(R.id.number)
            val address: TextView = view.findViewById(R.id.address)
            val status: TextView = view.findViewById(R.id.status)
            val category: TextView = view.findViewById(R.id.category)
        }

        override fun onCreateViewHolder(parent: ViewGroup, type: Int): Holder =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_ticket, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = data[position]
            holder.number.text = item.number
            holder.address.text = item.address.ifBlank { "Адрес не указан" }
            holder.status.text = item.status
            holder.category.text = item.category
        }

        override fun getItemCount() = data.size
    }
}
