package com.watchnavi.bridge

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.watchnavi.bridge.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var demoIndex = 0
    private var suppressToggleCallbacks = false

    private val demoCues = listOf(
        Triple("200 m • Belok kanan", "Jl. Ahmad Yani No. 12", "12 mnt (4.2 km)"),
        Triple("50 m • Belok kiri", "Jl. Pemuda", "10 mnt (3.8 km)"),
        Triple("1.2 km • Terus lurus", "Jl. Raya Darmo", "8 mnt (2.6 km)"),
        Triple("100 m • Putar balik", "Bundaran Tugu", "3 mnt (600 m)"),
        Triple("Tiba di tujuan", "Stasiun Gubeng", "0 mnt")
    )

    private val cueReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != WatchNotifier.ACTION_CUE_UPDATED) return
            val title = intent.getStringExtra(WatchNotifier.EXTRA_TITLE).orEmpty()
            val body = intent.getStringExtra(WatchNotifier.EXTRA_BODY).orEmpty()
            val arrow = intent.getStringExtra(WatchNotifier.EXTRA_ARROW).orEmpty()
            val distance = intent.getStringExtra(WatchNotifier.EXTRA_DISTANCE).orEmpty()
            updateWatchPreview(arrow, distance, title, body)
        }
    }

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionStatus()
        if (!granted) {
            Toast.makeText(this, "Izin notifikasi diperlukan agar jam menerima arahan.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WatchNotifier.ensureChannel(this)
        setupProfileControls()

        binding.btnGrantListener.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        binding.btnGrantNotif.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                Toast.makeText(this, "Izin notifikasi otomatis aktif di Android versi ini.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnTestNav.setOnClickListener {
            val (title, street, eta) = demoCues[demoIndex % demoCues.size]
            demoIndex++
            val useAscii = WatchPrefs.useAsciiArrows(this)
            val cue = NavigationFormatter.parseAndFormat(title, street, eta, useAscii)
            if (cue != null) {
                WatchNotifier.sendCue(this, cue)
                Toast.makeText(this, "Tes dikirim ke notifikasi & smartwatch!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupProfileControls() {
        refreshProfileUi(WatchPrefs.getProfile(this))

        binding.chipGroupProfile.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val profile = when (checkedId) {
                R.id.chipRedmi -> WatchProfile.REDMI
                R.id.chipAmazfit -> WatchProfile.AMAZFIT
                R.id.chipHuawei -> WatchProfile.HUAWEI
                else -> WatchProfile.UNIVERSAL
            }
            if (WatchPrefs.getProfile(this) != profile) {
                WatchPrefs.selectProfile(this, profile)
                refreshProfileUi(profile)
            }
        }

        binding.switchAscii.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressToggleCallbacks) {
                WatchPrefs.setUseAsciiArrows(this, isChecked)
                refreshPreviewSample()
            }
        }

        binding.switchLegacyRepost.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressToggleCallbacks) {
                WatchPrefs.setLegacyRepostMode(this, isChecked)
            }
        }
    }

    private fun refreshProfileUi(profile: WatchProfile) {
        suppressToggleCallbacks = true
        val chipId = when (profile) {
            WatchProfile.UNIVERSAL -> R.id.chipUniversal
            WatchProfile.REDMI -> R.id.chipRedmi
            WatchProfile.AMAZFIT -> R.id.chipAmazfit
            WatchProfile.HUAWEI -> R.id.chipHuawei
        }
        if (binding.chipGroupProfile.checkedChipId != chipId) {
            binding.chipGroupProfile.check(chipId)
        }
        binding.switchAscii.isChecked = WatchPrefs.useAsciiArrows(this)
        binding.switchLegacyRepost.isChecked = WatchPrefs.isLegacyRepostMode(this)
        suppressToggleCallbacks = false

        binding.tvWatchProfileLabel.text = profile.previewLabel
        binding.tvGuideTitle.text = "3. Pengaturan (${profile.displayName})"
        binding.tvGuideBody.text = profile.guideText
        refreshPreviewSample()
    }

    private fun refreshPreviewSample() {
        val (title, street, eta) = demoCues.first()
        val cue = NavigationFormatter.parseAndFormat(title, street, eta, WatchPrefs.useAsciiArrows(this))
        if (cue != null) {
            updateWatchPreview(cue.arrow, cue.distanceLabel, cue.watchTitle, cue.watchBody)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
        val filter = IntentFilter(WatchNotifier.ACTION_CUE_UPDATED)
        ContextCompat.registerReceiver(this, cueReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(cueReceiver)
    }

    private fun refreshPermissionStatus() {
        val listenerEnabled = isNotificationListenerEnabled()
        binding.tvListenerStatus.text = if (listenerEnabled) {
            "Aktif (Siap membaca Google Maps)"
        } else {
            "Belum Aktif — ketuk tombol di bawah"
        }

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        binding.tvNotifStatus.text = if (notifGranted) {
            "Aktif (Siap kirim ke Smartwatch)"
        } else {
            "Belum Aktif — ketuk tombol di bawah"
        }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val componentName = ComponentName(this, MapsNotificationListener::class.java).flattenToString()
        return flat.split(":").any { it.equals(componentName, ignoreCase = true) }
    }

    private fun updateWatchPreview(arrow: String, distance: String, title: String, body: String) {
        binding.tvWatchArrow.text = arrow.ifBlank { "^" }
        binding.tvWatchDistance.text = distance.ifBlank { "Siap" }
        binding.tvWatchTitle.text = title
        binding.tvWatchBody.text = body
    }
}
