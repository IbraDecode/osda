# OSDA Transport Abstraction

> **Status: DRAFT — abstraksi, bukan implementasi teruji.** Pseudocode Rust di bawah adalah **spesifikasi antarmuka konseptual**. Belum ada adapter yang diverifikasi di perangkat nyata. OPPO A60 belum tersambung ADB; iPhone belum tersedia.

## 1. Tujuan

OSDA Radio harus tetap berfungsi walau transport fisiknya berubah: hari ini Nearby Connections, besok Wi-Fi Direct / Wi-Fi Aware, masa depan Apple Network Framework. Karena itu aplikasi dan protokol berbicara pada **satu antarmuka transport**, bukan langsung ke API vendor.

Prinsip:

- Protokol (OSP v1) **hanya mengirim/menerima byte envelope**.
- Transport **tidak mengubah isi envelope**, termasuk payload terenkripsi.
- Adapter dapat ditambahkan tanpa mengubah lapisan aplikasi.
- Abstraksi **tidak menjanjikan** always-on mesh atau operasi background tanpa batasan OS.

## 2. Antarmuka konseptual (pseudocode Rust trait)

```rust
// Konseptual: bukan kode yang sudah dikompilasi.
#[derive(Clone, Debug)]
pub struct Peer {
    pub device_id: String,        // identitas OSDA, bukan alamat vendor
    pub capabilities: Capabilities,
}

#[derive(Clone, Debug, Default)]
pub struct Capabilities {
    pub supported_packet_bytes: usize,
    pub supports_broadcast: bool,
    pub supports_relay: bool,
    pub supports_encryption: bool,
    pub supports_wifi_aware: Option<bool>, // None = belum dicek via Android API
    pub codecs: Vec<String>,              // mis. ["opus"]
}

#[derive(Clone, Debug)]
pub struct Packet {
    pub envelope_bytes: Vec<u8>,  // byte envelope OSP v1, opaque bagi transport
}

pub trait OsdaTransport {
    /// Mulai mencari perangkat; hasil masuk lewat callback/stream `on_peer`.
    fn discover(&mut self) -> Result<(), TransportError>;

    /// Buka koneksi ke peer; negosiasi kapabilitas dilakukan sebelum kirim aplikasi.
    fn connect(&mut self, peer: &Peer) -> Result<LinkHandle, TransportError>;

    /// Tutup koneksi tertentu.
    fn disconnect(&mut self, link: &LinkHandle) -> Result<(), TransportError>;

    /// Kirim envelope ke link (atau broadcast bila link = None).
    fn send(&mut self, link: Option<&LinkHandle>, packet: Packet)
        -> Result<(), TransportError>;

    /// Terima envelope dari link aktif.
    fn receive(&mut self) -> Result<Option<Packet>, TransportError>;

    /// Kapabilitas transport yang didukung adapter ini, bukan kapabilitas peer.
    fn capabilities(&self) -> Capabilities;
}
```

> Pseudocode di atas **bukan hasil kompilasi**; nama dan signature akhir disepakati tim saat implementasi.

### 2.1 Kontrak perilaku

| Method | Kontrak (target) |
|---|---|
| `discover` | Non-blocking; menghasilkan `Peer` valid atau error. Tidak boleh menyala sendiri saat background tanpa izin OS. |
| `connect` | Wajib menyelesaikan negosiasi kapabilitas sebelum pesan aplikasi pertama. |
| `disconnect` | Menutup resource dan mengirim `DISCONNECT` bila memungkinkan. |
| `send` | Mengembalikan error bila paket melebihi `supported_packet_bytes`. |
| `receive` | Mengembalikan byte apa adanya; dekode envelope ada di lapisan protokol. |
| `capabilities` | Menyatakan apa yang **mungkin**, bukan apa yang sedang aktif. |

## 3. Adapter yang direncanakan

