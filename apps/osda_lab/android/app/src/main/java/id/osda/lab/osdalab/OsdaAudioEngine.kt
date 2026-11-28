package id.osda.lab.osdalab

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaRecorder
import android.os.Build
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.sin

/**
 * Header Opus standar (OpusHead + OpusTags) yang dibuat sendiri.
 *
 * Beberapa implementasi MediaCodec Opus tidak mengembalikan `csd0`/`csd1`
 * lewat `INFO_OUTPUT_FORMAT_CHANGED` (terbukti di OPPO A60: 0 byte). Decoder
 * tetap membutuhkannya, jadi kita kirim header yang disusun sesuai spesifikasi
 * Ogg Opus:
 *   OpusHead = "OpusHead" | versi(1) | kanal(1) | pre-skip(2 LE) |
 *              sample rate(4 LE) | gain(2 LE) | family(1)
 *   OpusTags = "OpusTags" | panjang vendor(4 LE) | vendor | jumlah komentar(4 LE)
 *
 * Ini BUKAN kriptografi dan BUKAN format final protokol OSDA.
 */
internal object OpusHeaderSintetis {
    fun csd0(sampleRate: Int, channelCount: Int): ByteArray {
        val buffer = ByteBuffer.allocate(19).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("OpusHead".toByteArray(Charsets.US_ASCII))
        buffer.put(1.toByte())
        buffer.put(channelCount.toByte())
        buffer.putShort(0) // pre-skip
        buffer.putInt(sampleRate)
        buffer.putShort(0) // output gain
        buffer.put(0.toByte()) // channel mapping family
        return buffer.array()
    }

    fun csd1(vendor: String = "OSDA"): ByteArray {
        val vendorBytes = vendor.toByteArray(Charsets.US_ASCII)
        val buffer = ByteBuffer.allocate(8 + 4 + vendorBytes.size + 4)
            .order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("OpusTags".toByteArray(Charsets.US_ASCII))
        buffer.putInt(vendorBytes.size)
        buffer.put(vendorBytes)
        buffer.putInt(0) // tanpa komentar
        return buffer.array()
    }

    /** Ambil csd dari format; null bila tidak ada atau kosong. */
    fun dariFormat(format: MediaFormat, kunci: String): ByteArray? {
        if (!format.containsKey(kunci)) return null
        val nilai = salinAman(format.getByteBuffer(kunci)) ?: return null
        return if (nilai.isEmpty()) null else nilai
    }

    private fun salinAman(buffer: ByteBuffer?): ByteArray? {
        if (buffer == null) return null
        val duplikat = buffer.duplicate()
        duplikat.clear()
        val hasil = ByteArray(duplikat.remaining())
        duplikat.get(hasil)
        return hasil
    }
}

/**
 * Pembungkus sederhana untuk payload `VOICE` di dalam envelope OSP v1 sementara.
 *
 * Karena format final (protobuf, ADR-0009) belum diputuskan, POC ini memakai
 * 1 byte penanda di awal payload:
 *   1 = PTT ditekan, 2 = PTT dilepas, 3 = konfigurasi decoder, 16 = paket Opus,
 *   17 = frame PCM 16-bit mono 16 kHz (jalur fallback, 640 byte/frame).
 * Ini BUKAN lapisan keamanan dan BUKAN format final.
 */
object OsdaVoice {

    const val PTT_REQUEST: Byte = 1
    const val PTT_RELEASE: Byte = 2
    const val KONFIG: Byte = 3
    const val AUDIO: Byte = 16
    const val PCM: Byte = 17

    /** Satu frame PCM 20 ms: 320 sampel × 2 byte = 640 byte. */
    const val PCM_FRAME_BYTES = 640

    /** Payload kontrol PTT: satu byte penanda, tanpa isi tambahan. */
    fun kontrol(jenis: Byte): ByteArray = byteArrayOf(jenis)

    /** [penanda][2 byte panjang csd0][csd0][csd1 opsional]. */
    fun konfigurasi(csd0: ByteArray, csd1: ByteArray?): ByteArray {
        val csd1Aman = csd1 ?: ByteArray(0)
        val hasil = ByteBuffer.allocate(1 + 2 + csd0.size + csd1Aman.size)
        hasil.put(KONFIG)
        hasil.putShort(csd0.size.toShort())
        hasil.put(csd0)
        hasil.put(csd1Aman)
        return hasil.array()
    }

    data class KonfigurasiDecoder(val csd0: ByteArray, val csd1: ByteArray?)

    /** `null` bila payload bukan konfigurasi yang sah. */
    fun parseKonfigurasi(payload: ByteArray): KonfigurasiDecoder? {
        if (payload.size < 3 || payload[0] != KONFIG) return null
        val panjangCsd0 = ((payload[1].toInt() and 0xFF) shl 8) or (payload[2].toInt() and 0xFF)
        if (panjangCsd0 == 0 || panjangCsd0 > payload.size - 3) return null
        val csd0 = payload.copyOfRange(3, 3 + panjangCsd0)
        val csd1 = if (payload.size > 3 + panjangCsd0) {
            payload.copyOfRange(3 + panjangCsd0, payload.size)
        } else {
            null
        }
        return KonfigurasiDecoder(csd0, csd1)
    }

    /** `null` bila payload bukan paket audio. Isi dikopi agar aman dipakai jitter buffer. */
    fun parseAudio(payload: ByteArray): ByteArray? {
        if (payload.isEmpty() || payload[0] != AUDIO) return null
        return payload.copyOfRange(1, payload.size)
    }

    /** `null` bila bukan frame PCM 640 byte yang sah. */
    fun parsePcm(payload: ByteArray): ByteArray? {
        if (payload.isEmpty() || payload[0] != PCM) return null
        if (payload.size != PCM_FRAME_BYTES + 1) return null
        return payload.copyOfRange(1, payload.size)
    }

