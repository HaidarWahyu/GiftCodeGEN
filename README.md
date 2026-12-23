# Gift Code Store (Toko Kode Hadiah)

A demo application for buying and redeeming gift codes (game keys and balance vouchers) protected by cryptography.

| | |
|---|---|
| **Name** | Haidar Wahyu Yasari |
| **Student ID (NIM)** | F1D02410114 |
| **Repository** | https://github.com/HaidarWahyu/GiftCodeGEN |
| **Course** | Cryptography and Information Security (MKL1304132), Informatics Engineering, University of Mataram |

This is a simulation for a course assignment. It is not an official store and is not connected to Steam or any game publisher. No real payments are made, and all activation keys are samples.

The application's interface, class names, and code comments are in Indonesian. This README gives the English meaning of each label where it is needed.

## Purpose

A gift code is worth money: anyone who knows the code can use it. This project shows how to:

1. keep codes secret even if the database contents leak;
2. detect reward data that was changed directly in the database;
3. make sure each code can be redeemed only once;
4. prove that a purchase receipt is authentic.

## Features

| Tab | What it does |
|---|---|
| **Toko** (Store) | Choose a game or voucher and receive a code and a signed receipt. |
| **Tukar** (Redeem) | Enter a code to receive a game key or balance. |
| **Riwayat** (History) | View all purchases, their status, receipts, and past codes. |
| **Simulasi** (Simulation) | See the result of each cryptographic step and try four attacks. |

## Algorithms

| Need | Mechanism | Parameters |
|---|---|---|
| Codes cannot be guessed | `SecureRandom` | 16 characters from a set of 32 = 80 bits |
| Look up a code without storing its plaintext | HMAC-SHA256 | 256-bit key |
| Keep rewards and codes secret, and detect changes | AES-256-GCM | random 96-bit nonce, 128-bit tag, additional authenticated data (AAD) |
| Prove that a receipt is authentic | Ed25519 | private and public key pair |

All of them use Java's built-in cryptography library. The design choices, threat model, and key management are explained in [docs/desain.md](docs/desain.md) (in Indonesian).

## Architecture

![Architecture diagram](docs/gambar/arsitektur.png)

| Part | Classes |
|---|---|
| User interface | `App`, `MainFrame`, `PanelToko`, `PanelTukar`, `PanelRiwayat`, `PanelSimulasi` |
| Purchase and redemption flow | `LayananKode` |
| Cryptography | `PembuatKode`, `KriptoHelper`, `TandaTanganStruk`, `KunciRahasia` |
| Database | `DatabaseHelper`, `KodeDAO` |
| Data | `Hadiah` (abstract), `KunciGame`, `SaldoVoucher`, `KodeHadiah`, `Struk`, `Riwayat` |

```
src/        application code
tests/      functional, attack, and speed tests
results/    evidence of test results
docs/       design notes, diagram, and screenshots
examples/   sample input and output
database/   table schema
lib/        MySQL driver
paper/      conference paper (PDF)
```

## Requirements

- JDK 17 or later
- MySQL 8 or MariaDB, for example from XAMPP
- VS Code with the Extension Pack for Java (optional)

Versions are listed in [DEPENDENCIES.md](DEPENDENCIES.md).

## Installation and configuration

1. Download or clone this repository: `git clone https://github.com/HaidarWahyu/GiftCodeGEN.git`
2. Start MySQL. The database and tables are created automatically when the application is first opened.
3. By default, the application connects as `root` with no password at `localhost:3306` (the XAMPP default). If your setup is different, copy `db.properties.example` to `db.properties` and fill it in.

## Running the application

**With VS Code:** open this project folder directly, open `src/App.java`, then click **Run**.

**With a terminal,** from the project folder:

```
javac -encoding UTF-8 -cp "lib/*" -d bin src/*.java tests/*.java
java -cp "bin;lib/*" App
```

On Linux or macOS, replace `bin;lib/*` with `bin:lib/*`.

## User guide

**1. Buy.** In the Toko tab, select an item and click **Beli (simulasi)** (Buy). The code and receipt appear on the right. Click **Salin kode** (Copy code).

![Toko (Store) tab](docs/gambar/tab-toko.png)

**2. Redeem.** In the Tukar tab, paste the code and click **Tukar** (Redeem). Lowercase letters, spaces, and hyphens make no difference. A code is valid for 30 days and can be used only once.

![Tukar (Redeem) tab](docs/gambar/tab-tukar.png)