| Adapter | Platform | Status | Catatan |
|---|---|---|---|
| `NearbyAdapter` | Android | **Rencana / POC** | Memakai Nearby Connections <https://developers.google.com/nearby/connections>. P2P/Star/Cluster; Cluster mirip mesh tapi bukan routing otomatis. |
| `WifiDirectAdapter` | Android | **Rencana / riset** | Wi-Fi Direct <https://developer.android.com>. Perlu uji izin & kompatibilitas perangkat. |
| `WifiAwareAdapter` | Android | **Rencana / riset, belum dipastikan** | Wi-Fi Aware <https://source.android.com/docs/core/connect/wifi-aware>. **Kehadiran tidak boleh ditebak dari Wi-Fi 5**; wajib dicek lewat API Android. |
| `BleAdapter` | Android/iOS | **Rencana** | BLE untuk penemuan/kontrol daya rendah; bandwidth kecil, cocok untuk `ANNOUNCE`/kontrol. |
| `AppleNetworkAdapter` | iOS | **Masa depan, belum tervalidasi** | Apple Network Framework / TN3213 <https://developer.apple.com>. iOS lebih ketat soal background. |
| `SimulatedAdapter` | Desktop/CI | **Rencana** | Untuk unit test tanpa perangkat fisik; tidak menggantikan uji nyata. |

## 4. Negosiasi kapabilitas — contoh

Contoh **ilustratif**, bukan hasil pengukuran:

| Kapabilitas | Device A (contoh: OPPO A60 / Android 14) | Device B (contoh: perangkat Android lain) | Hasil negosiasi |
|---|---|---|---|
| `supported_packet_bytes` | 1200 (target) | 1000 (target) | **1000** — pengirim memecah payload sesuai batas terkecil. |
| `supports_broadcast` | true | true | true |
| `supports_relay` | true (Nearby Cluster) | false | **false** — jalur relay tidak dipakai untuk pasangan ini. |
| `supports_encryption` | true | true | true (E2EE wajib). |
| `supports_wifi_aware` | `None` → dicek via API | `false` | **false** — fallback ke Nearby/BLE. |
| `codecs` | `["opus"]` | `["opus"]` | `opus` dipakai. |
| `protocol_versions` | `[1]` | `[1]` | versi `1`. |

Aturan: hasil negosiasi selalu **irisan (minimum bersama)**, bukan nilai maksimum.

## 5. Fallback bila Wi-Fi Aware tidak ada

Urutan fallback yang direncanakan (dapat diubah lewat kebijakan):

1. Cek dukungan Wi-Fi Aware **lewat Android API**; jangan asumsikan dari Wi-Fi 5/802.11ac.
2. Bila tersedia dan diizinkan → coba `WifiAwareAdapter`.
3. Bila tidak tersedia / gagal → `NearbyAdapter` (POC utama).
4. Bila Nearby tidak cocok → `WifiDirectAdapter`.
5. Untuk penemuan daya rendah → `BleAdapter` (`ANNOUNCE`, kontrol).
6. Semua gagal → laporkan `NO_SUITABLE_TRANSPORT` ke UI; **jangan** berpura-pura terhubung.

> Wi-Fi 5 (802.11ac) pada OPPO A60 **tidak otomatis** berarti Wi-Fi Aware didukung. Lihat [`../../research/hardware/oppo-a60.md`](../../research/hardware/oppo-a60.md).

## 6. Batasan OS yang wajib dihormati

- **Android 12+**: pembatasan foreground service yang dimulai dari background — tidak boleh menjanjikan layanan terus aktif tanpa treatment resmi.
- **Android 14+**: izin mikrofon saat runtime wajib dicek sebelum capture audio.
- **iOS**: lebih ketat; desain tidak boleh bergantung pada background mesh/PTT tanpa verifikasi.
- Rujukan: <https://developer.android.com> (foreground service restrictions, Wi-Fi Aware, Wi-Fi Direct), <https://developer.apple.com> (Network Framework, TN3213).

## 7. Status jujur

- Abstraksi ini **bukan implementasi teruji**.
- Belum ada angka latensi/throughput yang diukur dari adapter mana pun.
- Semua angka di dokumen ini adalah **target/skon**; lihat [`../../research/benchmarks/README.md`](../../research/benchmarks/README.md).
