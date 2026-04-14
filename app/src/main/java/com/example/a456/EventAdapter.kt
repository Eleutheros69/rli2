package com.example.a456

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class EventAdapter(
    private val events: List<CalendarEvent>,
    private val onDelete: (CalendarEvent) -> Unit
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]
        holder.bind(event)
        holder.ivDelete.setOnClickListener { onDelete(event) }
    }

    override fun getItemCount() = events.size

    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvEventTitle)
        private val tvTime: TextView = itemView.findViewById(R.id.tvEventTime)
        private val tvLocation: TextView = itemView.findViewById(R.id.tvEventLocation)
        private val viewColor: View = itemView.findViewById(R.id.viewEventColor)
        val ivDelete: ImageView = itemView.findViewById(R.id.ivDeleteEvent)

        fun bind(event: CalendarEvent) {
            tvTitle.text = event.title
            tvTime.text = "${event.startTime} - ${event.endTime}"
            if (event.location.isNotEmpty()) {
                tvLocation.text = event.location
                tvLocation.visibility = View.VISIBLE
            } else {
                tvLocation.visibility = View.GONE
            }
            viewColor.setBackgroundColor(Color.parseColor(event.color))
        }
    }
}