**3. View the history.** In the Riwayat tab, select a row to see its details. Click **Tampilkan kode** (Show code) to reveal the code. The reward is shown only after the code has been redeemed.

![Riwayat (History) tab](docs/gambar/tab-riwayat.png)

Rows such as "Petualangan Lombok" in the screenshot come from purchases made with an early version of the application, before the game list was replaced.

**4. Try the simulation.** Click **Buat kode contoh** (Create sample code) to see each cryptographic step, then click one of the attack buttons. Samples from this tab do not appear in Riwayat.

![Simulasi (Simulation) tab](docs/gambar/tab-simulasi.png)

Sample input and output are in [examples/contoh-input-output.txt](examples/contoh-input-output.txt).

## Testing

Open `tests/TesSemua.java` and click **Run**, or use a terminal after compiling:

```
java -cp "bin;lib/*" TesSemua
```

The test program creates its own test data in a separate database, `db_kode_hadiah_tes`. New results are written to `results/`, with everything combined in `results/HasilLengkap.txt`.

### Results

Run on 23 December 2026 on Windows 11 with an Intel Core Ultra 7 258V, 31.5 GB of RAM, Java 25.0.5.1, and MariaDB 10.4.32.

| Test | Covers | Result |
|---|---|---|
| `TesFungsi` (functional) | purchase, redemption, balance, history, receipts, and key files | 18 of 18 passed |
| `TesSerangan` (attacks) | wrong codes, code reuse, modified data, wrong keys, forged receipts | 15 of 15 passed |

Median time over 200 measurements, in microseconds:

| Operation | 64 B | 1 KB | 16 KB | 256 KB | 1 MB |
|---|---:|---:|---:|---:|---:|
| HMAC-SHA256 | 0.6 | 0.8 | 4.5 | 60.9 | 249.5 |
| AES-GCM encryption | 1.7 | 1.7 | 4.3 | 75.1 | 175.2 |
| AES-GCM decryption | 1.2 | 1.4 | 3.6 | 41.0 | 169.9 |
| Ed25519 signing | 366.8 | 368.2 | 377.4 | 504.3 | 1097.5 |
| Ed25519 verification | 398.5 | 383.0 | 385.0 | 491.7 | 783.9 |

Including the database, one purchase takes 3.26 ms and one redemption takes 2.43 ms (median).

The original reports are in [results/laptop-haidar](results/laptop-haidar). Timings will differ on other computers.

## Paper

The design, tests, and results are discussed in the four-page conference paper, [Design and Security Evaluation of a Gift Code System](paper/FinalProject_F1D02410114.pdf). It describes the code and results at commit `c8daf2b`.

## Key management

The `kunci/` (keys) folder is created automatically when the application is first opened and is listed in `.gitignore`. Do not upload or share it. If this folder is lost, codes that were already bought can no longer be redeemed.

## Limitations

- Keys are stored as ordinary files on the same laptop. Anyone who controls the laptop can read them.
- The database together with the `kunci/` folder is enough to reveal every code.
- The `status` column is not cryptographically protected. An attacker who can write to the database can set a code's status back to `BELUM_DIPAKAI` (unused) and use it again.
- Reward names, expiry dates, statuses, and receipt contents are not encrypted. Only the codes and the reward contents are kept secret.
- There is no login, so anyone who opens the application can view the history.
- The number of code attempts is not limited. The only protection is the length of the code, 80 random bits.

## Price sources

The real game names and prices follow regular Steam Indonesia prices in December 2026, according to [Lapakgaming](https://www.lapakgaming.com/blog/id-id/others-daftar-game-steam-winter-sale-harga-mulai-dari-9-ribuan/) and [Katadata](https://katadata.co.id/lifestyle/varia/6b24b7dea9796/35-game-diskon-steam-winter-sale-2026-terbaik-mulai-rp10-ribuan) (SteamDB data).

## Contributions and AI Assistance Disclosure

This project is based on my own idea: a game store where gift codes are bought and redeemed securely. I chose the topic and the platform (Java Swing), decided on features such as the purchase and redemption history and the real game catalogue, and limited the scope to cryptography. I also ran the application and the full test suite on my own computer, and the reports in `results/laptop-haidar/` are the unedited output of that test run.

In accordance with the course's academic integrity policy (RTM Section 11), I disclose that a generative AI assistant was used to produce the design, source code, automated tests, diagrams, and draft documentation under my direction. I take responsibility for the submitted work.
