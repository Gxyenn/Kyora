# Catatan Pembaruan Chat & Riwayat

Ringkasan pembaruan terbaru pada aplikasi Kyora:

- **Popup Chat Mengambang (`FloatingChatPopupOverlay`)**: Diaktifkan lewat Pengaturan di Chat Manager, tampil saat berada di luar layar chat/tonton/login/profil, dengan titik indikator serta jumlah pesan belum dibaca untuk Global, Pribadi, dan Info/Pengumuman.
- **Tombol Kembali ke Bawah (`ChatScrollBottomButton`)**: Komposabel tingkat atas di `ChatUi.kt` agar pemanggilan dari `ChatScreen`, `GlobalChatScreen`, dan `FloatingChatPopup` tidak bentrok dengan receiver `ColumnScope.AnimatedVisibility`.
- **Kutipan Balasan & Kartu Riwayat**: Penyesuaian sorotan ulang (`sorotToken`) dan tampilan poster kartu riwayat di `LibraryScreens.kt`.
- **Edge Function & Skema DB**: Sinkronisasi otomatis skema (`SKEMA_SYNC` + migrasi `20261208_kyora_schema_sync.sql`), limit panjang pesan `#img`/`#imgs`, serta pelengkapan `reply_preview` & `unread`.
