import java.util.*;

/**
 * Minimum Spanning Tree pada graph lengkap lokasi kunci (rumah + 10 tujuan).
 * Graph lengkap dibentuk dari hasil Dijkstra (metric closure): bobot sisi a-b adalah biaya lintasan minimum a ke b pada jaringan jalan awal. 
 * Algoritma: Kruskal
 * (Union-Find), dengan Prim sebagai pembanding.
 */
public class Mst {

    /** Satu sisi pada graph lengkap / MST, beserta rute jalan aslinya. */
    public static class Sisi {
        public final String a, b;
        public final double bobot;
        public final List<String> rute;   // urutan vertex jalan dari a ke b

        Sisi(String a, String b, double bobot, List<String> rute) {
            this.a = a; this.b = b; this.bobot = bobot; this.rute = rute;
        }
    }

    public static class Hasil {
        public final String algoritma;
        public final List<Sisi> sisi = new ArrayList<>();
        public double total = 0;
        public boolean terhubung;   // true jika semua simpul tergabung dalam satu pohon
        public int komponen;        // jumlah komponen; 1 jika terhubung penuh

        Hasil(String algoritma) { this.algoritma = algoritma; }
    }

    // ---------- Union-Find ----------

    private static class UnionFind {
        private final Map<String, String> induk = new HashMap<>();
        private final Map<String, Integer> tinggi = new HashMap<>();

        UnionFind(Collection<String> isi) {
            for (String s : isi) { induk.put(s, s); tinggi.put(s, 0); }
        }

        String cari(String x) {
            String p = induk.get(x);
            if (!p.equals(x)) { p = cari(p); induk.put(x, p); }   // path compression
            return p;
        }

        /** false jika a dan b sudah satu komponen (sisi akan membentuk siklus). */
        boolean gabung(String a, String b) {
            String ra = cari(a), rb = cari(b);
            if (ra.equals(rb)) return false;
            int ta = tinggi.get(ra), tb = tinggi.get(rb);
            if (ta < tb) induk.put(ra, rb);
            else if (ta > tb) induk.put(rb, ra);
            else { induk.put(rb, ra); tinggi.put(ra, ta + 1); }
            return true;
        }
    }

    // ---------- pembentukan graph lengkap ----------

    /** Semua pasangan simpul yang punya lintasan pada jaringan jalan. */
    private static List<Sisi> bentukSisi(List<String> simpul, Map<String, Dijkstra.Hasil> sp) {
        List<Sisi> out = new ArrayList<>();
        for (int i = 0; i < simpul.size(); i++) {
            String a = simpul.get(i);
            Dijkstra.Hasil h = sp.get(a);
            if (h == null) throw new IllegalArgumentException("Hasil Dijkstra untuk " + a + " tidak tersedia");
            for (int j = i + 1; j < simpul.size(); j++) {
                String b = simpul.get(j);
                if (!h.terjangkau(b)) continue;        // tidak ada lintasan: pasangan dilewati
                out.add(new Sisi(a, b, h.dist.get(b), h.rute(b)));
            }
        }
        return out;
    }

    private static List<String> bersihkan(List<String> simpul) {
        if (simpul == null) throw new IllegalArgumentException("Daftar simpul kosong (null)");
        return new ArrayList<>(new LinkedHashSet<>(simpul));   // buang duplikat, urutan tetap
    }

    // ---------- Kruskal ----------

    public static Hasil kruskal(List<String> simpulAsli, Map<String, Dijkstra.Hasil> sp) {
        List<String> simpul = bersihkan(simpulAsli);
        List<Sisi> kandidat = bentukSisi(simpul, sp);

        // urut bobot naik; bobot kembar diurutkan menurut kode agar hasil selalu sama
        kandidat.sort(Comparator.<Sisi>comparingDouble(s -> s.bobot)
                .thenComparing(s -> s.a).thenComparing(s -> s.b));

        Hasil h = new Hasil("Kruskal");
        UnionFind uf = new UnionFind(simpul);
        int perlu = Math.max(0, simpul.size() - 1);
        for (Sisi s : kandidat) {
            if (h.sisi.size() == perlu) break;
            if (uf.gabung(s.a, s.b)) {      // diambil jika tidak membentuk siklus
                h.sisi.add(s);
                h.total += s.bobot;
            }
        }
        selesai(h, simpul);
        return h;
    }

    // ---------- Prim (pembanding) ----------

