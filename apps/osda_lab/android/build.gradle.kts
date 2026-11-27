// Deklarasi plugin di root agar modul :app cukup menyebut id tanpa versi.
// Tidak ada plugin Flutter di sini.
plugins {
    id("com.android.application") apply false
    id("org.jetbrains.kotlin.android") apply false
}
