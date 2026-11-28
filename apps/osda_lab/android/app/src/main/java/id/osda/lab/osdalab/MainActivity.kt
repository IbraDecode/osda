package id.osda.lab.osdalab

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.charset.StandardCharsets.UTF_8
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.system.exitProcess

/**
 * UI laboratorium untuk POC-02/03/04.
 *
 * Activity ini sengaja tipis: semua logika transport ada di [NearbyTransport]
 * dan kontrak [OsdaTransport]. Tidak memakai AppCompat / AndroidX.
 *
 * Versi diagnostik: force close ditulis ke crash.txt dan ditampilkan pada
 * peluncuran berikutnya. Ini BUKAN perbaikan crash — penyebabnya masih
 * belum diketahui sampai laporan dari perangkat diterima.
 */
class MainActivity : Activity() {

    companion object {
        private const val TAG_CRASH = "OSDA_CRASH"
        private const val NAMA_FILE_CRASH = "crash.txt"
        private const val KODE_IZIN = 42
        private const val KODE_IZIN_AUDIO = 43
        private const val PREFS = "osda_lab_prefs"
        private const val KUNCI_ID = "device_id"
        const val MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    /**
     * Menulis laporan ke external files dir, lalu tetap meneruskan exception
     * ke handler bawaan supaya perilaku crash standar tidak diubah diam-diam.
     */
    private class PenulisLaporanCrash(
        private val konteks: Context,
        private val handlerSebelumnya: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {

        override fun uncaughtException(thread: Thread, error: Throwable) {
            try {
                val jejak = StringWriter().use { writer ->
                    error.printStackTrace(PrintWriter(writer))
                    writer.toString()
                }
                val isi = buildString {
                    append("OSDA LAB — LAPORAN FORCE CLOSE\n")
                    append("Waktu: ")
                    append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date()))
                    append('\n')
                    append("Versi Android: ").append(Build.VERSION.RELEASE)
                    append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                    append("Model perangkat: ").append(Build.MODEL).append('\n')
                    append("Package name: ").append(konteks.packageName).append('\n')
                    append("Thread: ").append(thread.name).append("\n\n")
                    append("Stack trace lengkap:\n").append(jejak)
                }

                // Logcat juga diisi agar bisa diambil lewat adb logcat -d.
                Log.e(TAG_CRASH, isi, error)

                val direktori = konteks.getExternalFilesDir(null)
                if (direktori == null) {
                    Log.e(TAG_CRASH, "getExternalFilesDir(null) bernilai null; crash.txt tidak ditulis")
                } else {
                    val berkas = File(direktori, NAMA_FILE_CRASH)
                    berkas.parentFile?.mkdirs()
                    berkas.writeText(isi, UTF_8)
                }
            } catch (e: Throwable) {
                Log.e(TAG_CRASH, "Gagal menulis laporan crash", e)
            } finally {
                val bawaan = handlerSebelumnya
                if (bawaan != null) {
                    bawaan.uncaughtException(thread, error)
                } else {
                    // Tidak ada handler bawaan: hentikan proses agar tidak berulang.
                    android.os.Process.killProcess(android.os.Process.myPid())
                    exitProcess(1)
                }
            }
        }
    }

    // Nullable sengaja dipakai: inisialisasi bisa gagal dan Activity tidak boleh mati.
    private var transport: OsdaTransport? = null
    private var logContainer: LinearLayout? = null
    private var logScroll: ScrollView? = null
    private var editPesan: EditText? = null
    private var tombolAdvertise: Button? = null
    private var tombolDiscovery: Button? = null
    private var tombolHentikan: Button? = null
    private var tombolKirim: Button? = null
    private var tombolPtt: Button? = null
    private var statusTransport: TextView? = null
    private var statusPtt: TextView? = null
    private var audio: OsdaAudioEngine? = null

    private val peerTerhubung = mutableSetOf<String>()
    private val tombolPeer = mutableMapOf<String, Button>()
    private var peerTerakhir: String? = null
    private var urutanPesan = 1L

    // Floor control SANGAT sederhana: satu pengirim aktif per aplikasi saja.
    // Tidak ada koordinasi antarperangkat → tabrakan PTT masih bisa terjadi.
    private var pttAktif = false
    private var hitunganAudioDiterima = 0L
    private var hitunganPcmDiterima = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Dipasang segera setelah super.onCreate agar kegagalan berikutnya tercatat.
        val bawaan = Thread.getDefaultUncaughtExceptionHandler()
        if (bawaan !is PenulisLaporanCrash) {
            Thread.setDefaultUncaughtExceptionHandler(PenulisLaporanCrash(applicationContext, bawaan))
        }

