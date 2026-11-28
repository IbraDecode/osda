package id.osda.lab.osdalab

import java.util.TreeMap

/**
 * Satu frame Opus yang siap diputar.
 *
 * Kelas ini sengaja murni Kotlin/JVM: tidak ada import Android sama sekali,
 * sehingga bisa diuji dengan unit test JVM biasa.
 */
data class OsdaJitterFrame(
    val sequence: Long,
    val data: ByteArray
)

/**
 * Jitter buffer eksperimen untuk POC-05.
 *
 * Cara kerja singkat:
 * - Frame disimpan di [TreeMap] agar selalu dibaca berdasarkan `sequence` terkecil.
 * - Duplikat dan paket terlambat dibuang (dihitung sebagai counter lokal).
 * - Bila kapasitas penuh, frame terlama dibuang — bukan menambah RAM tanpa batas.
 * - Bila frame yang diharapkan tidak datang, [nextFrame] menunggu sampai batas usia,
 *   lalu melompati nomor itu. Itu bukan PLC penuh; lihat komentar di OsdaAudioEngine.
 *
 * Semua counter di sini HANYALAH angka lokal di dalam proses. Bukan metrik
 * jaringan, bukan angka latency/throughput, dan belum pernah diukur di perangkat.
 *
 * @param kapasitas jumlah frame maksimum yang disimpan.
 * @param usiaMaksimalMs usia frame sebelum dibuang, sekaligus batas tunggu PLC.
 * @param jam sumber waktu yang bisa diganti pada unit test (injeksi, tanpa Android).
 */
