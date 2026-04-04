package com.example.timerapp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class SessionAdapter(
    private var sessions: List<ReportActivity.SessionItem>,
    private val onSessionClick: (ReportActivity.SessionItem) -> Unit
) : RecyclerView.Adapter<SessionAdapter.SessionViewHolder>() {

    private var selectedPosition = RecyclerView.NO_POSITION
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    class SessionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTaskName: TextView = view.findViewById(R.id.tvItemTaskName)
        val tvDate: TextView = view.findViewById(R.id.tvItemDate)
        val tvActualTime: TextView = view.findViewById(R.id.tvItemStatus)
        val cardView: CardView = view as CardView
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        val session = sessions[position]
        holder.tvTaskName.text = session.name
        holder.tvDate.text = dateFormat.format(session.startDate ?: Date())
        
        if (session.status == "IN_PROGRESS") {
            holder.tvActualTime.text = "Status: In Progress"
        } else {
            holder.tvActualTime.text = "Actual Time: ${session.totalTimeMinutes} min"
        }

        // Highlight selected item
        if (selectedPosition == position) {
            holder.cardView.setCardBackgroundColor(Color.parseColor("#E1F5FE")) // Light Blue
        } else {
            holder.cardView.setCardBackgroundColor(Color.WHITE)
        }

        holder.itemView.setOnClickListener {
            val previousSelected = selectedPosition
            selectedPosition = holder.adapterPosition
            notifyItemChanged(previousSelected)
            notifyItemChanged(selectedPosition)
            onSessionClick(session)
        }
    }

    override fun getItemCount() = sessions.size

    fun updateData(newSessions: List<ReportActivity.SessionItem>) {
        sessions = newSessions
        notifyDataSetChanged()
    }
}