    public static Hasil prim(List<String> simpulAsli, Map<String, Dijkstra.Hasil> sp) {
        List<String> simpul = bersihkan(simpulAsli);
        Hasil h = new Hasil("Prim");
        if (simpul.isEmpty()) { selesai(h, simpul); return h; }

        Map<String, List<Sisi>> tetangga = new HashMap<>();
        for (String s : simpul) tetangga.put(s, new ArrayList<>());
        for (Sisi s : bentukSisi(simpul, sp)) { tetangga.get(s.a).add(s); tetangga.get(s.b).add(s); }

        Comparator<Sisi> urut = Comparator.<Sisi>comparingDouble(s -> s.bobot)
                .thenComparing(s -> s.a).thenComparing(s -> s.b);
        PriorityQueue<Sisi> pq = new PriorityQueue<>(urut);
        Set<String> dalam = new HashSet<>();
        String mulai = simpul.get(0);                 // rumah (simpul pertama)
        dalam.add(mulai);
        pq.addAll(tetangga.get(mulai));

        int perlu = simpul.size() - 1;
        while (!pq.isEmpty() && h.sisi.size() < perlu) {
            Sisi s = pq.poll();
            boolean aDalam = dalam.contains(s.a), bDalam = dalam.contains(s.b);
            if (aDalam && bDalam) continue;           // kedua ujung sudah di pohon
            String baru = aDalam ? s.b : s.a;
            dalam.add(baru);
            h.sisi.add(s);
            h.total += s.bobot;
            pq.addAll(tetangga.get(baru));
        }
        selesai(h, simpul);
        return h;
    }

    private static void selesai(Hasil h, List<String> simpul) {
        h.komponen = Math.max(1, simpul.size() - h.sisi.size());
        h.terhubung = h.komponen == 1;
    }

    /** Pemeriksaan: hasil tidak mengandung siklus. */
    public static boolean tanpaSiklus(List<String> simpul, Hasil h) {
        UnionFind uf = new UnionFind(simpul);
        for (Sisi s : h.sisi) if (!uf.gabung(s.a, s.b)) return false;
        return true;
    }

        // ---------- Perbandingan Kruskal vs Prim ----------

    /** Himpunan sisi sebagai pasangan tak berarah, untuk membandingkan dua pohon. */
    private static Set<String> himpunanSisi(Hasil h) {
        Set<String> o = new TreeSet<>();
        for (Sisi s : h.sisi) o.add(s.a.compareTo(s.b) < 0 ? s.a + "-" + s.b : s.b + "-" + s.a);
        return o;
    }

    public static boolean totalSama(Hasil x, Hasil y) { return Math.abs(x.total - y.total) < 1e-9; }
    public static boolean sisiSama(Hasil x, Hasil y) { return himpunanSisi(x).equals(himpunanSisi(y)); }

    // ---------- Visualisasi pohon (teks) ----------

    /** Menggambar MST sebagai pohon berakar di 'akar'; nama boleh null. Komponen lain (jika hutan) dicetak terpisah. */
    public static String gambarPohon(Hasil h, String akar, Map<String, String> nama) {
        Map<String, List<Sisi>> adj = new LinkedHashMap<>();
        for (Sisi s : h.sisi) {
            adj.computeIfAbsent(s.a, k -> new ArrayList<>()).add(s);
            adj.computeIfAbsent(s.b, k -> new ArrayList<>()).add(s);
        }
        StringBuilder sb = new StringBuilder();
        Set<String> lihat = new HashSet<>();
        gambar(akar, null, "", adj, nama, lihat, sb, true);
        for (String v : adj.keySet()) {
            if (lihat.contains(v)) continue;
            sb.append("[komponen terpisah]\n");
            gambar(v, null, "", adj, nama, lihat, sb, true);
        }
        return sb.toString();
    }

    private static void gambar(String v, Sisi dariSisi, String awalan, Map<String, List<Sisi>> adj,
                               Map<String, String> nama, Set<String> lihat, StringBuilder sb, boolean akar) {
        lihat.add(v);
        String label = v + (nama != null && nama.get(v) != null ? " (" + nama.get(v) + ")" : "");
        if (akar) sb.append(label).append('\n');
        else sb.append(awalan).append(label).append(String.format("  [W=%.2f]", dariSisi.bobot)).append('\n');
        List<Sisi> anak = new ArrayList<>();
        for (Sisi s : adj.getOrDefault(v, Collections.emptyList()))
            if (!lihat.contains(s.a.equals(v) ? s.b : s.a)) anak.add(s);
        for (int i = 0; i < anak.size(); i++) {
            Sisi s = anak.get(i);
            String u = s.a.equals(v) ? s.b : s.a;
            if (lihat.contains(u)) continue;
            boolean akhir = (i == anak.size() - 1);
            String pref = akar ? "" : awalan.replace("+-- ", "|   ").replace("`-- ", "    ");
            gambar(u, s, pref + (akhir ? "`-- " : "+-- "), adj, nama, lihat, sb, false);
        }
    }

