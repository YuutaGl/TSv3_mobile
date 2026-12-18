package com.tsv3.mobile.ui.main

import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import com.tsv3.mobile.R
import com.tsv3.mobile.data.network.dto.Catalogs
import com.tsv3.mobile.data.repository.TicketFilters

/** Панель фильтров, общая для вкладок. Возвращает пустые строки вместо мусора. */
class FilterPanel(private val root: View) {
    private val query: EditText = root.findViewById(R.id.filterQuery)
    private val category: Spinner = root.findViewById(R.id.filterCategory)
    private val status: Spinner = root.findViewById(R.id.filterStatus)
    private val from: EditText = root.findViewById(R.id.filterFrom)
    private val to: EditText = root.findViewById(R.id.filterTo)

    fun setup(catalogs: Catalogs, current: TicketFilters, onApply: (TicketFilters) -> Unit) {
        val cats = listOf(root.context.getString(R.string.all_categories)) + catalogs.categories
        val statuses = listOf(root.context.getString(R.string.filter_all)) + catalogs.statuses
        category.adapter = ArrayAdapter(root.context, android.R.layout.simple_spinner_dropdown_item, cats)
        status.adapter = ArrayAdapter(root.context, android.R.layout.simple_spinner_dropdown_item, statuses)
        query.setText(current.query)
        from.setText(current.dateFrom)
        to.setText(current.dateTo)
        category.setSelection(cats.indexOf(current.category).coerceAtLeast(0))
        status.setSelection(statuses.indexOf(current.status).coerceAtLeast(0))
        root.findViewById<View>(R.id.filterApply).setOnClickListener { onApply(read()) }
    }

    fun read(): TicketFilters = TicketFilters(
        category = category.selectedItem as? String ?: "",
        status = status.selectedItem as? String ?: "",
        dateFrom = from.text.toString().trim(),
        dateTo = to.text.toString().trim(),
        query = query.text.toString().trim()
    ).let {
        it.copy(
            category = if (it.category == root.context.getString(R.string.all_categories)) "" else it.category,
            status = if (it.status == root.context.getString(R.string.filter_all)) "" else it.status
        )
    }
}
