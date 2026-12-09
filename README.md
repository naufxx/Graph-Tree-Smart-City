# Graph-Tree-Smart-City
## Smart City Route Optimization (Kota Surakarta)

Proyek kelompok Matematika Informatika: pemodelan jaringan jalan kawasan Banyuanyar sampai Pasar Gede, Surakarta, memakai Graph dan Tree dengan bahasa Java.

Algoritma yang dipakai: Dijkstra (rute berbobot minimum) dan Minimum Spanning Tree (Kruskal dan Prim). Graph disimpan dengan adjacency list.

## Anggota kelompok
| Nama | NIM | Bagian |
| --- | --- | --- |
| Fairuz Zharifah | 21116152610032 | Pengumpulan data dan pemodelan Graph |
| Nuharridha Najwa Sabrina | 21116152610052 | Pengumpulan data dan pemodelan Graph |
| Hafiz Naufal Pramudya Susanto | 21116152610035 | Dijkstra dan Main |
| Muhammad Salman Al Farizqi | 21116152610046 | MST (Mst.java) dan integrasi |

## Struktur proyek
| File | Isi |
| --- | --- |
| `Main.java` | Menu program. Semua fitur dijalankan lewat file ini. |
| `GrafJalan.java` | Membaca CSV dan menyimpan graph (adjacency list). |
| `Dijkstra.java` | Dijkstra dengan PriorityQueue, bobot jarak D atau biaya W. |
| `Mst.java` | MST Kruskal (Union-Find) dan Prim pada graph lengkap lokasi kunci. |
| `resources/vertex.csv` | Daftar 21 vertex (kode, nama, jenis, koordinat). |
| `resources/edges.csv` | Daftar 33 edge (jarak D, kepadatan C, bobot W). |

## Data
- 21 vertex: 1 rumah (V01), 10 lokasi tujuan, 10 persimpangan.
- 33 edge tidak berarah dengan bobot simetris.
- Bobot biaya perjalanan: W = D x (1 + 2 x C).
- D jarak ruas jalan (km), C kepadatan lalu lintas (0 sampai 1).
- W adalah indeks biaya gabungan, bukan jarak aktual dan bukan estimasi waktu tempuh.
- Sumber data: Google Maps, diakses 30 November dan 1 Desember 2026.

## Cara menjalankan
```bash
javac *.java
java Main            # menu interaktif
java Main --semua    # cetak semua hasil tanpa menu
```

## Menu program:
1. Tabel vertex
2. Tabel edge (D, C, W)
3. Pencarian rute
   1. Dijkstra (jarak minimum D dan biaya minimum W)
   2. Rute pada MST graf jalan (bobot W)
   3. Perbandingan Dijkstra dan MST untuk vertex asal dan tujuan
4. Dijkstra rumah ke tujuan terjauh (bandingkan D dan W)
5. Matriks biaya minimum W (rumah + 10 tujuan)
6. MST Kruskal (rumah + 10 tujuan)
7. Jalankan semua
0. Keluar

**Prim** (pembanding)
Mulai dari rumah, lalu terus menambah sisi terkecil yang menghubungkan pohon dengan simpul di luar pohon, memakai PriorityQueue.

**Kasus khusus** 
Pasangan tanpa lintasan dilewati Kalau graph tidak terhubung, hasilnya berupa hutan, dan `terhubung = false` dengan jumlah komponennya.

**Mengapa bobot W** 
MST dihitung dengan W supaya jarak dan kepadatan lalu lintas sama-sama diperhitungkan, bukan hanya jarak.
Lintasan pada MST adalah jalur di pohon rentang berbobot minimum; lintasan ini tidak selalu menjadi jalur dengan biaya minimum untuk pasangan vertex tertentu.

**Kompleksitas** 
(V simpul, E sisi pada graph lengkap):
| Algoritma | Waktu |
| --- | --- |
| Kruskal | O(E log E) |
| Prim (PriorityQueue) | O(E log V) |
| Dijkstra (PriorityQueue), sekali jalan | O((V + E) log V) |

Dijkstra dijalankan sekali dari tiap lokasi kunci untuk membentuk graph lengkap.

## Hasil pada data ini
