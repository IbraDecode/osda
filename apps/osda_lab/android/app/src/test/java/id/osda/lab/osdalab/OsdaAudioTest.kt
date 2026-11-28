package id.osda.lab.osdalab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test JVM untuk logika jitter buffer POC-05.
 *
 * Sengaja murni Kotlin: tidak ada Android, MediaCodec, AudioTrack, atau HP yang
 * terlibat. Jam disuntik supaya perilaku waktu bisa diuji tanpa `Thread.sleep`.
 * Ini BUKAN bukti bahwa audio berfungsi di perangkat.
 */
class OsdaAudioTest {

    private fun bufferUji(
        kapasitas: Int = OsdaJitterBuffer.DEFAULT_KAPASITAS,
        jam: () -> Long = { WAKTU_AWAL }
    ) = OsdaJitterBuffer(kapasitas = kapasitas, usiaMaksimalMs = USIA_MS, jam = jam)

    private fun data(nomor: Int): ByteArray = byteArrayOf(nomor.toByte(), 0x7F)

    @Test
    fun urutanNormalDikembalikanBerurutan() {
        val buffer = bufferUji()
        assertTrue(buffer.offer(1L, data(1)))
        assertTrue(buffer.offer(2L, data(2)))
        assertTrue(buffer.offer(3L, data(3)))

        assertEquals(1L, buffer.nextFrame(WAKTU_AWAL)?.sequence)
        assertEquals(2L, buffer.nextFrame(WAKTU_AWAL)?.sequence)
        assertEquals(3L, buffer.nextFrame(WAKTU_AWAL)?.sequence)
        assertEquals(null, buffer.nextFrame(WAKTU_AWAL))
        assertEquals(0, buffer.size())
        assertEquals(0, buffer.jumlahTerlambat())
        assertEquals(0, buffer.jumlahDuplikat())
        assertEquals(0, buffer.jumlahGap())
    }

    @Test
    fun duplikatDitolakDanDihitung() {
        val buffer = bufferUji()
        assertTrue(buffer.offer(7L, data(7)))
        assertFalse(buffer.offer(7L, data(7)))
        assertFalse(buffer.offer(7L, data(99)))

        assertEquals(2, buffer.jumlahDuplikat())
        assertEquals(0, buffer.jumlahTerlambat())
        assertEquals(1, buffer.size())
        assertTrue(data(7).contentEquals(buffer.nextFrame(WAKTU_AWAL)?.data ?: ByteArray(0)))
    }

    @Test
    fun paketTerlambatDibuang() {
        val buffer = bufferUji()
        assertTrue(buffer.offer(10L, data(10)))
        assertEquals(10L, buffer.nextFrame(WAKTU_AWAL)?.sequence)

        // Nomor yang sudah diputar dan nomor lebih kecil tidak boleh diputar lagi.
        assertFalse(buffer.offer(10L, data(10)))
        assertFalse(buffer.offer(9L, data(9)))
        assertEquals(2, buffer.jumlahTerlambat())
        assertEquals(0, buffer.size())
    }

    @Test
    fun kapasitasPenuhMembuangFrameTertua() {
        val buffer = bufferUji(kapasitas = 3)
        for (nomor in 1..5) {
            assertTrue(buffer.offer(nomor.toLong(), data(nomor)))
        }

        assertEquals(3, buffer.size())
        assertEquals(2, buffer.jumlahDibuang())
        assertEquals(3L, buffer.nextFrame(WAKTU_AWAL)?.sequence)
        assertEquals(4L, buffer.nextFrame(WAKTU_AWAL)?.sequence)
        assertEquals(5L, buffer.nextFrame(WAKTU_AWAL)?.sequence)
        assertTrue(buffer.kosong())
    }

    @Test
    fun gapDihitungSaatNomorTerlewatDanPlcMelewatinya() {
        var waktu = WAKTU_AWAL
        val buffer = OsdaJitterBuffer(usiaMaksimalMs = USIA_MS, jam = { waktu })
        assertTrue(buffer.offer(1L, data(1)))

        waktu = 1_010L
        assertEquals(1L, buffer.nextFrame(waktu)?.sequence) // tunggu frame 2 sampai 1130

        // Frame 4 datang belakangan; 2 dan 3 tidak pernah tiba.
        waktu = 1_080L
        assertTrue(buffer.offer(4L, data(4)))
        assertEquals(2, buffer.jumlahGap())

        // Masih dalam batas tunggu PLC → belum boleh memutar frame 4.
        assertEquals(null, buffer.nextFrame(1_100L))
        waktu = 1_130L
        assertEquals(4L, buffer.nextFrame(waktu)?.sequence)
        assertEquals(2, buffer.jumlahGap()) // tidak dihitung dua kali
    }

    @Test
    fun frameKedaluwarsaDibuangDanTidakDiputarUlang() {
        var waktu = WAKTU_AWAL
        val buffer = OsdaJitterBuffer(usiaMaksimalMs = USIA_MS, jam = { waktu })
        assertTrue(buffer.offer(1L, data(1)))

        waktu = WAKTU_AWAL + USIA_MS
        assertEquals(null, buffer.nextFrame(waktu))
        assertEquals(1, buffer.jumlahDibuang())
        assertTrue(buffer.kosong())

        assertTrue(buffer.offer(2L, data(2)))
        assertEquals(2L, buffer.nextFrame(waktu)?.sequence)
    }

    @Test
    fun dataDisalinSaatDiterima() {
        val buffer = bufferUji()
        val asli = data(5)
        assertTrue(buffer.offer(1L, asli))
        asli[0] = 0

        assertEquals(5, buffer.nextFrame(WAKTU_AWAL)?.data?.get(0)?.toInt())
    }

    private companion object {
        const val WAKTU_AWAL = 1_000L
        const val USIA_MS = OsdaJitterBuffer.DEFAULT_USIA_MAKSIMAL_MS
    }
}
