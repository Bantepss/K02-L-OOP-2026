# Nangor Blast

Permainan Bomberman berbasis CLI yang ditulis dengan Java untuk Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026.
Pemain mengendalikan Deeper untuk mengalahkan semua Normal Enemy dan boss, lalu mencapai pintu keluar sebelum waktu habis.
Kelompok ini mengerjakan Kelas K02, Kelompok L, dengan Map Type E: **Black Fortress**.

## REQUIREMENTS BEFORE START EVERY SESSION
- ALWAYS GIT PULL MAIN!!!
- open pull request : kasih deskripsi yang benar
- jangan pernah sekali kali git push main tanpa adanya konfirmasi ke team (akibatnya : merge conflict)
- disarankan di branchnya melakukan branching lagi sesuai dengan git best practice

## Kebutuhan
- JDK 21
- GNU Make

## Kompilasi
```bash
make build
```
Perintah ini mengompilasi seluruh file `.java` di folder `src` ke folder `build`.

## Menjalankan program
```bash
make run
```
Jalankan dari root repository, karena program membaca `config/black_fortress.txt`.
Gunakan `make clean` untuk menghapus hasil kompilasi.

## Menjalankan versi GUI (bonus B01)
```bash
make gui
```
Jendela Swing berisi menu, permainan, jeda, layar akhir, dan Map Maker. Memerlukan desktop grafis.
Versi CLI (`make run`) tetap tersedia.

Map lain dapat dimainkan di kedua versi:
```bash
make run MAP=config/custom/nama.txt
make gui MAP=config/custom/nama.txt
```

## Tampilan dan suara
Tampilan bertema pixel memakai warna ANSI 256 dan karakter blok; gunakan terminal berukuran minimal 80 x 24.
Set variabel `NO_COLOR` untuk menampilkan tanpa warna.

Efek suara (bom, Power-Up, damage, musuh kalah, menang, kalah) dan lagu latar dibuat dari kode dengan `javax.sound.sampled`,
tanpa file audio. Matikan suara dengan variabel lingkungan `NANGOR_MUTE=1`. Bila perangkat audio tidak tersedia,
suara otomatis dimatikan dan permainan tetap berjalan.

Input tanpa menekan Enter memakai mode terminal `stty`, jadi gunakan Linux atau macOS. Bila `stty` tidak tersedia,
setiap tombol harus diikuti Enter. Log permainan ditulis ke `nangorblast.log`.

## Cara bermain
Tujuan: kalahkan semua Normal Enemy, boss Cerberus lalu Altair, kemudian capai pintu keluar (`X`) sebelum
timer 300 detik habis.

| Tombol | Aksi |
|---|---|
| `W` `A` `S` `D` atau tombol panah | Bergerak |
| Spasi | Pasang bomb |
| `1` / `2` / `3` | Pilih Normal / Pumped / Remote Bomb (Remote butuh Remote Detonator) |
| `E` | Ledakkan semua Remote Bomb |
| `P` | Pause (lanjutkan, restart, atau kembali ke menu) |
| Enter | Konfirmasi pilihan menu |
| `I` `J` `K` `L` | Pemain 2: bergerak (co-op) |
| `M` / `U` | Pemain 2: pasang bomb / detonasi |
| `8` / `9` / `0` | Pemain 2: pilih Normal / Pumped / Remote Bomb |
| `Q` atau Esc | Kembali |

Simbol map: `P` player, `E` musuh, `B` boss, `X` pintu keluar, `#` dinding, `D` block yang bisa hancur,
`S` switch, `G`/`g` gate tertutup/terbuka, `L`/`!` laser trap aktif/peringatan, `o`/`O`/`@` bomb Normal/Pumped/Remote,
`*` ledakan, `+` `f` `s` `r` `h` Power-Up Bomb Up, Fire Up, Speed Up, Remote Detonator, Heart.

## Fitur bonus
- **B01 GUI:** Java Swing dengan pola MVC. Model `GameWorld`, view `GamePanel` melalui `GuiView` (`RenderPort`),
  controller `KeyController` dan menu `GameWindow`. Engine tidak berubah untuk mendukung GUI.
- **B02 Bomb Kick:** berjalan ke arah bomb menendangnya. Bomb meluncur sampai tile berikutnya terhalang
  (block, gate tertutup, bomb lain, musuh, pemain, atau batas map); fuse tetap berjalan.
- **B03 Map Maker** (di GUI): lukis tile termasuk Power-Up, validasi dengan aturan yang sama seperti permainan,
  simpan ke `config/custom/`, muat, dan langsung mainkan.
- **B04 Local Multiplayer:** mode co-op dua pemain di satu keyboard (menu "Co-op 2 Pemain"). Nyawa, bomb, dan
  Power-Up terpisah; score dan timer bersama. WIN bila seluruh boss kalah dan salah satu pemain mencapai pintu;
  LOSE bila timer habis atau kedua pemain kehabisan nyawa.
- **B05 Design Pattern:**

