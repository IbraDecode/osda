package id.osda.lab.osdalab

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID

/*
 * FORMAT SEMENTARA — BUKAN PROTOBUF FINAL.
 *
 * Ini adalah kodek OSP v1 buatan sendiri yang sengaja dibuat sederhana agar
 * bisa di-unit-test di JVM tanpa Android. Skema protobuf final masih menjadi
 * usulan (ADR-0009) dan BELUM dipakai di sini. Seluruh field mengikuti
 * dokumen konseptual specifications/protocol/v1-envelope.md, tetapi tanpa
 * security_metadata: POC ini BELUM memiliki enkripsi/autentikasi (ADR-0010).
 *
 * Semua angka big-endian. Layout:
 *   magic "OSP1" | protocol_version | string message_id | string sender_id
 *   | string destination_id | string channel_id | type | sequence_number
 *   | timestamp | hop_limit | panjang payload | payload
 * String ditulis sebagai: int panjang byte UTF-8 + byte UTF-8.
 */

private val MAGIC: ByteArray = "OSP1".toByteArray(Charsets.US_ASCII)

private fun ByteBuffer.putStringTeks(nilai: String) {
    val byteNilai = nilai.toByteArray(UTF_8)
    putInt(byteNilai.size)
    put(byteNilai)
}

private fun ByteBuffer.getStringTeks(namaField: String): String {
    val panjang = int
    require(panjang in 0..OsdaEnvelope.MAX_STRING_BYTES) {
        "Panjang $namaField di luar batas: $panjang byte"
    }
    require(panjang <= remaining()) {
        "Panjang $namaField melebihi sisa data: butuh $panjang, tersedia ${remaining()}"
    }
    val byteNilai = ByteArray(panjang)
    get(byteNilai)
    return String(byteNilai, UTF_8)
}

/** Jenis pesan yang dipakai POC. Angka mengikuti daftar konseptual OSP v1. */
object OsdaMessageType {
    const val CONNECTION = 2 // dipakai untuk HELLO/capabilities pada POC ini
    const val VOICE = 4 // paket audio/PTT POC-05/06 (belum enkripsi)
    const val MESSAGE = 5 // pesan teks uji POC-04
}

/**
 * Amplop pesan OSP v1 versi sementara (dummy format).
 *
 * Perhatikan: `payload` adalah ByteArray, jadi `equals()` data class
 * membandingkan referensi. Gunakan `contentEquals()` bila membandingkan isi.
 */