        val direktori = applicationContext.getExternalFilesDir(null)
        val berkasCrash = if (direktori != null) File(direktori, NAMA_FILE_CRASH) else null
        if (berkasCrash?.exists() == true) {
            tampilkanLaporanCrash(berkasCrash) { mulaiAplikasi() }
        } else {
            mulaiAplikasi()
        }
    }

    override fun onDestroy() {
        if (pttAktif) hentikanPtt()
        audio?.stop()
        audio = null
        transport?.stop()
        transport = null
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != KODE_IZIN && requestCode != KODE_IZIN_AUDIO) return
        val hasil = permissions.indices.joinToString(", ") { index ->
            "${permissions[index]}=${if (grantResults.getOrNull(index) == PackageManager.PERMISSION_GRANTED) "diberikan" else "ditolak"}"
        }
        tambahLog("Hasil izin: $hasil")
        if (requestCode == KODE_IZIN_AUDIO && !izinAudioDiberikan()) {
            statusPtt?.text = "RECORD_AUDIO ditolak; PTT tidak dapat dipakai"
        }
    }

    /** Inisialisasi normal, dipanggil setelah laporan crash dibaca/dihapus. */
    private fun mulaiAplikasi() {
        val idPerangkat = idPerangkatLokal()
        setContentView(bangunTampilan(idPerangkat))

        tambahLog("Status perangkat: BELUM DIUJI DI PERANGKAT.")
        tambahLog("Jalankan advertising di satu HP dan discovery di HP lain.")
        tambahLog("POC ini BELUM terenkripsi dan memakai format OSP sementara.")

        try {
            val layanan = GoogleApiAvailability.getInstance()
            val hasil = layanan.isGooglePlayServicesAvailable(this)
            if (hasil != ConnectionResult.SUCCESS) {
                val keterangan = layanan.getErrorString(hasil)
                val pesan =
                    "Google Play Services tidak tersedia — Nearby Connections belum bisa dipakai " +
                        "(kode $hasil: $keterangan)"
                tampilkanKesalahan(pesan)
                nonaktifkanTombolTransport()
                return
            }

            val adapter = NearbyTransport(this, idPerangkat)
            transport = adapter
            adapter.setListener(object : OsdaTransport.Listener {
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
                            if (envelope.type == OsdaMessageType.VOICE) {
                                terimaPaketVoice(envelope)
                                return@runOnUiThread
                            }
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

            // POC-05/06: engine dibuat setelah transport siap. Kode audio belum
            // pernah diuji di HP, jadi kegagalan inisialisasi hanya dicatat.
            val mesinAudio = OsdaAudioEngine(
                pengirimId = idPerangkat,
                onPaket = { paket -> kirimPaketVoice(paket) },
                onLog = { pesan -> runOnUiThread { tambahLog(pesan) } }
            )
            audio = mesinAudio
            try {
                mesinAudio.startPlayback()
            } catch (e: Throwable) {
                tambahLog(
                    "Pemuatan pipeline audio gagal (belum diuji di perangkat): " +
                        "${e.javaClass.simpleName}: ${e.message}"
                )
            }
            tambahLog("Kode audio/PTT tersedia, BELUM diuji di perangkat dan BELUM enkripsi.")

            statusTransport?.text = "Nearby Connections tersedia; belum divalidasi di perangkat."
        } catch (e: Throwable) {
            // Termasuk NoClassDefFoundError/ExceptionInInitializerError dari Play Services.
            val pesan = "Gagal menginisialisasi NearbyTransport: ${e.javaClass.simpleName}: ${e.message}"
            tampilkanKesalahan(pesan)
            nonaktifkanTombolTransport()
        }
    }

    private fun tampilkanKesalahan(pesan: String) {
        statusTransport?.text = pesan
        statusTransport?.setTextColor(Color.parseColor("#B00020"))
        tambahLog(pesan)
    }

    /** Layar laporan crash: seluruh isi crash.txt bisa di-scroll dan disalin. */
    private fun tampilkanLaporanCrash(berkas: File, lanjut: () -> Unit) {
        val isi = try {
            berkas.readText(UTF_8)
        } catch (e: Exception) {
            "Gagal membaca crash.txt: ${e.javaClass.simpleName}: ${e.message}"
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
        }
        root.addView(
            TextView(this).apply {
                text = "LAPORAN FORCE CLOSE OSDA LAB"
                textSize = 20f
            },
            parameterWrap()
        )
        root.addView(
            TextView(this).apply {
                text = "Aplikasi sebelumnya berhenti sendiri. Penyebabnya belum diketahui. " +
                    "Silakan salin laporan di bawah dan kirimkan ke developer."
                textSize = 14f
            },
            parameterWrap()
        )

        val isiLaporan = TextView(this).apply {
            text = isi
            textSize = 12f
            setTextIsSelectable(true)
        }
        val scrollLaporan = ScrollView(this).apply {
            addView(isiLaporan, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        root.addView(scrollLaporan, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val barisTombol = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        barisTombol.addView(
            Button(this).apply {
                text = "Salin laporan"
                isAllCaps = false
                setOnClickListener {
                    try {
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Laporan crash OSDA LAB", isi))
                        Toast.makeText(this@MainActivity, "Laporan disalin ke clipboard", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            this@MainActivity,
                            "Gagal menyalin: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        barisTombol.addView(
            Button(this).apply {
                text = "Hapus dan lanjut"
                isAllCaps = false
                setOnClickListener {
                    try {
                        berkas.delete()
                    } catch (e: Exception) {
                        Log.e(TAG_CRASH, "Gagal menghapus crash.txt", e)
                    }
                    lanjut()
                }
            },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        root.addView(barisTombol, parameterWrap())
        setContentView(root)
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

        statusTransport = TextView(this).apply {
            text = "Memeriksa Google Play Services..."
            textSize = 14f
        }
        root.addView(statusTransport, parameterWrap())

        val barisTombol = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        tombolAdvertise = Button(this).apply {
            text = "Mulai Advertising"
            isAllCaps = false
            setOnClickListener {
                if (!izinNearbyDiberikan()) {
                    mintaIzinNearby()
                    return@setOnClickListener
                }
                denganTransport { it.advertise() }
            }
        }
        tombolDiscovery = Button(this).apply {
            text = "Mulai Discovery"
            isAllCaps = false
            setOnClickListener {
                if (!izinNearbyDiberikan()) {
                    mintaIzinNearby()
                    return@setOnClickListener
                }
                denganTransport { it.discover() }
            }
        }
        tombolHentikan = Button(this).apply {
            text = "Hentikan"
            isAllCaps = false
            setOnClickListener {
                if (pttAktif) hentikanPtt()
                denganTransport { it.stop() }
                peerTerhubung.clear()
                peerTerakhir = null
                val container = logContainer
                tombolPeer.values.forEach { container?.removeView(it) }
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

        tombolKirim = Button(this).apply {
            text = "Kirim"
            isAllCaps = false
            setOnClickListener { kirimPesanUji() }
        }
        root.addView(tombolKirim, parameterWrap())

        // POC-06: tahan untuk bicara. Tombol dikunci saat transmit (floor control lokal).
        tombolPtt = Button(this).apply {
            text = "TEKAN UNTUK BICARA"
            isAllCaps = false
            setOnTouchListener { _: View, event: MotionEvent ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        mulaiPtt()
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        hentikanPtt()
                        true
                    }
                    else -> false
                }
            }
        }
        root.addView(tombolPtt, parameterWrap())

        statusPtt = TextView(this).apply {
            text = "PTT: belum diuji di perangkat; koordinasi antarperangkat belum ada."
            textSize = 13f
        }
        root.addView(statusPtt, parameterWrap())

        // Diagnostik TANPA jaringan: memisahkan masalah speaker vs MediaCodec Opus.
        // Sengaja tidak ikut dinonaktifkan bila Play Services bermasalah.
        val barisDiagnostik = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        barisDiagnostik.addView(
            Button(this).apply {
                text = "Uji Speaker"
                isAllCaps = false
                setOnClickListener {
                    val mesin = audio
                    if (mesin == null) {
                        tambahLog("Engine audio belum siap; uji speaker tidak dijalankan.")
                    } else {
                        tambahLog("Uji speaker: memutar nada 440 Hz ~1 detik.")
                        mesin.ujiSpeaker()
                    }
                }
            },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        barisDiagnostik.addView(
            Button(this).apply {
                text = "Uji Opus Lokal"
                isAllCaps = false
                setOnClickListener {
                    val mesin = audio
                    if (mesin == null) {
                        tambahLog("Engine audio belum siap; uji Opus lokal tidak dijalankan.")
                    } else if (!izinAudioDiberikan()) {
                        // AudioRecord tidak bisa dibuka tanpa RECORD_AUDIO.
                        // Minta izin dulu, lalu pengguna menekan tombol ini lagi.
                        tambahLog("Izin mikrofon belum ada. Izinkan RECORD_AUDIO, lalu tekan lagi Uji Opus Lokal.")
                        mintaIzinAudio()
                    } else {
                        tambahLog("Uji Opus lokal: rekam → encode → decode → putar di HP ini.")
                        mesin.ujiOpusLokal()
                    }
                }
            },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        root.addView(barisDiagnostik, parameterWrap())

        // Jalur fallback PCM: tidak memakai MediaCodec, jadi bisa dibuktikan
        // walau Opus gagal di perangkat. Izin mikrofon sama seperti Uji Opus.
        root.addView(
            Button(this).apply {
                text = "Uji PCM Lokal"
                isAllCaps = false
                setOnClickListener {
                    val mesin = audio
                    if (mesin == null) {
                        tambahLog("Engine audio belum siap; uji PCM lokal tidak dijalankan.")
                    } else if (!izinAudioDiberikan()) {
                        tambahLog("Izin mikrofon belum ada. Izinkan RECORD_AUDIO, lalu tekan lagi Uji PCM Lokal.")
                        mintaIzinAudio()
                    } else {
                        tambahLog("Uji PCM lokal: rekam → putar langsung, tanpa MediaCodec.")
                        mesin.ujiPcmLokal()
                    }
                }
            },
            parameterWrap()
        )

        // Tuning volume tanpa rebuild: gain PCM 1,0x..6,0x, langkah 0,5x.
        // Tidak menyentuh izin maupun alur Advertising/Discovery/Kirim/PTT.
        val barisVolume = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun tombolVolume(teks: String, perubahan: Float) = Button(this).apply {
            text = teks
            isAllCaps = false
            setOnClickListener {
                val mesin = audio
                if (mesin == null) {
                    tambahLog("Engine audio belum siap; gain PCM tidak diubah.")
                } else {
                    mesin.aturGainPCM(mesin.gainPCM() + perubahan)
                }
            }
        }
        barisVolume.addView(
            tombolVolume("Volume −", -0.5f),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        barisVolume.addView(
            tombolVolume("Volume +", 0.5f),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        root.addView(barisVolume, parameterWrap())

        // Pengaman: bila tombol PTT dinonaktifkan saat transmit, ACTION_UP bisa
        // tidak sampai ke tombol itu. Root tetap melepaskan PTT bila perlu.
        root.setOnTouchListener { _: View, event: MotionEvent ->
            if (pttAktif &&
                (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL)
            ) {
                hentikanPtt()
            }
            false
        }

        logContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        logScroll = ScrollView(this).apply {
            addView(logContainer, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        root.addView(logScroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        return root
    }

    private fun denganTransport(aksi: (OsdaTransport) -> Unit) {
        val aktif = transport
        if (aktif == null) {
            tambahLog("Transport Nearby belum siap. Periksa pesan kesalahan di layar.")
        } else {
            aksi(aktif)
        }
    }

    private fun nonaktifkanTombolTransport() {
        tombolAdvertise?.isEnabled = false
        tombolDiscovery?.isEnabled = false
        tombolHentikan?.isEnabled = false
        tombolKirim?.isEnabled = false
        editPesan?.isEnabled = false
        tombolPtt?.isEnabled = false
    }

    private fun kirimPesanUji() {
        val teks = editPesan?.text?.toString().orEmpty()
        if (teks.isBlank()) {
            tambahLog("Isi pesan uji terlebih dahulu.")
            return
        }
        val aktif = transport
        if (aktif == null) {
            tambahLog("Transport Nearby belum siap; pesan tidak dikirim.")
            return
        }
        val target = peerTujuan()
        if (target == null) return
        val paket = OsdaEnvelope(
            type = OsdaMessageType.MESSAGE,
            senderId = aktif.localDeviceId,
            payload = teks.toByteArray(UTF_8),
            sequenceNumber = urutanPesan++,
            hopLimit = 0
        ).encode()
        aktif.send(target, paket)
        tambahLog("Mengirim ke $target: $teks")
    }

    /** Pilih peer terakhir yang terhubung — sama seperti perilaku tombol Kirim. */
    private fun peerTujuan(): String? {
        val target = peerTerhubung.firstOrNull { it == peerTerakhir } ?: peerTerhubung.firstOrNull()
        if (target == null) {
            tambahLog("Belum ada peer terhubung. Tekan tombol 'Hubungkan ke ...' terlebih dahulu.")
        }
        return target
    }

    /** Callback engine audio: envelope VOICE dikirim lewat transport yang sudah terbukti. */
    private fun kirimPaketVoice(paket: ByteArray) {
        val aktif = transport ?: return
        if (peerTerhubung.isEmpty()) return // jangan membanjiri log kalau peer putus saat bicara
        val target = peerTerhubung.firstOrNull { it == peerTerakhir } ?: peerTerhubung.firstOrNull()
            ?: return
        aktif.send(target, paket)
    }

    /** Sinyal kontrol PTT = envelope VOICE berisi satu byte penanda. */
    private fun kirimKontrolVoice(jenis: Byte) {
        val aktif = transport ?: return
        val target = peerTujuan() ?: return
        val paket = OsdaEnvelope(
            type = OsdaMessageType.VOICE,
            senderId = aktif.localDeviceId,
            payload = OsdaVoice.kontrol(jenis),
            sequenceNumber = urutanPesan++,
            timestamp = System.currentTimeMillis(),
            hopLimit = 0
        ).encode()
        aktif.send(target, paket)
    }

    /** Terima payload VOICE; isi audio TIDAK pernah dicetak ke log. */
    private fun terimaPaketVoice(envelope: OsdaEnvelope) {
        when (envelope.payload.firstOrNull()) {
            OsdaVoice.AUDIO -> {
                audio?.enqueueVoicePacket(envelope)
                hitunganAudioDiterima++
                if (hitunganAudioDiterima % 50L == 0L) {
                    val ringkas = audio?.statistikJitter().orEmpty()
                    tambahLog(
                        "Audio dari ${envelope.senderId}: seq=${envelope.sequenceNumber}, " +
                            "${envelope.payload.size - 1} byte. $ringkas"
                    )
                }
            }
            OsdaVoice.PCM -> {
                // Jalur utama POC: PCM 16-bit 640 byte/frame langsung ke AudioTrack.
                audio?.enqueueVoicePacket(envelope)
                hitunganPcmDiterima++
                if (hitunganPcmDiterima % 50L == 0L) {
                    val ringkas = audio?.statistikPcm().orEmpty()
                    tambahLog(
                        "Audio PCM dari ${envelope.senderId}: seq=${envelope.sequenceNumber}, " +
                            "${envelope.payload.size - 1} byte. $ringkas"
                    )
                }
            }
            OsdaVoice.KONFIG -> {
                val konf = OsdaVoice.parseKonfigurasi(envelope.payload)
                if (konf != null) {
                    audio?.terimaKonfigurasi(konf.csd0, konf.csd1)
                    tambahLog("Konfigurasi Opus diterima dari ${envelope.senderId}.")
                } else {
                    tambahLog("Konfigurasi Opus tidak sah dari ${envelope.senderId}.")
                }
            }
            OsdaVoice.PTT_REQUEST -> {
                statusPtt?.text = "Peer ${envelope.senderId} mulai bicara (tanpa floor control lintas perangkat)"
                tambahLog("PTT_REQUEST dari ${envelope.senderId}; koordinasi antarperangkat belum ada.")
            }
            OsdaVoice.PTT_RELEASE -> {
                statusPtt?.text = "Peer ${envelope.senderId} selesai bicara."
                tambahLog("PTT_RELEASE dari ${envelope.senderId}.")
            }
            else -> tambahLog("Payload VOICE tidak dikenali dari ${envelope.senderId}.")
        }
    }

    private fun mulaiPtt() {
        if (pttAktif) return // floor control lokal: hanya satu pengirim aktif per aplikasi
        if (!izinAudioDiberikan()) {
            mintaIzinAudio()
            return
        }
        if (transport == null) {
            tambahLog("Transport Nearby belum siap; PTT tidak dimulai.")
            return
        }
        if (peerTujuan() == null) return
        val mesin = audio
        if (mesin == null) {
            tambahLog("Engine audio belum siap; PTT tidak dimulai.")
            return
        }

        pttAktif = true
        tombolPtt?.isEnabled = false
        tombolPtt?.text = "SEDANG BERBICARA..."
        statusPtt?.text = "Anda sedang bicara; lepaskan tombol untuk selesai."
        kirimKontrolVoice(OsdaVoice.PTT_REQUEST)
        if (!mesin.startCapture()) {
            hentikanPtt()
            tambahLog("Tangkap audio gagal dimulai; PTT dibatalkan.")
        }
    }

    private fun hentikanPtt() {
        if (!pttAktif) return
        pttAktif = false
        audio?.stopCapture()
        kirimKontrolVoice(OsdaVoice.PTT_RELEASE)
        tombolPtt?.isEnabled = true
        tombolPtt?.text = "TEKAN UNTUK BICARA"
        statusPtt?.text = "PTT siap; BELUM diuji di perangkat, tanpa floor control lintas perangkat."
    }

    private fun tambahTombolHubungkan(peer: PeerInfo) {
        val container = logContainer ?: return
        val teks = "Hubungkan ke ${peer.displayName}"
        val tombol = tombolPeer[peer.endpointId]
        if (tombol == null) {
            val tombolBaru = Button(this).apply {
                text = teks
                isAllCaps = false
                setOnClickListener { denganTransport { it.connect(peer.endpointId) } }
            }
            tombolPeer[peer.endpointId] = tombolBaru
            container.addView(tombolBaru, parameterWrap())
        } else {
            tombol.text = teks
        }
    }

    private fun tambahLog(teks: String) {
        val container = logContainer ?: return
        val scroll = logScroll ?: return
        val baris = TextView(this).apply {
            text = "• $teks"
            textSize = 14f
            setPadding(0, 6, 0, 6)
        }
        container.addView(baris, parameterWrap())
        while (container.childCount > 200) {
            container.removeViewAt(0)
        }
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    /**
     * Gabungan semua izin yang dipakai laboratorium: Nearby (POC-02/03/04)
     * ditambah RECORD_AUDIO untuk PTT (POC-06).
     *
     * PENTING: tombol Advertising/Discovery yang sudah terbukti di perangkat
     * tetap memakai [izinNearbyDibutuhkan] saja. Mic TIDAK ikut diminta di sana,
     * supaya perilaku lama tidak berubah. RECORD_AUDIO hanya diminta saat PTT.
     */
    private fun izinDibutuhkan(): Array<String> =
        izinNearbyDibutuhkan() + Manifest.permission.RECORD_AUDIO

    /**
     * Mengikuti panduan resmi Google untuk Nearby Connections:
     * - API 33+ : NEARBY_WIFI_DEVICES + Bluetooth modern.
     * - API 31-32: Bluetooth modern + lokasi kasar.
     * - API <=30 : lokasi kasar (Bluetooth lama diberikan saat install).
     */
    private fun izinNearbyDibutuhkan(): Array<String> {
        val daftar = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            daftar.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            daftar.add(Manifest.permission.BLUETOOTH_SCAN)
            daftar.add(Manifest.permission.BLUETOOTH_CONNECT)
            daftar.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        if (Build.VERSION.SDK_INT <= 32) {
            daftar.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        return daftar.toTypedArray()
    }

    private fun izinDiberikan(): Boolean = izinDibutuhkan().all { sudahDiberikan(it) }

    private fun izinNearbyDiberikan(): Boolean = izinNearbyDibutuhkan().all { sudahDiberikan(it) }

    private fun izinAudioDiberikan(): Boolean = sudahDiberikan(Manifest.permission.RECORD_AUDIO)

    private fun mintaIzinAudio() {
        tambahLog("Meminta izin RECORD_AUDIO untuk mikrofon...")
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), KODE_IZIN_AUDIO)
    }

    private fun sudahDiberikan(izin: String): Boolean =
        checkSelfPermission(izin) == PackageManager.PERMISSION_GRANTED

    private fun mintaIzinNearby() {
        if (!izinNearbyDiberikan()) {
            tambahLog("Meminta izin Bluetooth/lokasi yang diperlukan Nearby...")
            requestPermissions(izinNearbyDibutuhkan(), KODE_IZIN)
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
