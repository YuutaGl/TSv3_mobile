package com.tsv3.mobile.ui.main

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.tsv3.mobile.R
import com.tsv3.mobile.data.network.dto.TicketStatus

/** Детали заявки: из списка есть номер/адрес/категория/статус/дата.
 *  Описание и точность подтягиваются с карты, если доступны. */
class TicketDetailsDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_ticket_details, null)
        val number = args.getString(KEY_NUMBER).orEmpty()
        val status = args.getString(KEY_STATUS).orEmpty()

        view.findViewById<TextView>(R.id.title).text =
            getString(R.string.detail_title, number.ifBlank { "—" })
        view.findViewById<TextView>(R.id.status).apply {
            text = status
            setBackgroundResource(
                when (TicketStatus.tone(status)) {
                    "new" -> R.drawable.bg_status_new
                    "work" -> R.drawable.bg_status_work
                    "done" -> R.drawable.bg_status_done
                    "overdue" -> R.drawable.bg_status_overdue
                    else -> R.drawable.bg_badge
                }
            )
        }
        view.findViewById<TextView>(R.id.address).text =
            "${getString(R.string.detail_address)}: ${args.getString(KEY_ADDRESS)?.orBlank()}"
        view.findViewById<TextView>(R.id.category).text =
            "${getString(R.string.detail_category)}: ${args.getString(KEY_CATEGORY)?.orBlank()}"
        view.findViewById<TextView>(R.id.created).text =
            "${getString(R.string.detail_created)}: ${args.getString(KEY_CREATED)?.orBlank()}"

        val assignee = args.getString(KEY_ASSIGNEE).orEmpty()
        view.findViewById<TextView>(R.id.assignee).apply {
            if (assignee.isNotBlank()) {
                text = "${getString(R.string.detail_assignee)}: $assignee"
                visibility = android.view.View.VISIBLE
            }
        }
        val description = args.getString(KEY_DESCRIPTION).orEmpty()
        view.findViewById<TextView>(R.id.description).apply {
            if (description.isNotBlank()) {
                text = "${getString(R.string.detail_description)}: $description"
                visibility = android.view.View.VISIBLE
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(view)
            .create()
        view.findViewById<android.widget.Button>(R.id.close).setOnClickListener { dialog.dismiss() }
        return dialog
    }

    companion object {
        private const val KEY_NUMBER = "number"
        private const val KEY_STATUS = "status"
        private const val KEY_ADDRESS = "address"
        private const val KEY_CATEGORY = "category"
        private const val KEY_CREATED = "created"
        private const val KEY_DESCRIPTION = "description"
        private const val KEY_ASSIGNEE = "assignee"

        private fun String.orBlank() = ifBlank { "—" }

        fun newInstance(
            number: String, status: String, address: String, category: String,
            createdAt: String, description: String = "", assignee: String = ""
        ) = TicketDetailsDialog().apply {
            arguments = Bundle().apply {
                putString(KEY_NUMBER, number)
                putString(KEY_STATUS, status)
                putString(KEY_ADDRESS, address)
                putString(KEY_CATEGORY, category)
                putString(KEY_CREATED, createdAt)
                putString(KEY_DESCRIPTION, description)
                putString(KEY_ASSIGNEE, assignee)
            }
        }
    }
}