data class OsdaEnvelope(
    val protocolVersion: Int = PROTOCOL_VERSION,
    val messageId: String = UUID.randomUUID().toString(),
    val senderId: String,
    val destinationId: String = "",
    val channelId: String = "",
    val type: Int,
    val sequenceNumber: Long = 1L,
    val timestamp: Long = System.currentTimeMillis(),
    val hopLimit: Int = 2,
    val payload: ByteArray
) {
    /** Encode ke byte siap dikirim lewat [OsdaTransport.send]. */
    fun encode(): ByteArray {
        require(protocolVersion == PROTOCOL_VERSION) {
            "Versi protokol tidak didukung saat encode: $protocolVersion"
        }
        require(messageId.isNotEmpty() && messageId.toByteArray(UTF_8).size <= MAX_STRING_BYTES) {
            "message_id wajib diisi dan maksimal $MAX_STRING_BYTES byte"
        }
        require(senderId.isNotEmpty() && senderId.toByteArray(UTF_8).size <= MAX_STRING_BYTES) {
            "sender_id wajib diisi dan maksimal $MAX_STRING_BYTES byte"
        }
        require(destinationId.toByteArray(UTF_8).size <= MAX_STRING_BYTES) {
            "destination_id melebihi $MAX_STRING_BYTES byte"
        }
        require(channelId.toByteArray(UTF_8).size <= MAX_STRING_BYTES) {
            "channel_id melebihi $MAX_STRING_BYTES byte"
        }
        require(hopLimit in 0..MAX_HOP_LIMIT) { "hop_limit di luar rentang 0..$MAX_HOP_LIMIT" }
        require(payload.size <= MAX_PAYLOAD_BYTES) {
            "Payload ${payload.size} byte melebihi batas $MAX_PAYLOAD_BYTES byte"
        }

        val buffer = ByteBuffer.allocate(MAX_PACKET_BYTES).order(ByteOrder.BIG_ENDIAN)
        buffer.put(MAGIC.copyOf())
        buffer.putInt(protocolVersion)
        buffer.putStringTeks(messageId)
        buffer.putStringTeks(senderId)
        buffer.putStringTeks(destinationId)
        buffer.putStringTeks(channelId)
        buffer.putInt(type)
        buffer.putLong(sequenceNumber)
        buffer.putLong(timestamp)
        buffer.putInt(hopLimit)
        buffer.putInt(payload.size)
        buffer.put(payload)

        val ukuran = buffer.position()
        require(ukuran <= MAX_PACKET_BYTES) {
            "Paket terlalu besar: $ukuran byte > $MAX_PACKET_BYTES byte"
        }
        return buffer.array().copyOf(ukuran)
    }

    companion object {
        const val PROTOCOL_VERSION = 1
        const val MAX_PACKET_BYTES = 4096
        const val MAX_STRING_BYTES = 128
        const val MAX_HOP_LIMIT = 16

        private const val HEADER_TERKECIL = 52
        private const val HEADER_TERBESAR = HEADER_TERKECIL + 4 * (4 + MAX_STRING_BYTES)

        /** Batas payload dihitung dari header terbesar agar paket selalu <= 4096 byte. */
        val MAX_PAYLOAD_BYTES: Int = MAX_PACKET_BYTES - HEADER_TERBESAR

        /** Decode dan validasi paket. Melempar IllegalArgumentException bila tidak sah. */
        fun decode(data: ByteArray): OsdaEnvelope {
            require(data.size >= HEADER_TERKECIL) { "Paket terlalu pendek: ${data.size} byte" }
            require(data.size <= MAX_PACKET_BYTES) {
                "Paket terlalu besar: ${data.size} byte > $MAX_PACKET_BYTES byte"
            }

            val buffer = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)
            val magic = ByteArray(MAGIC.size)
            buffer.get(magic)
            require(magic.contentEquals(MAGIC)) { "Magic OSP1 tidak cocok" }

            val versi = buffer.int
            require(versi == PROTOCOL_VERSION) { "Versi protokol tidak didukung: $versi" }

            val messageId = buffer.getStringTeks("message_id")
            val senderId = buffer.getStringTeks("sender_id")
            val destinationId = buffer.getStringTeks("destination_id")
            val channelId = buffer.getStringTeks("channel_id")
            require(messageId.isNotEmpty()) { "message_id tidak boleh kosong" }
            require(senderId.isNotEmpty()) { "sender_id tidak boleh kosong" }

            val type = buffer.int
            val sequenceNumber = buffer.long
            val timestamp = buffer.long
            val hopLimit = buffer.int
            require(hopLimit in 0..MAX_HOP_LIMIT) { "hop_limit di luar rentang 0..$MAX_HOP_LIMIT" }

            val panjangPayload = buffer.int
            require(panjangPayload in 0..MAX_PAYLOAD_BYTES) {
                "Panjang payload di luar batas: $panjangPayload byte"
            }
            require(buffer.remaining() == panjangPayload) {
                "Panjang payload tidak cocok: expected $panjangPayload, tersisa ${buffer.remaining()}"
            }

            val payload = ByteArray(panjangPayload)
            buffer.get(payload)
            require(!buffer.hasRemaining()) { "Ada byte tambahan di akhir paket" }

            return OsdaEnvelope(
                protocolVersion = versi,
                messageId = messageId,
                senderId = senderId,
                destinationId = destinationId,
                channelId = channelId,
                type = type,
                sequenceNumber = sequenceNumber,
                timestamp = timestamp,
                hopLimit = hopLimit,
                payload = payload
            )
        }
    }
}

/**
 * Penolak pesan duplikat berdasarkan `message_id`, dengan kapasitas terbatas.
 * Dipakai sebelum packet diteruskan ke lapisan protokol.
 */
class OsdaDedup(private val kapasitas: Int = DEFAULT_KAPASITAS) {

    companion object {
        const val DEFAULT_KAPASITAS = 1024
    }

    init {
        require(kapasitas > 0) { "Kapasitas dedup harus positif" }
    }

    // accessOrder = true sehingga ID lama yang paling lama dipakai yang dibuang.
    private val terlihat = object : LinkedHashMap<String, Boolean>(kapasitas, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > kapasitas
    }

    /** true = pesan ini sudah pernah diterima (atau ID kosong) → harus dibuang. */
    @Synchronized
    fun isDuplicate(messageId: String): Boolean {
        if (messageId.isEmpty()) return true
        return if (terlihat.containsKey(messageId)) {
            true
        } else {
            terlihat[messageId] = true
            false
        }
    }

    @Synchronized
    fun clear() = terlihat.clear()

    @Synchronized
    fun size(): Int = terlihat.size
}
