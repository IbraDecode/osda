package id.osda.lab.osdalab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets.US_ASCII
import java.nio.charset.StandardCharsets.UTF_8

/**
 * Unit test JVM untuk kodek OSP v1 SEMENTARA.
 * Tidak ada Android, tidak ada Nearby, tidak ada perangkat fisik yang terlibat.
 */
class OsdaEnvelopeTest {

    private fun envelopeUji(
        payload: ByteArray,
        messageId: String = "m-1",
        senderId: String = "penguji-1"
    ): OsdaEnvelope = OsdaEnvelope(
        messageId = messageId,
        senderId = senderId,
        destinationId = "tujuan-1",
        channelId = "saluran-1",
        type = OsdaMessageType.MESSAGE,
        sequenceNumber = 7L,
        timestamp = 1_700_000_000_000L,
        hopLimit = 2,
        payload = payload
    )

    @Test
    fun roundTripEncodeDecode() {
        val payload = "Halo OSDA tanpa internet".toByteArray(UTF_8)
        val asli = envelopeUji(payload)

        val hasil = OsdaEnvelope.decode(asli.encode())

        assertEquals(asli.protocolVersion, hasil.protocolVersion)
        assertEquals(asli.messageId, hasil.messageId)
        assertEquals(asli.senderId, hasil.senderId)
        assertEquals(asli.destinationId, hasil.destinationId)
        assertEquals(asli.channelId, hasil.channelId)
        assertEquals(asli.type, hasil.type)
        assertEquals(asli.sequenceNumber, hasil.sequenceNumber)
        assertEquals(asli.timestamp, hasil.timestamp)
        assertEquals(asli.hopLimit, hasil.hopLimit)
        assertEquals(payload.size, hasil.payload.size)
        assertTrue(payload.contentEquals(hasil.payload))
    }

    @Test
    fun payloadKosong() {
        val hasil = OsdaEnvelope.decode(envelopeUji(ByteArray(0)).encode())

        assertTrue(hasil.payload.isEmpty())
        assertEquals("m-1", hasil.messageId)
        assertTrue(hasil.encode().size <= OsdaEnvelope.MAX_PACKET_BYTES)
    }

    @Test
    fun payloadMaksimalMasihMasukBatasPaket() {
        val payload = ByteArray(OsdaEnvelope.MAX_PAYLOAD_BYTES) { (it % 251).toByte() }
        val paket = envelopeUji(payload).encode()

        assertTrue(paket.size <= OsdaEnvelope.MAX_PACKET_BYTES)
        val hasil = OsdaEnvelope.decode(paket)
        assertEquals(OsdaEnvelope.MAX_PAYLOAD_BYTES, hasil.payload.size)
        assertTrue(payload.contentEquals(hasil.payload))

        assertThrows(IllegalArgumentException::class.java) {
            envelopeUji(ByteArray(OsdaEnvelope.MAX_PAYLOAD_BYTES + 1)).encode()
        }
    }

    @Test
    fun tolakMagicSalah() {
        val rusak = envelopeUji("x".toByteArray(UTF_8)).encode().copyOf()
        rusak[0] = 'X'.code.toByte() // "OSP1" → "XSP1"

        assertThrows(IllegalArgumentException::class.java) { OsdaEnvelope.decode(rusak) }
    }

    @Test
    fun tolakVersiSalah() {
        val rusak = envelopeUji("x".toByteArray(UTF_8)).encode().copyOf()
        // 4 byte magic diikuti 4 byte protocol_version (big-endian).
        ByteBuffer.wrap(rusak).order(ByteOrder.BIG_ENDIAN).putInt(4, 99)

        assertThrows(IllegalArgumentException::class.java) { OsdaEnvelope.decode(rusak) }
    }

    @Test
    fun tolakPanjangPayloadMelebihiBatas() {
        val rusak = paketDenganPanjangPayloadPalsu()

        assertThrows(IllegalArgumentException::class.java) { OsdaEnvelope.decode(rusak) }
    }

    @Test
    fun dedupMenolakIdSamaDanMembuangIdTertua() {
        val dedup = OsdaDedup(kapasitas = 2)

        assertFalse(dedup.isDuplicate("pesan-1"))
        assertTrue(dedup.isDuplicate("pesan-1"))
        assertFalse(dedup.isDuplicate("pesan-2"))
        assertFalse(dedup.isDuplicate("pesan-3")) // pesan-1 dibuang
        assertFalse(dedup.isDuplicate("pesan-1")) // kini dianggap baru lagi
        assertTrue(dedup.isDuplicate("pesan-3"))
        assertEquals(2, dedup.size())
        assertTrue(dedup.isDuplicate("")) // ID kosong selalu ditolak
    }

    /** Paket sah sampai field panjang payload, lalu panjangnya sengaja dibuat berlebih. */
    private fun paketDenganPanjangPayloadPalsu(): ByteArray {
        val buffer = ByteBuffer.allocate(128).order(ByteOrder.BIG_ENDIAN)
        buffer.put("OSP1".toByteArray(US_ASCII))
        buffer.putInt(OsdaEnvelope.PROTOCOL_VERSION)
        tulisString(buffer, "m-1")
        tulisString(buffer, "penguji")
        tulisString(buffer, "")
        tulisString(buffer, "")
        buffer.putInt(OsdaMessageType.MESSAGE)
        buffer.putLong(1L)
        buffer.putLong(0L)
        buffer.putInt(0)
        buffer.putInt(OsdaEnvelope.MAX_PAYLOAD_BYTES + 1) // panjang palsu
        buffer.put(byteArrayOf(1, 2, 3))
        return buffer.array().copyOf(buffer.position())
    }

    private fun tulisString(buffer: ByteBuffer, nilai: String) {
        val byteNilai = nilai.toByteArray(UTF_8)
        buffer.putInt(byteNilai.size)
        buffer.put(byteNilai)
    }
}
