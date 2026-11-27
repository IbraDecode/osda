package id.osda.lab.osdalab

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID

/**
 * UI laboratorium untuk POC-02/03/04.
 *
 * Activity ini sengaja tipis: semua logika transport ada di [NearbyTransport]
 * dan kontrak [OsdaTransport]. Tidak memakai AppCompat / AndroidX.
 */
class MainActivity : Activity() {

    companion object {
        private const val KODE_IZIN = 42
        private const val PREFS = "osda_lab_prefs"
        private const val KUNCI_ID = "device_id"
        const val MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    private lateinit var transport: NearbyTransport
    private lateinit var logContainer: LinearLayout
    private lateinit var logScroll: ScrollView
    private lateinit var editPesan: EditText

    private val peerTerhubung = mutableSetOf<String>()
    private val tombolPeer = mutableMapOf<String, Button>()
    private var peerTerakhir: String? = null
    private var urutanPesan = 1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val idPerangkat = idPerangkatLokal()
        setContentView(bangunTampilan(idPerangkat))

        transport = NearbyTransport(this, idPerangkat)
        transport.setListener(object : OsdaTransport.Listener {
            override fun onPeerFound(peer: PeerInfo) {
                runOnUiThread {
                    val versi = if (peer.protocolVersion == 0) {
                        "belum dinegosiasi"
                    } else {
                        "v${peer.protocolVersion}"
                    }
                    tambahLog(
                        "Peer ditemukan: ${peer.displayName} [${peer.endpointId}] " +
                            "platform=${peer.platform} protokol=$versi"
                    )
                    tambahTombolHubungkan(peer)
                }
            }

            override fun onConnectionState(peerId: String, state: ConnectionState) {
                runOnUiThread {
                    if (state == ConnectionState.CONNECTED) {
                        peerTerhubung.add(peerId)
                        peerTerakhir = peerId
                    } else if (state == ConnectionState.DISCONNECTED) {
                        peerTerhubung.remove(peerId)
                    }
                    tambahLog("Status koneksi $peerId → $state")
                }
            }

            override fun onPacket(peerId: String, packet: ByteArray) {
                runOnUiThread {
                    try {
                        val envelope = OsdaEnvelope.decode(packet)
                        val isi = if (envelope.type == OsdaMessageType.MESSAGE) {
                            String(envelope.payload, UTF_8)
                        } else {
                            "(tipe ${envelope.type}, ${envelope.payload.size} byte)"
                        }
                        tambahLog("Pesan dari ${envelope.senderId} lewat $peerId: $isi")
                    } catch (e: IllegalArgumentException) {
                        tambahLog("Paket tidak terbaca dari $peerId: ${e.message}")
                    }
                }
            }

            override fun onStatus(message: String) {
                runOnUiThread { tambahLog(message) }
            }
        })

        tambahLog("Status perangkat: BELUM DIUJI DI PERANGKAT.")
        tambahLog("Jalankan advertising di satu HP dan discovery di HP lain.")
        tambahLog("POC ini BELUM terenkripsi dan memakai format OSP sementara.")
    }

