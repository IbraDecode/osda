package id.osda.lab.osdalab

/**
 * Kontrak transport OSDA sesuai ADR-0003.
 *
 * Lapisan protokol dan UI hanya boleh berbicara melalui antarmuka ini.
 * Detail vendor (Nearby Connections, Wi-Fi Aware, socket, dan sebagainya)
 * tidak boleh bocor ke sini. `peerId`/`endpointId` adalah pengenal opaque
 * yang diberikan adapter, bukan nama API vendor tertentu.
 */
interface OsdaTransport {

    /** ID perangkat lokal yang dipakai sebagai `sender_id` envelope. */
    val localDeviceId: String

    /** Mendaftarkan satu pendengar; adapter tidak boleh menyimpan Activity lebih dari satu. */
    fun setListener(listener: Listener)

    /** Mulai mencari peer di sekitar (POC-02). */
    fun discover()

    /** Mulai mengumumkan keberadaan perangkat ini (POC-02). */
    fun advertise()

    /** Minta koneksi ke peer yang sudah ditemukan (POC-03). */
    fun connect(peerId: String)

    /** Putuskan koneksi ke satu peer. */
    fun disconnect(peerId: String)

    /** Kirim satu paket envelope OSP v1 ke peer (POC-04). */
    fun send(peerId: String, packet: ByteArray)

    /** Hentikan advertising/discovery dan lepaskan semua sumber daya. */
    fun stop()

    /** Callback transport. `onStatus` opsional untuk log UI dan pesan kesalahan. */
    interface Listener {
        fun onPeerFound(peer: PeerInfo)
        fun onConnectionState(peerId: String, state: ConnectionState)
        fun onPacket(peerId: String, packet: ByteArray)
        fun onStatus(message: String) = Unit
    }
}

/** Status koneksi yang dilaporkan adapter ke lapisan atas. */
enum class ConnectionState {
    CONNECTING,
    CONNECTED,
    DISCONNECTED
}

/**
 * Kapabilitas perangkat. Semua nilai harus berasal dari negosiasi atau
 * deteksi nyata, bukan dari asumsi merek/model HP.
 */
data class DeviceCapabilities(
    val protocolVersion: Int,
    val wifiP2p: Boolean,
    val wifiAware: Boolean,
    val ble: Boolean,
    val audio: Boolean,
    val backgroundRelayRestricted: Boolean
) {
    companion object {
        /**
         * Nilai sebelum HELLO diterima. `protocolVersion = 0` berarti
         * "belum dinegosiasi", BUKAN versi protokol yang didukung.
         */
        fun unknown(): DeviceCapabilities = DeviceCapabilities(
            protocolVersion = 0,
            wifiP2p = false,
            wifiAware = false,
            ble = false,
            audio = false,
            backgroundRelayRestricted = true
        )
    }
}

/** Informasi peer yang terlihat oleh lapisan protokol/UI. */
data class PeerInfo(
    val endpointId: String,
    val displayName: String,
    val platform: String,
    val protocolVersion: Int,
    val capabilities: DeviceCapabilities
)