    /** Frame PCM mentah → payload VOICE dengan penanda [PCM]. */
    fun framePcm(pcm16bit: ByteArray): ByteArray = kontrol(PCM) + pcm16bit
}

/**
 * Pipeline audio eksperimen POC-05 + build diagnostik untuk POC-06 (ADR-0007/0008).
 *
 *   AudioRecord (PCM 16-bit 16 kHz mono, 20 ms)
 *     → MediaCodec encoder Opus ~24 kbps
 *     → callback envelope VOICE (hop_limit = 0, BELUM enkripsi)
 *     → transport (saat ini reliable, lihat keterbatasan README)
 *     → OsdaJitterBuffer (urutan + dedup + PLC sederhana)
 *     → MediaCodec decoder Opus (DIBUAT SETELAH csd0/CONFIG diterima)
 *     → AudioTrack MODE_STREAM low-latency, volume 1f
 *
 * PERUBAHAN DIAGNOSTIK: decoder tidak lagi dibuat saat aplikasi mulai. Accumulator
 * `csd0` dari encoder peer disimpan lebih dulu, lalu decoder dibuat/dikonfigurasi
 * dengan `format.setByteBuffer("csd0", ...)`. Hanya thread playback yang memegang
 * referensi decoder; thread lain tidak pernah membaca decoder aktif.
 *
 * JALUR FALLBACK PCM: karena MediaCodec Opus gagal di OPPO A60 (csd0 = 0 byte,
 * `Pending dequeue output buffer request cancelled`), PTT mengirim PCM 16-bit
 * mentah (640 byte/frame) dan menuliskannya langsung ke AudioTrack. Opus tetap
 * ada sebagai kode riset, tetapi bukan satu-satunya jalur.
 *
 * STATUS: suara belum terbukti terdengar di HP sampai owner menguji build ini.
 */
