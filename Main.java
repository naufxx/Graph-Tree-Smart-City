import java.io.IOException;
import java.util.*;

/**
 * Antarmuka menu.
 * Pakai:  java Main [vertex.csv] [edges.csv] [--semua]
 * Dengan --semua, seluruh hasil langsung dicetak tanpa menu.
 */
public class Main {

    static final GrafJalan g = new GrafJalan();
    static final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        String fileVertex = "resources/vertex.csv", fileEdge = "resources/edges.csv";
        boolean otomatis = false;
        int idx = 0;
        for (String a : args) {
            if (a.equals("--semua")) otomatis = true;
            else if (idx == 0) { fileVertex = a; idx++; }
            else if (idx == 1) { fileEdge = a; idx++; }
        }

        try {
            g.muat(fileVertex, fileEdge);
        } catch (IOException | RuntimeException ex) {
            System.out.println("Gagal membaca data: " + ex.getMessage());
            return;
        }
        if (g.kodeRumah() == null) {
            System.out.println("Data tidak memiliki vertex berjenis RUMAH.");
            return;
        }

        if (otomatis) {
            jalankanSemua();
            return;
        }

        while (true) {
            System.out.println("\n===== SMART CITY ROUTE OPTIMIZATION =====");
            System.out.println("1. Tabel vertex");
            System.out.println("2. Tabel edge (D, C, W)");
            System.out.println("3. Dijkstra antar dua vertex (bobot D dan W)");
            System.out.println("4. Dijkstra rumah ke tujuan terjauh (bandingkan D dan W)");
            System.out.println("5. Matriks biaya minimum W (rumah + 10 tujuan)");
            System.out.println("6. MST Kruskal (rumah + 10 tujuan)");
            System.out.println("7. Jalankan semua");
            System.out.println("8. Uji skenario MST");
            System.out.println("0. Keluar");
            String p = baca("Pilih menu: ");
            switch (p) {
                case "1": tabelVertex(); break;
                case "2": tabelEdge(); break;
                case "3": menuDijkstra(); break;
                case "4": rumahKeTerjauh(); break;
                case "5": matriksBiaya(); break;
                case "6": mst(); break;
                case "7": jalankanSemua(); break;
                case "8": ujiMst(); break;
                case "0": return;
                default: System.out.println("Pilihan tidak valid.");
            }
        }
    }

    // ---------- Input ----------

    static String baca(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return "0";
        return in.nextLine().trim().toUpperCase();
    }

    static String bacaVertex(String prompt) {
        String kode = baca(prompt);
        if (!g.ada(kode)) {
            System.out.println("Vertex tidak ditemukan: " + kode);
            return null;
        }
        return kode;
    }

    // ---------- Tabel ----------

    static String potong(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "~"; }

    static void tabelVertex() {
        System.out.println("\n=== TABEL VERTEX ===");
        System.out.printf("%-5s %-50s %-13s %s%n", "Kode", "Nama", "Jenis", "Koordinat");
        for (GrafJalan.Vertex v : g.semuaVertex()) {
            System.out.printf("%-5s %-50s %-13s %s%n", v.kode, potong(v.nama, 50), v.jenis, v.koordinat);
        }
        System.out.println("Jumlah vertex: " + g.semuaVertex().size());
    }

    static void tabelEdge() {
        System.out.println("\n=== TABEL EDGE ===");
        System.out.printf("%-4s %-5s %-5s %9s %12s %9s%n", "No", "Dari", "Ke", "D (km)", "C (0-1)", "W");
        int no = 1;
        for (GrafJalan.Edge e : g.daftarEdge()) {
            System.out.printf("%-4d %-5s %-5s %9.2f %12.2f %9.2f%n", no++, e.dari, e.ke, e.jarak, e.kepadatan, e.bobotW);
        }
        System.out.println("Jumlah edge: " + g.daftarEdge().size());
        System.out.println("W = D x (1 + 2C), indeks biaya perjalanan gabungan (bukan km, bukan waktu).");
    }

    // ---------- Dijkstra ----------

    static void cetakRute(String label, Dijkstra.Hasil h, String tujuan) {
        System.out.println(label);
        List<String> r = h.rute(tujuan);
        if (r == null) {
            System.out.println("  Tidak ada lintasan dari " + h.asal + " ke " + tujuan + ".");
            return;
        }
        double[] t = g.totalRute(r);
        System.out.println("  Rute    : " + String.join(" -> ", r));
        System.out.printf("  Total D : %.2f km%n", t[0]);
        System.out.printf("  Total W : %.2f%n", t[1]);
    }

    static void bandingkan(String asal, String tujuan) {
        System.out.println("\n--- " + asal + " (" + g.getVertex(asal).nama + ") ke "
                + tujuan + " (" + g.getVertex(tujuan).nama + ") ---");
        Dijkstra.Hasil hd = Dijkstra.jalankan(g, asal, Dijkstra.Mode.JARAK);
        Dijkstra.Hasil hw = Dijkstra.jalankan(g, asal, Dijkstra.Mode.BIAYA);
        cetakRute("[1] Berdasarkan jarak D", hd, tujuan);
        cetakRute("[2] Berdasarkan biaya W", hw, tujuan);
        List<String> rd = hd.rute(tujuan), rw = hw.rute(tujuan);
        if (rd != null && rw != null) {
            System.out.println(rd.equals(rw)
                    ? "Kesimpulan: rute berdasarkan D dan W sama."
                    : "Kesimpulan: rute berbeda, kepadatan lalu lintas mengubah rute terbaik.");
        }
    }

    static void menuDijkstra() {
        String asal = bacaVertex("Vertex asal   (mis. V01): ");
        if (asal == null) return;
        String tujuan = bacaVertex("Vertex tujuan (mis. V05): ");
        if (tujuan == null) return;
        bandingkan(asal, tujuan);
    }

    static void rumahKeTerjauh() {
        String rumah = g.kodeRumah();
        Dijkstra.Hasil hw = Dijkstra.jalankan(g, rumah, Dijkstra.Mode.BIAYA);
        String terjauh = null;
        for (String t : g.kodeTujuan()) {
            if (!hw.terjangkau(t)) continue;
            if (terjauh == null || hw.dist.get(t) > hw.dist.get(terjauh)) terjauh = t;
        }
        System.out.println("\n=== DIJKSTRA RUMAH KE TUJUAN TERJAUH (berdasarkan W) ===");
        if (terjauh == null) {
            System.out.println("Tidak ada tujuan yang terjangkau dari rumah.");
            return;
        }
        bandingkan(rumah, terjauh);
    }

    // ---------- Metric closure & MST ----------

       static List<String> simpulMst() {
        List<String> s = new ArrayList<>();
        s.add(g.kodeRumah());
        s.addAll(g.kodeTujuan());
        return s;
    }

    static Map<String, Dijkstra.Hasil> hitungSpW(List<String> simpul) {
        Map<String, Dijkstra.Hasil> sp = new LinkedHashMap<>();
        for (String s : simpul) sp.put(s, Dijkstra.jalankan(g, s, Dijkstra.Mode.BIAYA));
        return sp;
    }

    static void matriksBiaya() {
        List<String> simpul = simpulMst();
        Map<String, Dijkstra.Hasil> sp = hitungSpW(simpul);
        System.out.println("\n=== MATRIKS BIAYA MINIMUM W (metric closure) ===");
        System.out.printf("%-6s", "");
        for (String b : simpul) System.out.printf("%8s", b);
        System.out.println();
        for (String a : simpul) {
            System.out.printf("%-6s", a);
            for (String b : simpul) {
                if (sp.get(a).terjangkau(b)) System.out.printf("%8.2f", sp.get(a).dist.get(b));
                else System.out.printf("%8s", "-");
            }
            System.out.println();
        }
    }

        static void mst() {
        List<String> simpul = simpulMst();
        Map<String, Dijkstra.Hasil> sp = hitungSpW(simpul);
        Mst.Hasil h = Mst.kruskal(simpul, sp);
        Mst.Hasil p = Mst.prim(simpul, sp);

        System.out.println("\n=== MST KRUSKAL (rumah + " + (simpul.size() - 1) + " tujuan, bobot W) ===");
        int no = 1;
        for (Mst.Sisi s : h.sisi) {
            System.out.printf("%2d. %s - %s  W = %.2f%n", no++, s.a, s.b, s.bobot);
            System.out.println("    " + potong(g.getVertex(s.a).nama, 40) + " <-> " + potong(g.getVertex(s.b).nama, 40));
            System.out.println("    lintasan jalan: " + String.join(" -> ", s.rute));
        }
        System.out.println("\nJumlah edge : " + h.sisi.size() + " (seharusnya " + (simpul.size() - 1) + ")");
        System.out.printf("Total bobot : %.2f%n", h.total);
        if (!h.terhubung) {
            System.out.println("Peringatan: graf tidak terhubung penuh, hasil berupa hutan (bukan satu pohon).");
        }

        System.out.println("\n=== PERBANDINGAN KRUSKAL DAN PRIM ===");
        System.out.printf("Kruskal : %d edge, total W = %.2f%n", h.sisi.size(), h.total);
        System.out.printf("Prim    : %d edge, total W = %.2f%n", p.sisi.size(), p.total);
        System.out.println("Total sama      : " + (Mst.totalSama(h, p) ? "ya" : "TIDAK"));
        System.out.println("Himpunan edge   : " + (Mst.sisiSama(h, p) ? "sama" : "berbeda (mungkin akibat bobot kembar)"));
        System.out.println("Bebas siklus    : " + (Mst.tanpaSiklus(simpul, h) && Mst.tanpaSiklus(simpul, p) ? "ya" : "TIDAK"));

        Map<String, String> nama = new HashMap<>();
        for (String s : simpul) nama.put(s, potong(g.getVertex(s).nama, 30));
        System.out.println("\n=== VISUALISASI MST (akar: rumah) ===");
        System.out.print(Mst.gambarPohon(h, simpul.get(0), nama));
    }

    static void ujiMst() {
        System.out.println("\n=== PENGUJIAN SKENARIO MST ===");
        boolean ok = Mst.ujiSkenario();
        System.out.println(ok ? "Semua skenario lulus." : "Ada skenario yang gagal.");
    }

        static void jalankanSemua() {
        tabelVertex();
        tabelEdge();
        rumahKeTerjauh();
        matriksBiaya();
        mst();
        ujiMst();
    }
}