| Pattern | Lokasi | Alasan |
|---|---|---|
| State | `GameStateHandler` (`PlayingState`, `PausedState`, `GameOverState`, `MenuState`) | Input yang sama ditangani berbeda pada tiap kondisi permainan |
| Strategy | `AttackPattern` (4 serangan boss), `MovementStrategy` (Patrol, Chase) | Perilaku dapat ditambah tanpa mengubah `Boss` atau `NormalEnemy` |
| Factory | `BombFactory`, `PowerUpFactory` | Pembuatan objek terpusat dan terpisah dari pemakainya |
| Template Method | `GameLoopWorker` | Siklus thread sama; tiap loop hanya mengisi `tick()` |
| Adapter | `GuiView` dan `Renderer` terhadap `RenderPort`; `InputHandler` terhadap `InputPort` | Engine tidak bergantung pada CLI atau Swing |
| Singleton | `AudioPlayer` | Satu pengelola perangkat audio untuk seluruh program |

## Struktur repository
```
src/nangorblast/
  Main.java, TerminalKeyReader.java   titik masuk dan pembaca keyboard
  common/     Position, Direction, Entity
  engine/     GameEngine, GameWorld, state permainan, thread game loop, ExplosionResolver
  player/     Player
  bomb/       Normal, Pumped, Remote Bomb dan Explosion
  block/      Indestructible dan Destructible Block
  enemy/      Normal Enemy dan boss (enemy/boss)
  powerup/    Power-Up
  score/      Score
  map/        GameMap, MapLoader, MapValidator, Switch, Gate, Laser Trap
  input/      InputHandler, menu utama
  ui/         Renderer CLI
  gui/        versi Swing dan Map Maker
  audio/      efek suara dan musik
config/       file map
doc/          dokumen dan dokumentasi pendukung (PDF)
Makefile      otomatisasi kompilasi, menjalankan, dan membersihkan program
```

## Konsep OOP
- Inheritance, abstract class, dan polymorphism: `Entity`, `Bomb`, `Block`, `Enemy`, `Boss`.
- Interface: `MapPort`, `RenderPort`, `InputPort`, `AttackPattern`, `MovementStrategy`, `GameStateHandler`.
- Generics: `GameWorld.firstAt(...)` (`<T extends Entity>`) untuk mencari entity pada suatu posisi.
- Exception: `InvalidMapException`, `GameInitException`, `BombPlacementException`, `InvalidInputException`.
- Collections dan Concurrency: empat thread game loop (`InputLoop`, `EnemyLoop`, `BombMapLoop`, `RenderLoop`)
  yang berbagi satu `ReentrantLock`, ditambah `CopyOnWriteArrayList` dan `BlockingQueue`.

## Pembagian tugas

| NIM | Nama | Fokus |
|---|---|---|
| 18225074 | Farhan Izdiyad | Boss, Explosion, game loop dan konkurensi |
| 18225050 | Cakrawangsa C.A.L | Player, Bomb, Power-Up, Score |
| 18225038 | Defina Aurellia Ningsih | Normal Enemy, Block, menu dan input keyboard |
| 18225106 | Nasywa Aisyah Rahmadyah | Map, mekanisme Black Fortress, validasi map, tampilan CLI |

## Daftar fitur dan status pengerjaan

| Fitur | Penanggung jawab | Status | Catatan |
|---|---|---|---|
| F00 Inisialisasi dan restart | Farhan | Selesai | |
| F00.3 Validasi map | Nasywa | Selesai | |
| F01 Player | Caka | Selesai | |
| F02 Bomb (Normal, Pumped, Remote) | Caka | Selesai | |
| F03 Explosion | Farhan | Selesai | |
| F04 Block | Defina | Selesai | Reinforced Block tidak dipakai di Black Fortress |
| F05.2 Normal Enemy (Patrol, Chase) | Defina | Selesai | 3 Patrol dan 2 Chase; gerak Patrol/Chase dikerjakan Farhan |
| F05.3 Boss (Cerberus, Altair) | Farhan | Selesai | |
| F06 Power-Up | Caka | Selesai | |
| F07 Map Black Fortress (Switch, Gate, Laser Trap) | Nasywa | Selesai | Perbaikan layout baris 2 dan 3 oleh Farhan |
| F08 Score | Caka | Selesai | |
| F09.1 Menu utama dan input keyboard | Defina | Selesai | Pesan kesalahan input ditambahkan Farhan |
| Tampilan CLI | Nasywa | Selesai | Tampilan peringatan serangan boss ditambahkan Farhan |
| F09.2-F09.5 Game state, loop, game over, pause | Farhan | Selesai | |
| B01 GUI | Farhan | Selesai | `make gui` |
| B02 Bomb Kick | Farhan | Selesai | |
| B03 Map Maker | Farhan | Selesai | Di versi GUI |
| B04 Local Multiplayer | Farhan | Selesai | CLI dan GUI |
| B05 Design Pattern | Tim | Selesai | Lihat bagian Fitur bonus |