class OsdaJitterBuffer(
    private val kapasitas: Int = DEFAULT_KAPASITAS,
    private val usiaMaksimalMs: Long = DEFAULT_USIA_MAKSIMAL_MS,
    private val jam: () -> Long = { System.currentTimeMillis() }
) {

    companion object {
        const val DEFAULT_KAPASITAS = 40 // 40 frame × 20 ms = 800 ms kedalaman maksimum
        const val DEFAULT_USIA_MAKSIMAL_MS = 120L // 6 frame; nilai eksperimen, bukan hasil ukur
    }

    private data class Entri(
        val sequence: Long,
        val data: ByteArray,
        val masukMs: Long
    )

    private val buffer = TreeMap<Long, Entri>()

    /** Nomor urut terbesar yang pernah diterima; dipakai untuk mendeteksi keterlambatan. */
    private var batasAtas: Long? = null

    /** Nomor urut yang diharapkan pemutar berikutnya. */
    private var berikutnya: Long? = null

    /** Batas waktu tunggu untuk `berikutnya` sebelum PLC melompati frame hilang. */
    private var deadlineBerikutnyaMs: Long = 0L

    private var jumlahTerlambat = 0
    private var jumlahDuplikat = 0
    private var jumlahGap = 0
    private var jumlahDibuang = 0

    init {
        require(kapasitas > 0) { "Kapasitas jitter buffer harus positif" }
        require(usiaMaksimalMs > 0) { "Usia maksimal jitter buffer harus positif" }
    }

    /**
     * Masukkan satu frame. `true` = diterima, `false` = dibuang.
     *
     * Data disalin supaya pemanggil boleh menggunakan ulang ByteArray-nya.
     */
    @Synchronized
    fun offer(sequence: Long, data: ByteArray): Boolean {
        require(sequence >= 0) { "sequence tidak boleh negatif: $sequence" }
        val sekarang = jam()
        buangKedaluwarsa(sekarang)

        val atas = batasAtas
        if (atas != null && sequence <= atas) {
            if (buffer.containsKey(sequence)) {
                jumlahDuplikat++
            } else {
                // Sudah pernah diterima/diputar/dibuang → terlambat, jangan diputar ulang.
                jumlahTerlambat++
            }
            return false
        }

        // Gap dihitung saat paket dengan nomor lebih besar tiba. Ini hanya counter lokal.
        if (atas != null && sequence > atas + 1) {
            jumlahGap += (sequence - atas - 1).toInt()
        }
        batasAtas = sequence
        if (berikutnya == null) majukanBerikutnya(sequence, sekarang)

        buffer[sequence] = Entri(sequence, data.copyOf(), sekarang)

        // Kapasitas penuh → buang frame dengan sequence terkecil (paling tua).
        while (buffer.size > kapasitas) {
            val terbuang = buffer.pollFirstEntry() ?: break
            jumlahDibuang++
            val diharapkan = berikutnya
            if (diharkanSamaAtauSebelumnya(diharapkan, terbuang.key)) {
                majukanBerikutnya(terbuang.key + 1, sekarang)
            }
        }
        return true
    }

    /**
     * Ambil frame berikutnya yang sudah berurutan, atau `null` bila belum ada /
     * sedang menunggu frame yang hilang. Pemanggil bebas memakai jam sendiri agar
     * bisa diuji tanpa `Thread.sleep`.
     */
    @Synchronized
    fun nextFrame(): OsdaJitterFrame? = nextFrame(jam())

    @Synchronized
    fun nextFrame(nowMs: Long): OsdaJitterFrame? {
        buangKedaluwarsa(nowMs)

        val head = buffer.firstEntry() ?: return null
        if (berikutnya == null) majukanBerikutnya(head.key, nowMs)

        val diharapkan = berikutnya ?: return null
        when {
            head.key < diharapkan -> {
                // Seharusnya tidak terjadi; jangan pernah memutar mundur.
                buffer.remove(head.key)
                jumlahDibuang++
                return null
            }
            head.key > diharapkan -> {
                // PLC sederhana: tunggu sebentar, lalu lewati frame yang tidak jadi datang.
                if (nowMs < deadlineBerikutnyaMs) return null
                majukanBerikutnya(head.key, nowMs)
            }
        }

        val masuk = buffer.remove(head.key) ?: return null
        majukanBerikutnya(masuk.sequence + 1, nowMs)
        return OsdaJitterFrame(masuk.sequence, masuk.data)
    }

    @Synchronized
    fun size(): Int = buffer.size

    @Synchronized
    fun kosong(): Boolean = buffer.isEmpty()

    @Synchronized
    fun jumlahTerlambat(): Int = jumlahTerlambat

    @Synchronized
    fun jumlahDuplikat(): Int = jumlahDuplikat

    @Synchronized
    fun jumlahGap(): Int = jumlahGap

    @Synchronized
    fun jumlahDibuang(): Int = jumlahDibuang

    @Synchronized
    fun clear() {
        buffer.clear()
        batasAtas = null
        berikutnya = null
        deadlineBerikutnyaMs = 0L
    }

    /** Ubah ekspektasi ke [target] dan mulai menghitung batas tunggu yang baru. */
    private fun majukanBerikutnya(target: Long, sekarangMs: Long) {
        val lama = berikutnya
        if (lama == null || target > lama) {
            berikutnya = target
            deadlineBerikutnyaMs = sekarangMs + usiaMaksimalMs
        }
    }

    private fun diharkanSamaAtauSebelumnya(diharapkan: Long?, sequence: Long): Boolean =
        diharapkan != null && sequence <= diharapkan

    private fun buangKedaluwarsa(sekarangMs: Long) {
        val iterator = buffer.entries.iterator()
        while (iterator.hasNext()) {
            val entri = iterator.next()
            if (entri.value.masukMs + usiaMaksimalMs > sekarangMs) continue

            iterator.remove()
            jumlahDibuang++
            val diharapkan = berikutnya
            if (diharkanSamaAtauSebelumnya(diharapkan, entri.key)) {
                // Frame yang sedang ditunggu hilang → lewati, jangan memutar audio lama.
                majukanBerikutnya(entri.key + 1, sekarangMs)
            }
        }
    }
}
