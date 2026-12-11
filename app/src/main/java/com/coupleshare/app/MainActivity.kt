package com.coupleshare.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.database.*

class MainActivity : AppCompatActivity() {

    private lateinit var partnerStatus: TextView
    private var partnerRef: DatabaseReference? = null
    private var partnerListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val nameInput = findViewById<EditText>(R.id.nameInput)
        val pairInput = findViewById<EditText>(R.id.pairInput)
        val shareLocSwitch = findViewById<Switch>(R.id.shareLocationSwitch)
        val shareNotifSwitch = findViewById<Switch>(R.id.shareNotifSwitch)
        partnerStatus = findViewById(R.id.partnerStatus)

        nameInput.setText(Prefs.getName(this))
        pairInput.setText(Prefs.getPairCode(this) ?: "")
        shareLocSwitch.isChecked = Prefs.shareLocation(this)
        shareNotifSwitch.isChecked = Prefs.shareNotifications(this)

        findViewById<Button>(R.id.saveBtn).setOnClickListener {
            Prefs.setName(this, nameInput.text.toString().ifBlank { "Me" })
            val code = pairInput.text.toString().trim()
            if (code.isNotEmpty()) Prefs.setPairCode(this, code)
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            listenToPartner()
        }

        shareLocSwitch.setOnCheckedChangeListener { _, checked ->
            if (checked) ensureLocationPermissions()
            Prefs.setShareLocation(this, checked)
            updateService()
        }

        shareNotifSwitch.setOnCheckedChangeListener { _, checked ->
            Prefs.setShareNotifications(this, checked)
            if (checked && !notifAccessGranted()) {
                Toast.makeText(this, "Please grant Notification access", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            updateService()
        }

        findViewById<Button>(R.id.notifAccessBtn).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        findViewById<Button>(R.id.mapBtn).setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
        }

        requestPostNotifications()
        listenToPartner()
    }

    private fun updateService() {
        if (Prefs.shareLocation(this) || Prefs.shareNotifications(this)) {
            ShareService.start(this)
        } else {
            ShareService.stop(this)
        }
    }

    private fun notifAccessGranted(): Boolean {
        val flat = Settings.Secure.getString(
            contentResolver, "enabled_notification_listeners"
        ) ?: return false
        return flat.contains(packageName)
    }

    private val locPerm =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private fun ensureLocationPermissions() {
        locPerm.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(
                this,
                "For background sharing, set Location to 'Allow all the time' in app settings",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val postNotifPerm =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun requestPostNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            postNotifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun listenToPartner() {
        val pair = Prefs.getPairCode(this) ?: return
        val myId = Prefs.deviceId(this)

        // Publish my display name.
        FirebaseDatabase.getInstance().getReference("pairs")
            .child(pair).child(myId).child("name").setValue(Prefs.getName(this))

        partnerListener?.let { partnerRef?.removeEventListener(it) }
        partnerRef = FirebaseDatabase.getInstance().getReference("pairs").child(pair)
        partnerListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val sb = StringBuilder()
                for (device in snapshot.children) {
                    if (device.key == myId) continue
                    val name = device.child("name").getValue(String::class.java) ?: device.key
                    val lat = device.child("location/lat").getValue(Double::class.java)
                    val lng = device.child("location/lng").getValue(Double::class.java)
                    sb.append("Partner: $name\n")
                    if (lat != null && lng != null) {
                        sb.append("Location: $lat, $lng\n")
                        sb.append("Map: https://maps.google.com/?q=$lat,$lng\n")
                    } else {
                        sb.append("No location shared yet\n")
                    }
                    sb.append("\nRecent notifications:\n")
                    val items = device.child("notifications").children.toList()
                        .takeLast(10).reversed()
                    if (items.isEmpty()) sb.append("(none)\n")
                    for (n in items) {
                        val t = n.child("title").getValue(String::class.java) ?: ""
                        val x = n.child("text").getValue(String::class.java) ?: ""
                        sb.append("- $t  $x\n")
                    }
                    sb.append("\n")
                }
                partnerStatus.text =
                    if (sb.isEmpty()) "Waiting for partner to connect..." else sb.toString()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        partnerRef!!.addValueEventListener(partnerListener!!)
    }

    override fun onDestroy() {
        partnerListener?.let { partnerRef?.removeEventListener(it) }
        super.onDestroy()
    }
}
