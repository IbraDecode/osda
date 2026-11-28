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
import java.util.concurrent.atomic.AtomicLong

/**
 * Pembungkus sederhana untuk payload `VOICE` di dalam envelope OSP v1 sementara.
 *
 * Karena format final (protobuf, ADR-0009) belum diputuskan, POC ini memakai
 * 1 byte penanda di awal payload:
 *   1 = PTT ditekan, 2 = PTT dilepas, 3 = konfigurasi decoder, 16 = paket Opus.
 * Ini BUKAN lapisan keamanan dan BUKAN format final.
 */
object OsdaVoice {

    const val PTT_REQUEST: Byte = 1
    const val PTT_RELEASE: Byte = 2
    const val KONFIG: Byte = 3
    const val AUDIO: Byte = 16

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
}

/**
 * Pipeline audio eksperimen POC-05 (ADR-0007 Opus, ADR-0008 tahapan terpisah).
 *
 *   AudioRecord (PCM 16-bit 16 kHz mono, 20 ms)
 *     → MediaCodec encoder Opus ~24 kbps
 *     → callback envelope VOICE (hop_limit = 0, BELUM enkripsi)
 *     → transport (saat ini reliable, lihat keterbatasan README)
 *     → OsdaJitterBuffer (urutan + dedup + PLC sederhana)
 *     → MediaCodec decoder Opus
 *     → AudioTrack MODE_STREAM low-latency
 *
 * STATUS: kode ini BELUM diuji di perangkat. Tidak ada klaim audio/PTT berhasil.
 * Seluruh thread dibungkus try/catch supaya kegagalan audio tidak menjatuhkan
 * aktivitas yang sudah terbukti untuk teks.
 *
 * @param pengirimId dipakai sebagai `sender_id` envelope yang dibuat engine.
 * @param onPaket dipanggil untuk setiap envelope siap dikirim (sudah OSP v1).
 * @param onLog log ringkas untuk UI; TIDAK pernah mencetak isi audio.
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

        /**
         * PLC SEDERHANA: bila frame belum tersedia, pemutar menyisipkan diam
         * maksimal 10 frame (200 ms). Setelah itu berhenti menyisipkan diam agar
         * tidak memutar audio lama/hepeng terus-menerus. Ini BUKAN PLC Opus asli
         * dan bukan hasil pengukuran kualitas.
         */
        private const val PLC_MAKSIMAL_FRAME = 10
    }

    private val jitter = OsdaJitterBuffer()
    private val urutan = AtomicLong(1L)
    private val kunciCsd = Any()

    @Volatile
    private var berjalan = false

    @Volatile
    private var merekam = false

    @Volatile
    private var csd0: ByteArray? = null

    @Volatile
    private var csd1: ByteArray? = null

    @Volatile
    private var decoderAktif: MediaCodec? = null

    private var utasTangkap: Thread? = null
    private var utasPutar: Thread? = null

    /** Mulai sisi penerima. Aman dipanggil sebelum ada peer; tidak memblokir UI. */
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

    /** Hentikan kedua arah dan bersihkan semua sumber daya tanpa melempar exception. */
    fun stop() {
        stopCapture()
        berjalan = false
        utasPutar?.join(300)
        utasPutar = null
        jitter.clear()
        synchronized(kunciCsd) {
            csd0 = null
            csd1 = null
        }
    }

    fun sedangMerekam(): Boolean = merekam

    /**
     * Terima csd0/csd1 dari peer. Bila decoder sudah berjalan, konfigurasi
     * disuntikkan sebagai buffer CODEC_CONFIG; bila belum, dipakai saat configure.
     */
    fun terimaKonfigurasi(csd0Peer: ByteArray?, csd1Peer: ByteArray?) {
        if (csd0Peer == null || csd0Peer.isEmpty()) return
        synchronized(kunciCsd) {
            csd0 = csd0Peer.copyOf()
            csd1 = csd1Peer?.copyOf()
        }
        val codec = decoderAktif ?: return
        try {
            val indeks = codec.dequeueInputBuffer(50_000L)
            if (indeks < 0) return
            val buffer = codec.getInputBuffer(indeks) ?: return
            buffer.clear()
            buffer.put(csd0Peer)
            if (csd1Peer != null) buffer.put(csd1Peer)
            buffer.flip()
            codec.queueInputBuffer(
                indeks, 0, buffer.remaining(), 0L, MediaCodec.BUFFER_FLAG_CODEC_CONFIG
            )
        } catch (e: Exception) {
            onLog("Gagal menyuntik konfigurasi Opus ke decoder: ${e.javaClass.simpleName}")
        }
    }

    /** Masukkan envelope VOICE dari peer ke jitter buffer. */
    fun enqueueVoicePacket(envelope: OsdaEnvelope) =
        enqueueVoicePacket(envelope.sequenceNumber, envelope.payload)

    /** Masukkan paket Opus mentah dengan nomor urut dari envelope. */
    fun enqueueVoicePacket(sequence: Long, packet: ByteArray) {
        val opus = OsdaVoice.parseAudio(packet) ?: return
        jitter.offer(sequence, opus)
    }

    /** Ringkasan counter lokal untuk log UI; bukan metrik performa jaringan. */
    fun statistikJitter(): String =
        "jitter: antrean=${jitter.size()} late=${jitter.jumlahTerlambat()} " +
            "dup=${jitter.jumlahDuplikat()} gap=${jitter.jumlahGap()} " +
            "buang=${jitter.jumlahDibuang()}"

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
                throw IllegalStateException("AudioRecord gagal diinisialisasi")
            }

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
            record.startRecording()

            val pcm = ByteArray(PCM_BYTES_PER_FRAME)
            val info = MediaCodec.BufferInfo()
            var waktu = 0L
            while (merekam) {
                if (!bacaPenuh(record, pcm)) break
                val indeks = codec.dequeueInputBuffer(50_000L)
                if (indeks < 0) continue
                val buffer = codec.getInputBuffer(indeks) ?: break
                buffer.clear()
                buffer.put(pcm)
                buffer.flip()
                codec.queueInputBuffer(indeks, 0, pcm.size, waktu, 0)
                waktu += FRAME_US
                drainEncoder(codec, info)
            }
            onLog("Tangkap audio dihentikan.")
        } catch (e: Throwable) {
            // Gagal di perangkat tidak boleh membuat Activity mati.
            onLog(
                "Audio tangkap gagal (BELUM diuji di perangkat): " +
                    "${e.javaClass.simpleName}: ${e.message}"
            )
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
                    val baru0 = if (format.containsKey("csd0")) salin(format.getByteBuffer("csd0")) else null
                    val baru1 = if (format.containsKey("csd1")) salin(format.getByteBuffer("csd1")) else null
                    synchronized(kunciCsd) {
                        csd0 = baru0
                        csd1 = baru1
                    }
                    if (baru0 != null) kirimKonfigurasi(baru0, baru1)
                }
                MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
                else -> {
                    if (indeks >= 0) {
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
    }

    private fun salin(buffer: ByteBuffer?): ByteArray? {
        if (buffer == null) return null
        val hasil = ByteArray(buffer.remaining())
        buffer.get(hasil)
        return hasil
    }

    private fun kirimAudio(paketOpus: ByteArray) =
        kirimEnvelope(OsdaVoice.kontrol(OsdaVoice.AUDIO) + paketOpus)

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
        var decoder: MediaCodec? = null
        try {
            val minimum = AudioTrack.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (minimum <= 0) throw IllegalStateException("AudioTrack.getMinBufferSize = $minimum")

            val atribut = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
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
            val audioTrack = pembangun.build()
            track = audioTrack
            audioTrack.play()

            val codec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS)
            decoder = codec
            decoderAktif = codec
            val format = MediaFormat().apply {
                setString(MediaFormat.KEY_MIME, MediaFormat.MIMETYPE_AUDIO_OPUS)
                setInteger(MediaFormat.KEY_SAMPLE_RATE, SAMPLE_RATE)
                setInteger(MediaFormat.KEY_CHANNEL_COUNT, CHANNEL_COUNT)
            }
            val (csd0Awal, csd1Awal) = synchronized(kunciCsd) { csd0 to csd1 }
            if (csd0Awal != null) format.setByteBuffer("csd0", ByteBuffer.wrap(csd0Awal))
            if (csd1Awal != null) format.setByteBuffer("csd1", ByteBuffer.wrap(csd1Awal))
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var waktu = 0L
            var plcBerturut = 0
            while (berjalan) {
                val frame = jitter.nextFrame()
                if (frame != null) {
                    plcBerturut = 0
                    val indeks = codec.dequeueInputBuffer(20_000L)
                    if (indeks >= 0) {
                        val buffer = codec.getInputBuffer(indeks) ?: break
                        buffer.clear()
                        buffer.put(frame.data)
                        buffer.flip()
                        codec.queueInputBuffer(indeks, 0, frame.data.size, waktu, 0)
                        waktu += FRAME_US
                    }
                } else if (plcBerturut < PLC_MAKSIMAL_FRAME) {
                    // PLC sederhana: diam 20 ms, bukan mengulang audio lama.
                    plcBerturut++
                    tulisDiam(audioTrack)
                } else {
                    // Batas PLC tercapai: jangan menulis apa pun sampai audio kembali.
                    Thread.sleep(FRAME_MS.toLong())
                }
                drainDecoder(codec, info, audioTrack)
            }
            onLog("Putar audio dihentikan.")
        } catch (e: Throwable) {
            onLog(
                "Audio putar gagal (BELUM diuji di perangkat): " +
                    "${e.javaClass.simpleName}: ${e.message}"
            )
        } finally {
            decoderAktif = null
            diamkan { decoder?.stop() }
            decoder?.release()
            diamkan { track?.stop() }
            track?.release()
        }
    }

    private fun tulisDiam(track: AudioTrack) {
        val diam = ByteArray(PCM_BYTES_PER_FRAME)
        val ditulis = track.write(diam, 0, diam.size)
        if (ditulis < 0) onLog("AudioTrack.write gagal: $ditulis")
    }

    private fun drainDecoder(codec: MediaCodec, info: MediaCodec.BufferInfo, track: AudioTrack) {
        while (true) {
            when (val indeks = codec.dequeueOutputBuffer(info, 2_000L)) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> return
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
                else -> {
                    if (indeks < 0) return
                    val buffer = codec.getOutputBuffer(indeks)
                    if (buffer != null && info.size > 0) {
                        val pcm = ByteArray(info.size)
                        buffer.clear()
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        buffer.get(pcm)
                        val ditulis = track.write(pcm, 0, pcm.size)
                        if (ditulis < 0) onLog("AudioTrack.write gagal: $ditulis")
                    }
                    codec.releaseOutputBuffer(indeks, false)
                }
            }
        }
    }

    private fun diamkan(aksi: () -> Unit) {
        try {
            aksi()
        } catch (e: Exception) {
            onLog("Gagal membersihkan sumber daya audio: ${e.javaClass.simpleName}")
        }
    }
}
