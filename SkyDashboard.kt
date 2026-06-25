package com.example.projectapplication2

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.projectapplication2.databinding.ActivityMainBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SkyDashboard : AppCompatActivity() {

    private lateinit var interfaceBinding: ActivityMainBinding
    private lateinit var remoteSource: SkyProvider
    private lateinit var locationHub: FusedLocationProviderClient
    
    private val AUTH_TOKEN = "a697db8e75e0bde3dc2d57099e5f4dd4"

    private val presetCities = arrayOf(
        "Ludhiana", "Amritsar", "Jalandhar", "Patiala", "Bathinda", "Hoshiarpur", "Mohali",
        "Lahore", "Faisalabad", "Multan", "Rawalpindi", "Gujranwala",
        "Delhi", "Mumbai", "Bangalore", "Chennai", "Kolkata", "Hyderabad", "Pune", "Ahmedabad",
        "London", "New York", "Paris", "Tokyo", "Dubai", "Sydney", "Berlin"
    )

    private val permissionBroker = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { map ->
        if (map[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            refreshCoordinates()
        } else {
            pullWeatherUpdate("Ludhiana")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        interfaceBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(interfaceBinding.root)

        locationHub = LocationServices.getFusedLocationProviderClient(this)

        connectApi()
        initList()
        applyAutoFill()

        interfaceBinding.btnSearch.setOnClickListener {
            val term = interfaceBinding.etCitySearch.text.toString().trim()
            if (term.isNotEmpty()) {
                pullWeatherUpdate(term)
            }
        }

        startSequence()
    }

    private fun startSequence() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionBroker.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
        } else {
            refreshCoordinates()
        }
    }

    private fun refreshCoordinates() {
        try {
            locationHub.lastLocation.addOnSuccessListener { spot ->
                if (spot != null) {
                    syncWithGeo(spot.latitude, spot.longitude)
                } else {
                    pullWeatherUpdate("Ludhiana")
                }
            }
        } catch (e: SecurityException) {
            pullWeatherUpdate("Ludhiana")
        }
    }

    private fun applyAutoFill() {
        val adapter = ArrayAdapter(this, R.layout.custom_dropdown_item, presetCities)
        interfaceBinding.etCitySearch.setAdapter(adapter)
        interfaceBinding.etCitySearch.setOnItemClickListener { parent, _, index, _ ->
            val selection = parent.getItemAtPosition(index).toString()
            pullWeatherUpdate(selection)
        }
    }

    private fun connectApi() {
        val connector = Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/data/2.5/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        remoteSource = connector.create(SkyProvider::class.java)
    }

    private fun initList() {
        interfaceBinding.rvForecast.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
    }

    private fun pullWeatherUpdate(location: String) {
        lifecycleScope.launch {
            try {
                val liveResp = remoteSource.getInstant(location, token = AUTH_TOKEN)
                val trendResp = remoteSource.getExtended(location, token = AUTH_TOKEN)

                if (liveResp.isSuccessful) {
                    liveResp.body()?.let { refreshMainDisplay(it) }
                } else {
                    val error = when(liveResp.code()) {
                        404 -> "City not found"
                        401 -> "Invalid Key"
                        else -> "Error: ${liveResp.code()}"
                    }
                    Toast.makeText(this@SkyDashboard, error, Toast.LENGTH_SHORT).show()
                }

                if (trendResp.isSuccessful) {
                    trendResp.body()?.let { populateTrend(it) }
                }
            } catch (e: Exception) {
                Toast.makeText(this@SkyDashboard, "Check Connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun syncWithGeo(lat: Double, lon: Double) {
        lifecycleScope.launch {
            try {
                val liveResp = remoteSource.getInstantByCoord(lat, lon, token = AUTH_TOKEN)
                val trendResp = remoteSource.getExtendedByCoord(lat, lon, token = AUTH_TOKEN)

                if (liveResp.isSuccessful) {
                    liveResp.body()?.let { refreshMainDisplay(it) }
                } else {
                    Toast.makeText(this@SkyDashboard, "Location Sync Failed", Toast.LENGTH_SHORT).show()
                }

                if (trendResp.isSuccessful) {
                    trendResp.body()?.let { populateTrend(it) }
                }
            } catch (e: Exception) {
                Toast.makeText(this@SkyDashboard, "Check Connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun refreshMainDisplay(payload: SkyInfo) {
        interfaceBinding.tvCityName.text = payload.name
        interfaceBinding.tvTemperature.text = "${payload.main.temp.toInt()}°"
        interfaceBinding.tvDescription.text = payload.weather.firstOrNull()?.description
        interfaceBinding.tvHumidity.text = "${payload.main.humidity}%"
        interfaceBinding.tvWindSpeed.text = "${payload.wind.speed} m/s"

        val icon = payload.weather.firstOrNull()?.icon
        interfaceBinding.ivWeatherIcon.load("https://openweathermap.org/img/wn/$icon@4x.png")
    }

    private fun populateTrend(payload: TimelineResponse) {
        interfaceBinding.rvForecast.adapter = TrendRecycler(payload.list.take(10))
    }
}