class OsdaAudioEngine(
    private val pengirimId: String,
    private val onPaket: (ByteArray) -> Unit,
    private val onLog: (String) -> Unit = {}
) {

    companion object {
        const val SAMPLE_RATE = 16000
        const val CHANNEL_COUNT = 1 // mono
        const val BIT_RATE = 24000 // ~24 kbps sesuai konfigurasi eksperimen
        const val FRAME_MS = 20
        private const val SAMPEL_PER_FRAME = SAMPLE_RATE * FRAME_MS / 1000 // 320 sampel
        private const val PCM_BYTES_PER_FRAME = SAMPEL_PER_FRAME * 2 // 16-bit = 640 byte
        private const val FRAME_US = FRAME_MS * 1000L
        private const val JUMLAH_FRAME_UJI = 50 // ~1 detik pada 20 ms/frame

        /**
         * Riset Opus tidak dipakai pada jalur PTT: OPPO A60 tidak menghasilkan
         * csd0 dan decoder gagal. PCM diprioritaskan agar POC bisa dibuktikan.
         * Ubah ke `true` hanya untuk eksperimen Opus dua arah.
         */
        private const val KIRIM_OPUS_JUGA = false

        /** Jalur PCM sengaja lebih dangkal dari jalur Opus (riset) untuk delay lebih kecil. */
        private const val PCM_JITTER_KAPASITAS = 20
        private const val PCM_JITTER_USIA_MS = 60L

        /** Gain perangkat lunak untuk PCM yang diterima; bisa diubah dari UI. */
        private const val GAIN_PCM_AWAL = 2.5f
        private const val GAIN_PCM_MIN = 1.0f
        private const val GAIN_PCM_MAX = 6.0f

        /**
         * PLC SEDERHANA: bila frame belum tersedia, pemutar menyisipkan diam
         * maksimal 10 frame (200 ms). Setelah itu berhenti menyisipkan diam agar
         * tidak memutar audio lama/hepeng terus-menerus. Bukan PLC Opus asli.
         */
        private const val PLC_MAKSIMAL_FRAME = 10
    }

    /** Buffer untuk paket Opus (riset). */
    private val jitter = OsdaJitterBuffer()

    /** Buffer terpisah untuk frame PCM 16-bit — jalur utama POC-05/06. */
    private val jitterPcm = OsdaJitterBuffer(
        kapasitas = PCM_JITTER_KAPASITAS,
        usiaMaksimalMs = PCM_JITTER_USIA_MS
    )

    private val urutan = AtomicLong(1L)

    /** Melindungi csd0/csd1 dan flag konfigurasi yang ditulis dari thread UI. */
    private val kunciCsd = Any()
    private var csd0: ByteArray? = null
    private var csd1: ByteArray? = null

    @Volatile
    private var konfigurasiDiterima = false

    @Volatile
    private var berjalan = false

    @Volatile
    private var merekam = false

    // Counter diagnostik lokal; hanya ditulis thread playback (dibaca untuk log).
    @Volatile
    private var frameMasukDecoder = 0L

    @Volatile
    private var pcmDitulis = 0L

    @Volatile
    private var dekodeGagal = 0L

    /** Jumlah byte PCM jalur fallback yang ditulis ke AudioTrack. */
    @Volatile
    private var pcmFallbackDitulis = 0L

    @Volatile
    private var framePcmDitulis = 0L

    /** Gain PCM yang dipakai thread playback; ditulis dari UI lewat [aturGainPCM]. */
    @Volatile
    private var gainPcm: Float = GAIN_PCM_AWAL

    /** Supaya log "Mode PCM aktif" tidak diulang tiap frame. */
    @Volatile
    private var modePcmDicatat = false

    /** Supaya error decoder (misalnya released state) hanya dicatat sekali. */
    private var decoderRusakDicatat = false

    private var utasTangkap: Thread? = null
    private var utasPutar: Thread? = null

    /** Mulai sisi penerima. AudioTrack dibuat dulu; decoder menunggu csd0. */
    @Synchronized
    fun startPlayback() {
        if (berjalan) return
        berjalan = true
        utasPutar = Thread({ loopPutar() }, "OSDA-Audio-Playback").apply {
            isDaemon = true
            start()
        }
    }

    /** Mulai sisi pengirim (PTT ditekan). `false` bila sudah merekam. */
    @Synchronized
    fun startCapture(): Boolean {
        if (merekam) return false
        merekam = true
        utasTangkap = Thread({ loopTangkap() }, "OSDA-Audio-Capture").apply {
            isDaemon = true
            start()
        }
        return true
    }

    /** Hentikan sisi pengirim dan tunggu sebentar sampai sumber daya dilepas. */
    fun stopCapture() {
        merekam = false
        utasTangkap?.join(300)
        utasTangkap = null
    }

    /** Hentikan kedua arah dan bersihkan sumber daya tanpa melempar exception. */
    fun stop() {
        stopCapture()
        berjalan = false
        utasPutar?.join(300)
        utasPutar = null
        jitter.clear()
        jitterPcm.clear()
        pcmFallbackDitulis = 0L
        framePcmDitulis = 0L
        decoderRusakDicatat = false
        modePcmDicatat = false
        synchronized(kunciCsd) {
            csd0 = null
            csd1 = null
            konfigurasiDiterima = false
        }
    }

    fun sedangMerekam(): Boolean = merekam

    /**
     * Ubah gain perangkat lunak untuk PCM yang diterima. Nilai di-clamp ke
     * 1,0f..6,0f. Aman dipanggil dari UI; pembacaan oleh thread playback volatile.
     */
    @Synchronized
    fun aturGainPCM(nilai: Float) {
        if (nilai.isNaN()) {
            onLog("Gain PCM diabaikan (nilai NaN)")
            return
        }
        gainPcm = nilai.coerceIn(GAIN_PCM_MIN, GAIN_PCM_MAX)
        onLog("Gain PCM diubah menjadi ${gainPcm}x")
    }

    fun gainPCM(): Float = gainPcm

    /**
     * Terima csd0/csd1 dari peer. TIDAK lagi menyuntik buffer ke decoder yang
     * sudah jalan: participant playback yang membuat decoder baru dengan csd
     * dipasang lewat `MediaFormat.setByteBuffer` saat `configure`.
     */
    fun terimaKonfigurasi(csd0Peer: ByteArray?, csd1Peer: ByteArray?) {
        val panjang = csd0Peer?.size ?: 0
        onLog("Konfigurasi Opus diterima: csd0=$panjang byte")
        if (csd0Peer == null) return
        synchronized(kunciCsd) {
            csd0 = csd0Peer.copyOf()
            csd1 = csd1Peer?.copyOf()
            konfigurasiDiterima = true
        }
    }

    /** Masukkan envelope VOICE dari peer ke jitter buffer. */
    fun enqueueVoicePacket(envelope: OsdaEnvelope) =
        enqueueVoicePacket(envelope.sequenceNumber, envelope.payload)

    /**
     * Masukkan payload VOICE ke buffer yang sesuai. PCM (penanda 17) dipisah
     * dari Opus (penanda 16) supaya nomor urut dan PLC tidak saling mengganggu.
     */
    fun enqueueVoicePacket(sequence: Long, packet: ByteArray) {
        when (packet.firstOrNull()) {
            OsdaVoice.PCM -> {
                val pcm = OsdaVoice.parsePcm(packet) ?: return
                jitterPcm.offer(sequence, pcm)
            }
            OsdaVoice.AUDIO -> {
                val opus = OsdaVoice.parseAudio(packet) ?: return
                jitter.offer(sequence, opus)
            }
        }
    }

    /** Ringkasan counter jitter Opus untuk log UI; bukan metrik jaringan. */
    fun statistikJitter(): String =
        "jitter: antrean=${jitter.size()} late=${jitter.jumlahTerlambat()} " +
            "dup=${jitter.jumlahDuplikat()} gap=${jitter.jumlahGap()} " +
            "buang=${jitter.jumlahDibuang()}"

    /** Ringkasan counter jalur PCM fallback. */
    fun statistikPcm(): String =
        "PCM: antrean=${jitterPcm.size()} ditulis=$pcmFallbackDitulis byte " +
            "late=${jitterPcm.jumlahTerlambat()} dup=${jitterPcm.jumlahDuplikat()} " +
            "gap=${jitterPcm.jumlahGap()} buang=${jitterPcm.jumlahDibuang()}"

    /** Ringkasan counter decoder; dipakai log berkala "Dekode: ...". */
    fun statistikDekode(): String =
        "Dekode: masuk=$frameMasukDecoder, PCM ditulis=$pcmDitulis, decoder gagal=$dekodeGagal"

    // ---------------------------------------------------------------------
    // Pengirim
    // ---------------------------------------------------------------------

    private fun loopTangkap() {
        var record: AudioRecord? = null
        var encoder: MediaCodec? = null
        try {
            val minimum = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (minimum <= 0) throw IllegalStateException("AudioRecord.getMinBufferSize = $minimum")

            record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minimum, PCM_BYTES_PER_FRAME * 4)
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                throw IllegalStateException(
                    "AudioRecord gagal diinisialisasi (state=${record.state}); " +
                        "periksa izin RECORD_AUDIO dan apakah mikrofon dipakai aplikasi lain"
                )
            }

            // JALUR UTAMA: PCM mentah 640 byte/frame. Tidak memakai MediaCodec,
            // jadi tidak terpengaruh kegagalan Opus di OPPO A60.
            record.startRecording()
            if (!modePcmDicatat) {
                modePcmDicatat = true
                onLog("Mode PCM aktif (640 byte/frame, 32 kB/s)")
            }

            // Opus tetap ada sebagai riset. Default MATI untuk PTT; nyalakan
            // KIRIM_OPUS_JUGA hanya bila ingin bereksperimen dua jalur sekaligus.
            if (KIRIM_OPUS_JUGA) {
                try {
                    val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS)
                    encoder = codec
                    val format = MediaFormat().apply {
                        setString(MediaFormat.KEY_MIME, MediaFormat.MIMETYPE_AUDIO_OPUS)
                        setInteger(MediaFormat.KEY_SAMPLE_RATE, SAMPLE_RATE)
                        setInteger(MediaFormat.KEY_CHANNEL_COUNT, CHANNEL_COUNT)
                        setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                    }
                    codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    codec.start()
                    onLog("Encoder Opus siap (riset), csd0 menunggu INFO_OUTPUT_FORMAT_CHANGED")
                } catch (e: Throwable) {
                    onLog(
                        "Encoder Opus tidak tersedia; tetap kirim PCM: " +
                            "${e.javaClass.simpleName}: ${e.message}"
                    )
                }
            }

            val pcm = ByteArray(PCM_BYTES_PER_FRAME)
            val info = MediaCodec.BufferInfo()
            var waktu = 0L
            var opusGagalDicatat = false
            while (merekam) {
                if (!bacaPenuh(record, pcm)) break

                // Utamakan PCM: nomor urut envelope dipakai bersama jalur Opus.
                kirimPcm(pcm.copyOf())

                val codec = encoder
                if (codec != null) {
                    try {
                        val indeks = codec.dequeueInputBuffer(50_000L)
                        if (indeks >= 0) {
                            val buffer = codec.getInputBuffer(indeks)
                            if (buffer != null) {
                                buffer.clear()
                                buffer.put(pcm)
                                buffer.flip()
                                codec.queueInputBuffer(indeks, 0, pcm.size, waktu, 0)
                                waktu += FRAME_US
                            }
                        }
                        drainEncoder(codec, info)
                    } catch (e: Throwable) {
                        if (!opusGagalDicatat) {
                            opusGagalDicatat = true
                            onLog(
                                "Encoder Opus gagal; PCM tetap dikirim: " +
                                    "${e.javaClass.simpleName}: ${e.message}"
                            )
                        }
                        diamkan { codec.stop() }
                        diamkan { codec.release() }
                        encoder = null
                    }
                }
            }
            onLog("Tangkap audio dihentikan (jalur PCM).")
        } catch (e: Throwable) {
            onLog("Audio tangkap gagal: ${e.javaClass.simpleName}: ${e.message}")
        } finally {
            diamkan { record?.stop() }
            record?.release()
            diamkan { encoder?.stop() }
            encoder?.release()
            merekam = false
        }
    }

    private fun bacaPenuh(record: AudioRecord, target: ByteArray): Boolean {
        var total = 0
        while (total < target.size && merekam) {
            val dibaca = record.read(target, total, target.size - total)
            if (dibaca < 0) return false
            total += dibaca
        }
        return total == target.size
    }

    private fun drainEncoder(codec: MediaCodec, info: MediaCodec.BufferInfo) {
        while (true) {
            when (val indeks = codec.dequeueOutputBuffer(info, 0)) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> return
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val format = codec.outputFormat
                    val dariPerangkat0 = OpusHeaderSintetis.dariFormat(format, "csd0")
                    val dariPerangkat1 = OpusHeaderSintetis.dariFormat(format, "csd1")
                    val pakaiSintetis = dariPerangkat0 == null
                    val baru0 = dariPerangkat0 ?: OpusHeaderSintetis.csd0(SAMPLE_RATE, CHANNEL_COUNT)
                    val baru1 = dariPerangkat1 ?: OpusHeaderSintetis.csd1()
                    synchronized(kunciCsd) {
                        csd0 = baru0
                        csd1 = baru1
                    }
                    onLog(
                        "Encoder Opus siap, csd0=${baru0.size} byte" +
                            if (pakaiSintetis) " (header sintetis dipakai)" else ""
                    )
                    kirimKonfigurasi(baru0, baru1)
                }
                else -> {
                    if (indeks < 0) return // INFO_OUTPUT_BUFFERS_CHANGED dan sejenisnya
                    val buffer = codec.getOutputBuffer(indeks)
                    val codecConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                    if (buffer != null && info.size > 0 && !codecConfig) {
                        val paket = ByteArray(info.size)
                        buffer.clear()
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        buffer.get(paket)
                        kirimAudio(paket)
                    }
                    codec.releaseOutputBuffer(indeks, false)
                }
            }
        }
    }

    private fun salin(buffer: ByteBuffer?): ByteArray? {
        if (buffer == null) return null
        // MediaCodec kadang mengembalikan ByteBuffer dengan posisi di akhir.
        // duplicate()+clear() menjamin seluruh isi csd0/csd1 tersalin,
        // bukan hanya `remaining()` yang bisa bernilai 0.
        val salinan = buffer.duplicate()
        salinan.clear()
        val hasil = ByteArray(salinan.remaining())
        salinan.get(hasil)
        return hasil
    }

    private fun kirimAudio(paketOpus: ByteArray) =
        kirimEnvelope(OsdaVoice.kontrol(OsdaVoice.AUDIO) + paketOpus)

    /** Kirim satu frame PCM 16-bit 640 byte tanpa MediaCodec (jalur utama POC). */
    private fun kirimPcm(framePcm: ByteArray) =
        kirimEnvelope(OsdaVoice.framePcm(framePcm))

    private fun kirimKonfigurasi(csd0: ByteArray, csd1: ByteArray?) =
        kirimEnvelope(OsdaVoice.konfigurasi(csd0, csd1))

    private fun kirimEnvelope(payload: ByteArray) {
        val envelope = OsdaEnvelope(
            type = OsdaMessageType.VOICE,
            senderId = pengirimId,
            payload = payload,
            sequenceNumber = urutan.getAndIncrement(),
            timestamp = System.currentTimeMillis(),
            hopLimit = 0
        )
        onPaket(envelope.encode())
    }

    // ---------------------------------------------------------------------
    // Penerima
    // ---------------------------------------------------------------------

    private fun loopPutar() {
        var track: AudioTrack? = null
        var codec: MediaCodec? = null
        var csdDigunakan: ByteArray? = null
        val mulaiMs = System.currentTimeMillis()
        var tungguDicatat = 0
        var gagalBuatDecoder = 0
        decoderRusakDicatat = false
        try {
            val audioTrack = buatAudioTrack()
            track = audioTrack
            val info = MediaCodec.BufferInfo()
            var waktu = 0L
            var plcBerturut = 0
            var decoderRusak = false

            while (berjalan) {
                // PRIORITAS: frame PCM 16-bit ditulis langsung ke AudioTrack,
                // tanpa MediaCodec. Ini jalur yang dipakai POC-05/06.
                val pcmFrame = jitterPcm.nextFrame()
                if (pcmFrame != null) {
                    plcBerturut = 0
                    tulisFramePcm(audioTrack, pcmFrame.data)
                    continue
                }

                // Sisa loop di bawah hanya untuk paket Opus (kode riset).
                val opusFrame = jitter.nextFrame()
                if (opusFrame == null) {
                    if (plcBerturut < PLC_MAKSIMAL_FRAME) {
                        plcBerturut++
                        tulisDiam(audioTrack)
                    } else {
                        Thread.sleep(FRAME_MS.toLong())
                    }
                    continue
                }

                if (decoderRusak) continue // jangan menyentuh codec yang bermasalah

                val (c0, c1) = synchronized(kunciCsd) { csd0 to csd1 }

                // PENTING (perbaikan released state): decoder dibuat TEPAT SEKALI.
                // csd0 bisa berubah tiap PTT (INFO_OUTPUT_FORMAT_CHANGED), tetapi
                // decoder TIDAK boleh dibuat ulang/di-release selama berjalan == true.
                // csdDigunakan hanya disimpan untuk log, bukan untuk membandingkan.
                val butuhDecoderBaru = codec == null

                if (butuhDecoderBaru) {
                    if (!konfigurasiDiterima) {
                        // Fallback: kalau audio sudah mengantre >2 detik tanpa csd,
                        // tetap coba decoder tanpa csd agar error terlihat di layar.
                        val adaAudio = jitter.size() > 0
                        val sudahLama = System.currentTimeMillis() - mulaiMs > 2_000L
                        if (!(adaAudio && sudahLama)) {
                            if (++tungguDicatat % 50 == 0) {
                                onLog("Menunggu csd0 (jalur Opus riset); PCM tetap diputar. antrean=${jitter.size()}")
                            }
                            Thread.sleep(20)
                            continue
                        }
                        onLog("Fallback: memakai OpusHead sintetis karena csd0 belum tiba.")
                    }

                    try {
                        val c0Aman = c0 ?: OpusHeaderSintetis.csd0(SAMPLE_RATE, CHANNEL_COUNT)
                        val c1Aman = c1 ?: OpusHeaderSintetis.csd1()
                        val baru = buatDecoder(c0Aman, c1Aman)
                        codec = baru
                        csdDigunakan = c0Aman.copyOf()
                        onLog("Decoder Opus siap, csd0=${c0Aman.size} byte" +
                            if (c0 == null) " (sintetis)" else "")
                        onLog("csd saat configure: ${csdDigunakan.size} byte (decoder tidak dibuat ulang)")
                    } catch (e: Throwable) {
                        dekodeGagal++
                        if (++gagalBuatDecoder % 5 == 1) {
                            onLog("Gagal membuat decoder Opus: ${e.javaClass.simpleName}: ${e.message}")
                        }
                        Thread.sleep(200)
                        continue
                    }
                }

                val aktif = codec
                val frame = opusFrame // sudah dipastikan tidak null di atas
                plcBerturut = 0
                val indeks = try {
                    aktif.dequeueInputBuffer(20_000L)
                } catch (e: Exception) {
                    catatKesalahanDecoder("dequeueInputBuffer", e)
                    -1
                }
                val buffer = if (indeks >= 0) {
                    try {
                        aktif.getInputBuffer(indeks)
                    } catch (e: Exception) {
                        dekodeGagal++
                        null
                    }
                } else {
                    null
                }
                if (buffer == null) {
                    if (indeks >= 0) dekodeGagal++
                } else {
                    buffer.clear()
                    buffer.put(frame.data)
                    buffer.flip()
                    try {
                        aktif.queueInputBuffer(indeks, 0, frame.data.size, waktu, 0)
                        waktu += FRAME_US
                        frameMasukDecoder++
                        if (frameMasukDecoder % 50L == 0L) onLog(statistikDekode())
                    } catch (e: Exception) {
                        catatKesalahanDecoder("queueInputBuffer", e)
                    }
                }
                // drainDecoder mengembalikan false bila decoder tidak sehat.
                // Jalur Opus dimatikan, tetapi PCM tetap diputar (utamakan POC).
                if (!drainDecoder(aktif, info, audioTrack)) {
                    decoderRusak = true
                    onLog(
                        "Jalur Opus dihentikan: decoder tidak sehat; PCM tetap diputar. " +
                            statistikDekode()
                    )
                }
            }
            onLog("Putar audio dihentikan. ${statistikDekode()} ${statistikPcm()}")
        } catch (e: Throwable) {
            onLog("Audio putar gagal: ${e.javaClass.simpleName}: ${e.message}")
        } finally {
            // Pelepasan terjadi tepat sekali di sini; tidak ada thread lain yang
            // memegang referensi `codec` selain thread playback ini.
            diamkan { codec?.stop() }
            diamkan { codec?.release() }
            diamkan { track?.stop() }
            diamkan { track?.release() }
        }
    }

    /** AudioTrack MODE_STREAM, volume penuh, sudah `play()`. Dipakai juga uji lokal. */
    private fun buatAudioTrack(untukUji: Boolean = false): AudioTrack {
        val minimum = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minimum <= 0) throw IllegalStateException("AudioTrack.getMinBufferSize = $minimum")

        // Uji lokal memakai USAGE_MEDIA agar terdengar lewat speaker/volume media;
        // jalur PTT tetap USAGE_VOICE_COMMUNICATION seperti semula.
        val atribut = AudioAttributes.Builder()
            .setUsage(
                if (untukUji) AudioAttributes.USAGE_MEDIA
                else AudioAttributes.USAGE_VOICE_COMMUNICATION
            )
            .setContentType(
                if (untukUji) AudioAttributes.CONTENT_TYPE_MUSIC
                else AudioAttributes.CONTENT_TYPE_SPEECH
            )
            .build()
        val formatAudio = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val pembangun = AudioTrack.Builder()
            .setAudioAttributes(atribut)
            .setAudioFormat(formatAudio)
            .setBufferSizeInBytes(maxOf(minimum, PCM_BYTES_PER_FRAME * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pembangun.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        }
        val track = pembangun.build()
        track.setVolume(1f)
        track.play()
        onLog(
            "AudioTrack siap: state=${track.state} playState=${track.playState} " +
                "mode=STREAM volume=1f minBuffer=$minimum " +
                "usage=${if (untukUji) "MEDIA" else "VOICE"}"
        )
        return track
    }

    /** Decoder Opus baru, dengan csd0/csd1 dipasang di format saat configure. */
    private fun buatDecoder(c0: ByteArray?, c1: ByteArray?): MediaCodec {
        val codec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS)
        try {
            val format = MediaFormat().apply {
                setString(MediaFormat.KEY_MIME, MediaFormat.MIMETYPE_AUDIO_OPUS)
                setInteger(MediaFormat.KEY_SAMPLE_RATE, SAMPLE_RATE)
                setInteger(MediaFormat.KEY_CHANNEL_COUNT, CHANNEL_COUNT)
            }
            if (c0 != null && c0.isNotEmpty()) {
                format.setByteBuffer("csd0", ByteBuffer.wrap(c0.copyOf()))
            }
            if (c1 != null && c1.isNotEmpty()) {
                format.setByteBuffer("csd1", ByteBuffer.wrap(c1.copyOf()))
            }
            codec.configure(format, null, null, 0)
            codec.start()
            return codec
        } catch (e: Throwable) {
            try {
                codec.release()
            } catch (_: Exception) {
                // Diabaikan; exception asli yang lebih penting.
            }
            throw e
        }
    }

    /** Tulis frame PCM 16-bit langsung ke AudioTrack — tanpa MediaCodec. */
    private fun tulisFramePcm(track: AudioTrack, data: ByteArray) {
        // Gain diterapkan sebelum write. Gain = 1x memakai data apa adanya.
        val gain = gainPcm
        val siapDitulis = if (gain == 1.0f) data else terapkanGain(data, gain)
        val ditulis = try {
            track.write(siapDitulis, 0, siapDitulis.size)
        } catch (e: Exception) {
            onLog(
                "AudioTrack.write (PCM fallback) gagal: " +
                    "${e.javaClass.simpleName}: ${e.message}"
            )
            return
        }
        if (ditulis < 0) {
            onLog("AudioTrack.write (PCM fallback) gagal: $ditulis")
            return
        }
        pcmFallbackDitulis += ditulis.toLong()
        framePcmDitulis++
        if (framePcmDitulis % 100L == 0L) {
            onLog(
                "PCM: ditulis=$pcmFallbackDitulis byte, gain=${gainPcm}x, " +
                    "antrean=${jitterPcm.size()}"
            )
        }
    }

    /**
     * Perbesar setiap sampel 16-bit little-endian dengan [gain], lalu clamp ke
     * Short.MIN_VALUE..Short.MAX_VALUE untuk menghindari overflow (distorsi).
     */
    private fun terapkanGain(data: ByteArray, gain: Float): ByteArray {
        val hasil = data.copyOf()
        var indeks = 0
        while (indeks + 1 < hasil.size) {
            val mentah = (hasil[indeks].toInt() and 0xFF) or
                ((hasil[indeks + 1].toInt() and 0xFF) shl 8)
            val sampel = mentah.toShort().toInt() // sign-extend 16-bit
            val diperkuat = (sampel * gain).toInt().coerceIn(
                Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()
            )
            hasil[indeks] = (diperkuat and 0xFF).toByte()
            hasil[indeks + 1] = ((diperkuat shr 8) and 0xFF).toByte()
            indeks += 2
        }
        return hasil
    }

    private fun tulisDiam(track: AudioTrack) {
        val diam = ByteArray(PCM_BYTES_PER_FRAME)
        val ditulis = try {
            track.write(diam, 0, diam.size)
        } catch (e: Exception) {
            dekodeGagal++
            onLog("AudioTrack.write (diam) gagal: ${e.javaClass.simpleName}: ${e.message}")
            return
        }
        if (ditulis < 0) {
            dekodeGagal++
            onLog("AudioTrack.write (diam) gagal: $ditulis")
        }
    }

    /**
     * Menguras output decoder ke AudioTrack.
     * `true` = masih sehat; `false` = decoder bermasalah (misalnya released state)
     * dan loopPutar harus berhenti. Error dicatat sekali saja, tidak tiap frame.
     */
    private fun drainDecoder(
        codec: MediaCodec,
        info: MediaCodec.BufferInfo,
        track: AudioTrack
    ): Boolean {
        while (true) {
            val indeks = try {
                codec.dequeueOutputBuffer(info, 2_000L)
            } catch (e: Exception) {
                catatKesalahanDecoder("dequeueOutputBuffer", e)
                return false
            }
            when (indeks) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> return true
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                else -> {
                    if (indeks < 0) continue // INFO_OUTPUT_BUFFERS_CHANGED dan sejenisnya
                    try {
                        val buffer = codec.getOutputBuffer(indeks)
                        if (buffer != null && info.size > 0) {
                            val pcm = ByteArray(info.size)
                            buffer.clear()
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            buffer.get(pcm)
                            val ditulis = track.write(pcm, 0, pcm.size)
                            if (ditulis < 0) {
                                dekodeGagal++
                                if (!decoderRusakDicatat) {
                                    decoderRusakDicatat = true
                                    onLog("AudioTrack.write (PCM) gagal: $ditulis (dicatat sekali)")
                                }
                            } else {
                                pcmDitulis++
                            }
                        }
                        codec.releaseOutputBuffer(indeks, false)
                    } catch (e: Exception) {
                        catatKesalahanDecoder("getOutputBuffer/releaseOutputBuffer", e)
                        return false
                    }
                }
            }
        }
    }

    /** Catat kegagalan decoder sekali saja; counter tetap bertambah tiap kejadian. */
    private fun catatKesalahanDecoder(lokasi: String, e: Exception) {
        dekodeGagal++
        if (!decoderRusakDicatat) {
            decoderRusakDicatat = true
            onLog(
                "Decoder $lokasi gagal (dicatat sekali): " +
                    "${e.javaClass.simpleName}: ${e.message}"
            )
        }
    }

    private fun diamkan(aksi: () -> Unit) {
        try {
            aksi()
        } catch (e: Exception) {
            onLog("Gagal membersihkan sumber daya audio: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    // ---------------------------------------------------------------------
    // Diagnostik lokal: TANPA jaringan, dipanggil dari tombol UI
    // ---------------------------------------------------------------------

    /** Nada 440 Hz selama ~1 detik langsung ke speaker. */
    fun ujiSpeaker() {
        Thread({
            var track: AudioTrack? = null
            try {
                track = buatAudioTrack(untukUji = true)
                val totalSampel = SAMPLE_RATE
                var offset = 0
                var ditulisSemua = 0
                while (offset < totalSampel) {
                    val jumlah = minOf(SAMPEL_PER_FRAME, totalSampel - offset)
                    val pcm = ByteArray(jumlah * 2)
                    for (i in 0 until jumlah) {
                        val nilai = (sin(2.0 * Math.PI * 440.0 * (offset + i) / SAMPLE_RATE) * 12000).toInt()
                        val pendek = nilai.toShort()
                        pcm[i * 2] = pendek.toByte()
                        pcm[i * 2 + 1] = (nilai shr 8).toByte()
                    }
                    val ditulis = track.write(pcm, 0, pcm.size)
                    if (ditulis < 0) throw IllegalStateException("AudioTrack.write = $ditulis")
                    offset += jumlah
                    ditulisSemua += jumlah
                }
                onLog("Uji speaker selesai: $ditulisSemua sampel 440 Hz ditulis.")
            } catch (e: Throwable) {
                onLog("Uji speaker GAGAL: ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                diamkan { track?.stop() }
                track?.release()
            }
        }, "OSDA-Uji-Speaker").apply { isDaemon = true; start() }
    }

    /**
     * Rekam ~1 detik PCM 16-bit lalu putar langsung TANPA MediaCodec.
     * Ini uji yang paling mungkin berhasil di perangkat tempat Opus gagal.
     */
    fun ujiPcmLokal() {
        if (merekam) {
            onLog("Uji PCM lokal dibatalkan: PTT sedang aktif.")
            return
        }
        Thread({
            var record: AudioRecord? = null
            var track: AudioTrack? = null
            try {
                val minimum = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                if (minimum <= 0) throw IllegalStateException("AudioRecord.getMinBufferSize = $minimum")

                val rec = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minimum, PCM_BYTES_PER_FRAME * 4)
                )
                if (rec.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException(
                        "AudioRecord gagal diinisialisasi (state=${rec.state}); " +
                            "periksa izin RECORD_AUDIO dan mikrofon yang dipakai aplikasi lain"
                    )
                }
                record = rec
                rec.startRecording()

                val frame = ByteArray(PCM_BYTES_PER_FRAME)
                val frames = mutableListOf<ByteArray>()
                for (i in 0 until JUMLAH_FRAME_UJI) {
                    if (!bacaPenuhLokal(rec, frame)) break
                    frames.add(frame.copyOf())
                }
                onLog("Uji PCM lokal: ${frames.size} frame direkam (tanpa MediaCodec).")
                if (frames.isEmpty()) throw IllegalStateException("AudioRecord tidak menghasilkan frame PCM")

                val audioTrack = buatAudioTrack(untukUji = true)
                track = audioTrack
                var ditulisSemua = 0
                for (f in frames) {
                    val ditulis = audioTrack.write(f, 0, f.size)
                    if (ditulis < 0) throw IllegalStateException("AudioTrack.write (uji PCM) = $ditulis")
                    ditulisSemua += ditulis
                }
                onLog("Uji PCM lokal SELESAI: ${frames.size} frame → $ditulisSemua byte ditulis.")
            } catch (e: Throwable) {
                onLog("Uji PCM lokal GAGAL: ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                diamkan { record?.stop() }
                record?.release()
                diamkan { track?.stop() }
                track?.release()
            }
        }, "OSDA-Uji-PCM-Lokal").apply { isDaemon = true; start() }
    }

    /** Rekam ~1 detik → encode Opus → decode Opus → putar di HP yang sama. */
    fun ujiOpusLokal() {
        if (merekam) {
            onLog("Uji Opus lokal dibatalkan: PTT sedang aktif.")
            return
        }
        Thread({
            var record: AudioRecord? = null
            var encoder: MediaCodec? = null
            var decoder: MediaCodec? = null
            var track: AudioTrack? = null
            try {
                val minimum = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                if (minimum <= 0) throw IllegalStateException("AudioRecord.getMinBufferSize = $minimum")

                val rec = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minimum, PCM_BYTES_PER_FRAME * 4)
                )
                if (rec.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException(
                        "AudioRecord gagal diinisialisasi (state=${rec.state}); " +
                            "periksa izin RECORD_AUDIO dan apakah mikrofon dipakai aplikasi lain"
                    )
                }
                record = rec

                val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS)
                encoder = enc
                val formatEnc = MediaFormat().apply {
                    setString(MediaFormat.KEY_MIME, MediaFormat.MIMETYPE_AUDIO_OPUS)
                    setInteger(MediaFormat.KEY_SAMPLE_RATE, SAMPLE_RATE)
                    setInteger(MediaFormat.KEY_CHANNEL_COUNT, CHANNEL_COUNT)
                    setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                }
                enc.configure(formatEnc, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                enc.start()
                onLog("Uji Opus lokal: encoder siap, merekam ${JUMLAH_FRAME_UJI} frame.")
                rec.startRecording()

                val paket = mutableListOf<ByteArray>()
                var c0: ByteArray? = null
                var c1: ByteArray? = null
                val pcm = ByteArray(PCM_BYTES_PER_FRAME)
                val info = MediaCodec.BufferInfo()
                var waktu = 0L

                for (frame in 0 until JUMLAH_FRAME_UJI) {
                    if (!bacaPenuhLokal(rec, pcm)) break
                    val indeks = enc.dequeueInputBuffer(50_000L)
                    if (indeks < 0) continue
                    val buffer = enc.getInputBuffer(indeks) ?: break
                    buffer.clear()
                    buffer.put(pcm)
                    buffer.flip()
                    enc.queueInputBuffer(indeks, 0, pcm.size, waktu, 0)
                    waktu += FRAME_US

                    while (true) {
                        when (val keluar = enc.dequeueOutputBuffer(info, 0)) {
                            MediaCodec.INFO_TRY_AGAIN_LATER -> break
                            MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                val f = enc.outputFormat
                                c0 = OpusHeaderSintetis.dariFormat(f, "csd0")
                                c1 = OpusHeaderSintetis.dariFormat(f, "csd1")
                            }
                            else -> {
                                if (keluar < 0) continue
                                val keluarBuffer = enc.getOutputBuffer(keluar)
                                val codecConfig =
                                    (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (keluarBuffer != null && info.size > 0 && !codecConfig) {
                                    val isi = ByteArray(info.size)
                                    keluarBuffer.clear()
                                    keluarBuffer.position(info.offset)
                                    keluarBuffer.limit(info.offset + info.size)
                                    keluarBuffer.get(isi)
                                    paket.add(isi)
                                }
                                enc.releaseOutputBuffer(keluar, false)
                            }
                        }
                    }
                }
                // INFO_OUTPUT_FORMAT_CHANGED bisa muncul setelah frame terakhir.
                // Drain sekali lagi dengan timeout agar csd0/csd1 tidak terlewat.
                while (true) {
                    when (val keluar = enc.dequeueOutputBuffer(info, 50_000L)) {
                        MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val f = enc.outputFormat
                            c0 = OpusHeaderSintetis.dariFormat(f, "csd0") ?: c0
                            c1 = OpusHeaderSintetis.dariFormat(f, "csd1") ?: c1
                        }
                        else -> if (keluar >= 0) enc.releaseOutputBuffer(keluar, false)
                    }
                }
                onLog(
                    "Uji Opus lokal: ${paket.size} packet, csd0=${c0?.size ?: 0} byte, " +
                        "csd1=${c1?.size ?: 0} byte."
                )
                if (paket.isEmpty()) throw IllegalStateException("encoder tidak menghasilkan packet Opus")

                if (c0 == null) {
                    onLog("Uji Opus lokal: perangkat tidak memberi csd0; memakai OpusHead sintetis.")
                    c0 = OpusHeaderSintetis.csd0(SAMPLE_RATE, CHANNEL_COUNT)
                }
                if (c1 == null) c1 = OpusHeaderSintetis.csd1()
                val audioTrack = buatAudioTrack(untukUji = true)
                track = audioTrack
                val dec = buatDecoder(c0, c1)
                decoder = dec

                var pcmFrame = 0
                var pts = 0L
                for (p in paket) {
                    val indeks = dec.dequeueInputBuffer(50_000L)
                    if (indeks < 0) continue
                    val buffer = dec.getInputBuffer(indeks) ?: break
                    buffer.clear()
                    buffer.put(p)
                    buffer.flip()
                    dec.queueInputBuffer(indeks, 0, p.size, pts, 0)
                    pts += FRAME_US

                    while (true) {
                        when (val keluar = dec.dequeueOutputBuffer(info, 2_000L)) {
                            MediaCodec.INFO_TRY_AGAIN_LATER -> break
                            MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                            else -> {
                                if (keluar < 0) continue
                                val keluarBuffer = dec.getOutputBuffer(keluar)
                                if (keluarBuffer != null && info.size > 0) {
                                    val pcmKeluar = ByteArray(info.size)
                                    keluarBuffer.clear()
                                    keluarBuffer.position(info.offset)
                                    keluarBuffer.limit(info.offset + info.size)
                                    keluarBuffer.get(pcmKeluar)
                                    val ditulis = audioTrack.write(pcmKeluar, 0, pcmKeluar.size)
                                    if (ditulis < 0) {
                                        throw IllegalStateException("AudioTrack.write (uji) = $ditulis")
                                    }
                                    pcmFrame++
                                }
                                dec.releaseOutputBuffer(keluar, false)
                            }
                        }
                    }
                }
                onLog(
                    "Uji Opus lokal SELESAI: ${paket.size} packet → $pcmFrame frame PCM " +
                        "dikirim ke speaker. Dengarkan apakah suara terdengar."
                )
            } catch (e: Throwable) {
                onLog("Uji Opus lokal GAGAL: ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                diamkan { decoder?.stop() }
                decoder?.release()
                diamkan { encoder?.stop() }
                encoder?.release()
                diamkan { record?.stop() }
                record?.release()
                diamkan { track?.stop() }
                track?.release()
            }
        }, "OSDA-Uji-Opus-Lokal").apply { isDaemon = true; start() }
    }

    private fun bacaPenuhLokal(record: AudioRecord, target: ByteArray): Boolean {
        var total = 0
        while (total < target.size) {
            val dibaca = record.read(target, total, target.size - total)
            if (dibaca < 0) return false
            total += dibaca
        }
        return true
    }
}
