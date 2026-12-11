package com.coupleshare.app

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.database.*

/**
 * Shows the partner's location live on a Google Map.
 * The marker moves as new location data arrives from Firebase.
 */
class MapActivity : AppCompatActivity(), OnMapReadyCallback {

    private var map: GoogleMap? = null
    private var marker: Marker? = null
    private var ref: DatabaseReference? = null
    private var listener: ValueEventListener? = null
    private lateinit var statusText: TextView
    private var firstFix = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)
        statusText = findViewById(R.id.mapStatus)
        val frag = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        frag.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        map?.uiSettings?.isZoomControlsEnabled = true
        startListening()
    }

    private fun startListening() {
        val pair = Prefs.getPairCode(this) ?: run {
            statusText.text = "No pair code set. Open the app and connect first."
            return
        }
        val myId = Prefs.deviceId(this)
        ref = FirebaseDatabase.getInstance().getReference("pairs").child(pair)
        listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (device in snapshot.children) {
                    if (device.key == myId) continue
                    val lat = device.child("location/lat").getValue(Double::class.java) ?: continue
                    val lng = device.child("location/lng").getValue(Double::class.java) ?: continue
                    val time = device.child("location/time").getValue(Long::class.java) ?: 0L
                    val name = device.child("name").getValue(String::class.java) ?: "Partner"

                    val pos = LatLng(lat, lng)
                    if (marker == null) {
                        marker = map?.addMarker(MarkerOptions().position(pos).title(name))
                    } else {
                        marker?.position = pos
                    }
                    if (firstFix) {
                        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f))
                        firstFix = false
                    } else {
                        map?.animateCamera(CameraUpdateFactory.newLatLng(pos))
                    }

                    val agoSec = ((System.currentTimeMillis() - time) / 1000).coerceAtLeast(0)
                    statusText.text = "$name  •  updated ${agoSec}s ago"
                    return
                }
                statusText.text = "Partner has not shared location yet."
            }

            override fun onCancelled(error: DatabaseError) {
                statusText.text = "Connection error: ${error.message}"
            }
        }
        ref!!.addValueEventListener(listener!!)
    }

    override fun onDestroy() {
        listener?.let { ref?.removeEventListener(it) }
        super.onDestroy()
    }
}
