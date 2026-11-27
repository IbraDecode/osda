package id.osda.lab.osdalab

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import org.json.JSONObject
import java.nio.charset.StandardCharsets.UTF_8
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * Adapter Nearby Connections untuk POC-02/03/04.
 *
 * CATATAN POC:
 * - Strategy.P2P_CLUSTER bukan routing mesh otomatis; tidak ada relay antar peer.
 * - Hanya berjalan di foreground (tidak ada foreground service / klaim background).
 * - Jalur pengiriman yang dipakai adalah reliable (sendPayload). Jalur real-time
 *   untuk audio belum diimplementasikan.
 * - Semua kapabilitas berasal dari deteksi API Android atau HELLO peer, bukan tebakan.
 */
class NearbyTransport(
    context: Context,
    override val localDeviceId: String
) : OsdaTransport {

    companion object {
        // Service ID unik untuk eksperimen laboratorium ini.
        private const val SERVICE_ID = "id.osda.lab.osdalab.poc.v1"
    }

    private val aplikasiContext = context.applicationContext
    private val client: ConnectionsClient = Nearby.getConnectionsClient(aplikasiContext)
    private var listener: OsdaTransport.Listener? = null
    private val dedup = OsdaDedup()

    // endpointId Nearby disimpan sebagai kunci; lapisan atas tidak melihat tipe ini.
    private val peerById = ConcurrentHashMap<String, PeerInfo>()
    private val namaEndpoint = ConcurrentHashMap<String, String>()
    private val tersambung = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private var advertising = false
    private var discovering = false

    private val namaPerangkatLokal: String
        get() = Build.MODEL.ifBlank { "Android" }

    private val kemampuanLokal: DeviceCapabilities by lazy { deteksiKemampuanLokal() }

    override fun setListener(listener: OsdaTransport.Listener) {
        this.listener = listener
    }

    override fun advertise() {
        val opsi = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        client.startAdvertising(namaPerangkatLokal, SERVICE_ID, lifecycleCallback, opsi)
            .addOnSuccessListener {
                advertising = true
                listener?.onStatus("Advertising aktif (P2P_CLUSTER). Kapabilitas lokal: $kemampuanLokal")
            }
            .addOnFailureListener { listener?.onStatus("Gagal memulai advertising: ${it.message}") }
    }

    override fun discover() {
        val opsi = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        client.startDiscovery(SERVICE_ID, discoveryCallback, opsi)
            .addOnSuccessListener {
                discovering = true
                listener?.onStatus("Discovery aktif (P2P_CLUSTER). Kapabilitas lokal: $kemampuanLokal")
            }
            .addOnFailureListener { listener?.onStatus("Gagal memulai discovery: ${it.message}") }
    }

    override fun connect(peerId: String) {
        if (tersambung.contains(peerId)) {
            listener?.onStatus("Sudah terhubung ke $peerId")
            return
        }
        val namaTampil = peerById[peerId]?.displayName ?: "peer"
        client.requestConnection(namaPerangkatLokal, peerId, lifecycleCallback)
            .addOnSuccessListener { listener?.onStatus("Permintaan koneksi dikirim ke $namaTampil [$peerId]") }
            .addOnFailureListener { listener?.onStatus("Gagal meminta koneksi ke $peerId: ${it.message}") }
    }

    override fun disconnect(peerId: String) {
        client.disconnectFromEndpoint(peerId)
        tersambung.remove(peerId)
        listener?.onConnectionState(peerId, ConnectionState.DISCONNECTED)
        listener?.onStatus("Koneksi ke $peerId diputus")
    }

    override fun send(peerId: String, packet: ByteArray) {
        if (!tersambung.contains(peerId)) {
            listener?.onStatus("Tidak ada koneksi aktif ke $peerId; pesan tidak dikirim")
            return
        }
        if (packet.size > OsdaEnvelope.MAX_PACKET_BYTES) {
            listener?.onStatus("Paket ${packet.size} byte melebihi batas ${OsdaEnvelope.MAX_PACKET_BYTES} byte")
            return
        }
        try {
            OsdaEnvelope.decode(packet) // validasi format sebelum diserahkan ke Nearby
        } catch (e: IllegalArgumentException) {
            listener?.onStatus("Paket bukan OSP v1 yang sah: ${e.message}")
            return
        }
        client.sendPayload(peerId, Payload.fromBytes(packet))
            .addOnFailureListener { listener?.onStatus("Gagal mengirim ke $peerId: ${it.message}") }
    }

    override fun stop() {
        tersambung.toList().forEach {
            listener?.onConnectionState(it, ConnectionState.DISCONNECTED)
        }
        tersambung.clear()
        peerById.clear()
        namaEndpoint.clear()

        client.stopAllEndpoints()
        if (advertising) {
            client.stopAdvertising() // API ini mengembalikan void, bukan Task.
            advertising = false
        }
        if (discovering) {
            client.stopDiscovery() // API ini mengembalikan void, bukan Task.
            discovering = false
        }
        listener?.onStatus("Advertising/discovery dihentikan; semua koneksi dilepas")
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            namaEndpoint[endpointId] = info.endpointName
            // Belum ada HELLO: kapabilitas dan versi masih UNKNOWN.
            val peer = PeerInfo(
                endpointId = endpointId,
                displayName = info.endpointName,
                platform = "unknown",
                protocolVersion = 0,
                capabilities = DeviceCapabilities.unknown()
            )
            peerById[endpointId] = peer
            listener?.onPeerFound(peer)
            listener?.onStatus("Peer ditemukan: ${info.endpointName} [$endpointId]")
        }

        override fun onEndpointLost(endpointId: String) {
            peerById.remove(endpointId)
            listener?.onStatus("Peer tidak lagi terlihat: $endpointId")
        }
    }

    private val lifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            namaEndpoint[endpointId] = info.endpointName
            listener?.onStatus("Ada permintaan koneksi dari ${info.endpointName}; menerima...")
            client.acceptConnection(endpointId, payloadCallback)
                .addOnSuccessListener {
                    listener?.onConnectionState(endpointId, ConnectionState.CONNECTING)
                }
                .addOnFailureListener {
                    listener?.onStatus("Gagal menerima koneksi $endpointId: ${it.message}")
                }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                tersambung.add(endpointId)
                listener?.onConnectionState(endpointId, ConnectionState.CONNECTED)
                kirimHello(endpointId)
            } else {
                tersambung.remove(endpointId)
                listener?.onConnectionState(endpointId, ConnectionState.DISCONNECTED)
                listener?.onStatus("Koneksi ke $endpointId gagal (kode ${result.status.statusCode})")
            }
        }

        override fun onDisconnected(endpointId: String) {
            tersambung.remove(endpointId)
            listener?.onConnectionState(endpointId, ConnectionState.DISCONNECTED)
            listener?.onStatus("Terputus dari $endpointId")
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val bytes = payload.asBytes() ?: return

            val envelope = try {
                OsdaEnvelope.decode(bytes)
            } catch (e: IllegalArgumentException) {
                listener?.onStatus("Paket invalid dari $endpointId: ${e.message}")
                return
            }

            // HELLO/capabilities dipakai adapter untuk melengkapi data peer.
            if (envelope.type == OsdaMessageType.CONNECTION) {
                val jsonHello = parseHello(envelope.payload)
                if (jsonHello != null) {
                    terimaHello(endpointId, envelope.senderId, jsonHello)
                    return
                }
            }

            if (dedup.isDuplicate(envelope.messageId)) {
                listener?.onStatus("message_id duplikat dari $endpointId: ${envelope.messageId}")
                return
            }
            listener?.onPacket(endpointId, bytes)
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.FAILURE) {
                listener?.onStatus("Transfer payload ${update.payloadId} gagal pada $endpointId")
            }
        }
    }

    private fun parseHello(payload: ByteArray): JSONObject? = try {
        val json = JSONObject(String(payload, UTF_8))
        if (json.optString("kind") == "hello") json else null
    } catch (e: Exception) {
        // JSON selain HELLO (atau rusak) bukan kegagalan koneksi; cukup diabaikan.
        null
    }

    private fun terimaHello(endpointId: String, pengirim: String, json: JSONObject) {
        val versi = json.optInt("protocol_version", 0)
        val platform = json.optString("platform", "unknown")
        val nama = json.optString("device_name").ifBlank { namaEndpoint[endpointId] ?: endpointId }
        val cap = json.optJSONObject("capabilities")
        val capabilities = if (cap == null) {
            DeviceCapabilities.unknown().copy(protocolVersion = versi)
        } else {
            DeviceCapabilities(
                protocolVersion = versi,
                wifiP2p = cap.optBoolean("wifi_p2p", false),
                wifiAware = cap.optBoolean("wifi_aware", false),
                ble = cap.optBoolean("ble", false),
                audio = cap.optBoolean("audio", false),
                backgroundRelayRestricted = cap.optBoolean("background_relay_restricted", true)
            )
        }

        val peer = PeerInfo(endpointId, nama, platform, versi, capabilities)
        peerById[endpointId] = peer
        listener?.onPeerFound(peer)

        if (versi != OsdaEnvelope.PROTOCOL_VERSION) {
            listener?.onStatus("Peringatan: versi protokol peer $versi berbeda; pesan mungkin diabaikan")
        } else {
            listener?.onStatus("HELLO diterima dari $nama ($pengirim, platform $platform)")
        }
    }

    private fun kirimHello(endpointId: String) {
        val caps = JSONObject()
            .put("protocol_version", kemampuanLokal.protocolVersion)
            .put("wifi_p2p", kemampuanLokal.wifiP2p)
            .put("wifi_aware", kemampuanLokal.wifiAware)
            .put("ble", kemampuanLokal.ble)
            .put("audio", kemampuanLokal.audio)
            .put("background_relay_restricted", kemampuanLokal.backgroundRelayRestricted)

        val json = JSONObject()
            .put("kind", "hello")
            .put("protocol_version", kemampuanLokal.protocolVersion)
            .put("platform", "android")
            .put("device_name", namaPerangkatLokal)
            .put("device_id", localDeviceId)
            .put("capabilities", caps)

        val paket = OsdaEnvelope(
            type = OsdaMessageType.CONNECTION,
            senderId = localDeviceId,
            destinationId = endpointId,
            payload = json.toString().toByteArray(UTF_8),
            sequenceNumber = 1L,
            hopLimit = 0
        ).encode()

        client.sendPayload(endpointId, Payload.fromBytes(paket))
            .addOnFailureListener { listener?.onStatus("Gagal mengirim HELLO ke $endpointId: ${it.message}") }
    }

    private fun deteksiKemampuanLokal(): DeviceCapabilities {
        val pm = aplikasiContext.packageManager
        // Wi-Fi Aware baru tersedia API 26+. Hasil negatif BUKAN kegagalan POC.
        val wifiAware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pm.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE)
        } else {
            false
        }
        return DeviceCapabilities(
            protocolVersion = OsdaEnvelope.PROTOCOL_VERSION,
            // Konstanta lama FEATURE_WIFI_P2P kini bernama FEATURE_WIFI_DIRECT;
            // nilai stringnya stabil sejak API 14, jadi ditulis literal agar aman di minSdk 24.
            wifiP2p = pm.hasSystemFeature("android.hardware.wifi.direct"),
            wifiAware = wifiAware,
            ble = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE),
            audio = false, // POC-05 (audio) belum diimplementasikan
            backgroundRelayRestricted = true // tidak ada foreground service
        )
    }
}