    // ---------- Pengujian skenario ----------

    private static Map<String, Dijkstra.Hasil> buatSp(String[] simpul, Object[][] sisi) {
        Map<String, Dijkstra.Hasil> sp = new LinkedHashMap<>();
        for (String s : simpul) {
            Dijkstra.Hasil h = new Dijkstra.Hasil(s, Dijkstra.Mode.BIAYA);
            for (String t : simpul) h.dist.put(t, t.equals(s) ? 0.0 : Double.POSITIVE_INFINITY);
            sp.put(s, h);
        }
        for (Object[] e : sisi) {
            String a = (String) e[0], b = (String) e[1];
            double w = ((Number) e[2]).doubleValue();
            sp.get(a).dist.put(b, w); sp.get(a).prev.put(b, a);
            sp.get(b).dist.put(a, w); sp.get(b).prev.put(a, b);
        }
        return sp;
    }

    private static int lulus = 0, gagal = 0;

    private static void cek(String nama, boolean ok) {
        System.out.println((ok ? "  [LULUS] " : "  [GAGAL] ") + nama);
        if (ok) lulus++; else gagal++;
    }

    private static void uji(String judul, String[] simpul, Object[][] sisi,
                            double totalDiharapkan, int sisiDiharapkan, boolean terhubungDiharapkan) {
        System.out.println(judul);
        List<String> ls = Arrays.asList(simpul);
        Map<String, Dijkstra.Hasil> sp = buatSp(simpul, sisi);
        Hasil k = kruskal(ls, sp), p = prim(ls, sp);
        cek("Kruskal: total " + totalDiharapkan + ", " + sisiDiharapkan + " sisi, terhubung=" + terhubungDiharapkan,
                Math.abs(k.total - totalDiharapkan) < 1e-9 && k.sisi.size() == sisiDiharapkan && k.terhubung == terhubungDiharapkan);
        // Prim hanya menjangkau komponen simpul pertama; dibandingkan penuh hanya jika graf terhubung
        if (terhubungDiharapkan) {
            cek("Prim: total sama dengan Kruskal", totalSama(k, p));
            cek("Prim: terhubung, " + sisiDiharapkan + " sisi", p.terhubung && p.sisi.size() == sisiDiharapkan);
        }
        cek("Kruskal tanpa siklus", tanpaSiklus(new ArrayList<>(new LinkedHashSet<>(ls)), k));
    }

    /** Menjalankan skenario uji pada graf kecil buatan; true jika semua lulus. */
    public static boolean ujiSkenario() {
        lulus = 0; gagal = 0;
        uji("Skenario 1: graf 5 simpul, jawaban dihitung tangan (siklus harus dibuang)",
                new String[]{"A", "B", "C", "D", "E"},
                new Object[][]{{"A","B",2},{"A","C",3},{"B","C",1},{"B","D",4},{"C","D",5},{"C","E",7},{"D","E",6}},
                13, 4, true);
        uji("Skenario 2: bobot kembar semua (hasil harus deterministik)",
                new String[]{"A", "B", "C", "D"},
                new Object[][]{{"A","B",1},{"A","C",1},{"A","D",1},{"B","C",1},{"B","D",1},{"C","D",1}},
                3, 3, true);
        uji("Skenario 3: graf tidak terhubung (hasil hutan, 2 komponen)",
                new String[]{"A", "B", "C", "D"},
                new Object[][]{{"A","B",1},{"C","D",2}},
                3, 2, false);
        uji("Skenario 4: satu simpul (tanpa sisi)",
                new String[]{"A"}, new Object[][]{}, 0, 0, true);
        uji("Skenario 5: simpul ganda pada daftar masukan (duplikat dibuang)",
                new String[]{"A", "B", "A"},
                new Object[][]{{"A","B",5}},
                5, 1, true);
        System.out.println("Ringkasan uji: " + lulus + " lulus, " + gagal + " gagal");
        return gagal == 0;
    }
}
