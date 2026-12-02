package com.kyora.app.push

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue

/** Keadaan percakapan yang sedang dilihat, dipakai bersama layar chat dan penerima push. */
object ChatAktif {
    /** Id lawan bicara yang percakapannya sedang tampil di depan; kosong bila tidak ada. */
    @Volatile
    var peer: String = ""

    /** Id room Chat Global yang sedang dilihat; kosong bila tidak ada. */
    @Volatile
    var room: String = ""

    /** Naik setiap ada push chat masuk, supaya layar yang terbuka langsung memuat ulang. */
    var sinyal by mutableLongStateOf(0L)
        private set

    fun kabari() {
        sinyal = System.currentTimeMillis()
    }
}