    override fun onDestroy() {
        transport.stop()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != KODE_IZIN) return
        val hasil = permissions.indices.joinToString(", ") { index ->
            "${permissions[index]}=${if (grantResults.getOrNull(index) == PackageManager.PERMISSION_GRANTED) "diberikan" else "ditolak"}"
        }
        tambahLog("Hasil izin: $hasil")
    }

    private fun bangunTampilan(idPerangkat: String): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
        }

        root.addView(
            TextView(this).apply {
                text = "OSDA LAB"
                textSize = 24f
            },
            parameterWrap()
        )

        root.addView(
            TextView(this).apply {
                text = "Perangkat: ${Build.MODEL}\nID: $idPerangkat"
                textSize = 14f
            },
            parameterWrap()
        )

        root.addView(
            TextView(this).apply {
                text = "BELUM DIUJI DI PERANGKAT"
                textSize = 15f
                setTextColor(Color.parseColor("#B00020"))
            },
            parameterWrap()
        )

        val barisTombol = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val tombolAdvertise = Button(this).apply {
            text = "Mulai Advertising"
            isAllCaps = false
            setOnClickListener {
                if (!izinDiberikan()) {
                    mintaIzin()
                    return@setOnClickListener
                }
                transport.advertise()
            }
        }
        val tombolDiscovery = Button(this).apply {
            text = "Mulai Discovery"
            isAllCaps = false
            setOnClickListener {
                if (!izinDiberikan()) {
                    mintaIzin()
                    return@setOnClickListener
                }
                transport.discover()
            }
        }
        val tombolHentikan = Button(this).apply {
            text = "Hentikan"
            isAllCaps = false
            setOnClickListener {
                transport.stop()
                peerTerhubung.clear()
                peerTerakhir = null
                tombolPeer.values.forEach { logContainer.removeView(it) }
                tombolPeer.clear()
            }
        }
        barisTombol.addView(tombolAdvertise, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        barisTombol.addView(tombolDiscovery, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        barisTombol.addView(tombolHentikan, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        root.addView(barisTombol, parameterWrap())

        editPesan = EditText(this).apply {
            hint = "Pesan uji"
            maxLines = 3
        }
        root.addView(editPesan, parameterWrap())

        root.addView(
            Button(this).apply {
                text = "Kirim"
                isAllCaps = false
                setOnClickListener { kirimPesanUji() }
            },
            parameterWrap()
        )

        logContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        logScroll = ScrollView(this).apply {
            addView(logContainer, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        root.addView(logScroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        return root
    }

    private fun kirimPesanUji() {
        val teks = editPesan.text.toString()
        if (teks.isBlank()) {
            tambahLog("Isi pesan uji terlebih dahulu.")
            return
        }
        val target = peerTerhubung.firstOrNull { it == peerTerakhir } ?: peerTerhubung.firstOrNull()
        if (target == null) {
            tambahLog("Belum ada peer terhubung. Tekan tombol 'Hubungkan ke ...' terlebih dahulu.")
            return
        }
        val paket = OsdaEnvelope(
            type = OsdaMessageType.MESSAGE,
            senderId = transport.localDeviceId,
            payload = teks.toByteArray(UTF_8),
            sequenceNumber = urutanPesan++,
            hopLimit = 0
        ).encode()
        transport.send(target, paket)
        tambahLog("Mengirim ke $target: $teks")
    }

    private fun tambahTombolHubungkan(peer: PeerInfo) {
        val teks = "Hubungkan ke ${peer.displayName}"
        val tombol = tombolPeer[peer.endpointId]
        if (tombol == null) {
            val tombolBaru = Button(this).apply {
                text = teks
                isAllCaps = false
                setOnClickListener { transport.connect(peer.endpointId) }
            }
            tombolPeer[peer.endpointId] = tombolBaru
            logContainer.addView(tombolBaru, parameterWrap())
        } else {
            tombol.text = teks
        }
    }

    private fun tambahLog(teks: String) {
        val baris = TextView(this).apply {
            text = "• $teks"
            textSize = 14f
            setPadding(0, 6, 0, 6)
        }
        logContainer.addView(baris, parameterWrap())
        while (logContainer.childCount > 200) {
            logContainer.removeViewAt(0)
        }
        logScroll.post { logScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun izinDibutuhkan(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE
        )
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun izinDiberikan(): Boolean = izinDibutuhkan().all {
        checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }

    private fun mintaIzin() {
        if (!izinDiberikan()) {
            tambahLog("Meminta izin Bluetooth/lokasi yang diperlukan Nearby...")
            requestPermissions(izinDibutuhkan(), KODE_IZIN)
        }
    }

    private fun idPerangkatLokal(): String {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val tersimpan = prefs.getString(KUNCI_ID, null)
        if (!tersimpan.isNullOrBlank()) return tersimpan
        val baru = UUID.randomUUID().toString()
        prefs.edit().putString(KUNCI_ID, baru).apply()
        return baru
    }

    private fun parameterWrap() = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
}
