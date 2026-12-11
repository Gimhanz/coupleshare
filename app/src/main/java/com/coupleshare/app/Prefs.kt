package com.coupleshare.app

import android.content.Context
import java.util.UUID

/** Simple local storage for this device's settings. */
object Prefs {
    private const val FILE = "coupleshare_prefs"
    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** A random id for this phone, created once and kept. */
    fun deviceId(c: Context): String {
        val sp = sp(c)
        var id = sp.getString("device_id", null)
        if (id == null) {
            id = UUID.randomUUID().toString()
            sp.edit().putString("device_id", id).apply()
        }
        return id
    }

    fun getPairCode(c: Context): String? = sp(c).getString("pair_code", null)
    fun setPairCode(c: Context, v: String) = sp(c).edit().putString("pair_code", v).apply()

    fun getName(c: Context): String = sp(c).getString("name", "Me") ?: "Me"
    fun setName(c: Context, v: String) = sp(c).edit().putString("name", v).apply()

    fun shareLocation(c: Context): Boolean = sp(c).getBoolean("share_loc", false)
    fun setShareLocation(c: Context, v: Boolean) = sp(c).edit().putBoolean("share_loc", v).apply()

    fun shareNotifications(c: Context): Boolean = sp(c).getBoolean("share_notif", false)
    fun setShareNotifications(c: Context, v: Boolean) = sp(c).edit().putBoolean("share_notif", v).apply()
}
