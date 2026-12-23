-- Tabel dibuat otomatis oleh DatabaseHelper saat aplikasi pertama kali dijalankan.
-- Kode asli tidak disimpan sebagai teks biasa. Yang disimpan adalah sidiknya (HMAC-SHA256)
-- untuk pencarian, dan versi terenkripsinya (AES-GCM) untuk ditampilkan di tab Riwayat.

CREATE TABLE IF NOT EXISTS kode_hadiah (
    id_kode            INT AUTO_INCREMENT PRIMARY KEY,
    sidik_kode         CHAR(64)       NOT NULL UNIQUE,
    nama_hadiah        VARCHAR(100)   NOT NULL,
    nonce              VARBINARY(12)  NOT NULL,
    hadiah_terenkripsi VARBINARY(512) NOT NULL,
    kedaluwarsa        BIGINT         NOT NULL COMMENT 'detik sejak 1970 (epoch)',
    status             ENUM('BELUM_DIPAKAI', 'SUDAH_DIPAKAI') NOT NULL DEFAULT 'BELUM_DIPAKAI',
    waktu_beli         TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    waktu_tukar        DATETIME       NULL,
    nonce_kode         VARBINARY(12)  NULL,
    kode_terenkripsi   VARBINARY(64)  NULL,
    simulasi           BOOLEAN        NOT NULL DEFAULT FALSE COMMENT 'dibuat dari tab Simulasi'
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS struk (
    id_struk     CHAR(36)     PRIMARY KEY,
    id_kode      INT          NOT NULL,
    isi_struk    TEXT         NOT NULL,
    tanda_tangan VARCHAR(100) NOT NULL,
    FOREIGN KEY (id_kode) REFERENCES kode_hadiah (id_kode)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
