package com.example.projectapplication2

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.projectapplication2.databinding.ItemForecastBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrendRecycler(private val trends: List<TimelineItem>) :
    RecyclerView.Adapter<TrendRecycler.TrendHolder>() {

    class TrendHolder(val binder: ItemForecastBinding) : RecyclerView.ViewHolder(binder.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrendHolder {
        val binding = ItemForecastBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TrendHolder(binding)
    }

    override fun onBindViewHolder(holder: TrendHolder, position: Int) {
        val entry = trends[position]
        
        val formatter = SimpleDateFormat("EEE, HH:mm", Locale.getDefault())
        val moment = Date(entry.dt * 1000)
        holder.binder.tvForecastDate.text = formatter.format(moment)
        
        holder.binder.tvForecastTemp.text = "${entry.main.temp.toInt()}°"
        
        val code = entry.weather.firstOrNull()?.icon
        holder.binder.ivForecastIcon.load("https://openweathermap.org/img/wn/$code@4x.png")
    }

    override fun getItemCount(): Int = trends.size
}
