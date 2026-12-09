import java.util.*;

/**
 * Minimum Spanning Tree pada jaringan jalan.
 * Dua cara pemakaian:
 *  - kruskalGraf / primGraf : MST pada graf jalan ASLI (semua vertex dan edge peta).
 *  - kruskal / prim         : MST pada metric closure (graf lengkap simpul kunci) dengan
 
 * Algoritma: Kruskal (Union-Find), dengan Prim sebagai pembanding.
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
        /** Metrik yang dipakai sebagai bobot (hasil Dijkstra); null jika tidak diketahui. */
        public final Dijkstra.Mode mode;
        /** Semua simpul (setelah duplikat dibuang) yang harus dicakup pohon. */
        public final List<String> simpul = new ArrayList<>();
        public final List<Sisi> sisi = new ArrayList<>();
        public double total = 0;
        public boolean terhubung;   // true jika semua simpul tergabung dalam satu pohon
        public int komponen;        // jumlah komponen; 1 jika terhubung penuh

        Hasil(String algoritma, Dijkstra.Mode mode) {
            this.algoritma = algoritma;
            this.mode = mode;
        }
    }

    // ---------- Union-Find ----------

    private static class UnionFind {
        private final Map<String, String> induk = new HashMap<>();
        private final Map<String, Integer> tinggi = new HashMap<>();

        UnionFind(Collection<String> isi) {
            for (String s : isi) { induk.put(s, s); tinggi.put(s, 0); }
        }

        boolean ada(String x) { return induk.containsKey(x); }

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

    /** Menentukan mode metrik dari semua Hasil Dijkstra; menolak pencampuran D dan W. */
    private static Dijkstra.Mode modeDari(List<String> simpul, Map<String, Dijkstra.Hasil> sp) {
        Dijkstra.Mode mode = null;
        for (String s : simpul) {
            Dijkstra.Hasil h = sp.get(s);
            if (h == null) throw new IllegalArgumentException("Hasil Dijkstra untuk " + s + " tidak tersedia");
            if (mode == null) mode = h.mode;
            else if (mode != h.mode)
                throw new IllegalArgumentException("Semua Hasil Dijkstra harus memakai mode yang sama");
        }
        return mode;
    }

    /**
     * Semua pasangan simpul yang punya lintasan pada jaringan jalan.
     *
     * Bobot = jarak terpendek a-b pada metrik yang dipilih (metric closure).
     * Untuk graf tak berarah, matriks jarak wajib simetris; karena itu d(a,b) dari
     * Dijkstra(a) dicocokkan dengan d(b,a) dari Dijkstra(b) sebelum dipakai.
     */
    private static List<Sisi> bentukSisi(List<String> simpul, Map<String, Dijkstra.Hasil> sp) {
        List<Sisi> out = new ArrayList<>();
        for (int i = 0; i < simpul.size(); i++) {
            String a = simpul.get(i);
            Dijkstra.Hasil h = sp.get(a);
            if (h == null) throw new IllegalArgumentException("Hasil Dijkstra untuk " + a + " tidak tersedia");
            for (int j = i + 1; j < simpul.size(); j++) {
                String b = simpul.get(j);
                if (!h.terjangkau(b)) continue;        // tidak ada lintasan: pasangan dilewati
                double wAB = h.dist.get(b);
                if (wAB < 0) throw new IllegalStateException("Bobot metric closure negatif: " + a + "-" + b);
                Dijkstra.Hasil hb = sp.get(b);
                if (hb != null && hb.terjangkau(a)) {
                    double wBA = hb.dist.get(a);
                    double toleransi = 1e-9 * Math.max(1.0, Math.max(Math.abs(wAB), Math.abs(wBA)));
                    if (Math.abs(wAB - wBA) > toleransi)
                        throw new IllegalStateException("Metric closure tidak simetris: "
                                + a + "->" + b + " = " + wAB + " tetapi " + b + "->" + a + " = " + wBA);
                }
                out.add(new Sisi(a, b, wAB, h.rute(b)));
            }
        }
        return out;
    }

    /**
     * Memeriksa bahwa matriks jarak benar-benar metrik pada simpul kunci:
     * non-negatif, simetris, d(v,v) = 0, dan memenuhi ketaksamaan segitiga.
     * Ini asumsi teori yang membuat MST pada metric closure bermakna.
     */
    public static boolean metrikValid(List<String> simpulAsli, Map<String, Dijkstra.Hasil> sp) {
        List<String> simpul = bersihkan(simpulAsli);
        try {
            modeDari(simpul, sp);
            for (String a : simpul) {
                Dijkstra.Hasil ha = sp.get(a);
                Double daa = ha.dist.get(a);
                if (daa == null || Math.abs(daa) > 1e-9) return false;
                for (String b : simpul) {
                    Dijkstra.Hasil hb = sp.get(b);
                    if (hb == null) return false;
                    boolean ab = ha.terjangkau(b), ba = hb.terjangkau(a);
                    if (ab != ba) return false;             // harus simetris, termasuk soal keterjangkauan
                    if (!ab) continue;

                    double dab = ha.dist.get(b), dba = hb.dist.get(a);
                    if (dab < -1e-9) return false;
                    double tol = 1e-9 * Math.max(1.0, Math.max(Math.abs(dab), Math.abs(dba)));
                    if (Math.abs(dab - dba) > tol) return false;

                    for (String c : simpul) {
                        if (!ha.terjangkau(c)) continue;
                        if (!hb.terjangkau(c)) return false;
                        // d(a,c) <= d(a,b) + d(b,c)
                        if (ha.dist.get(c) > dab + hb.dist.get(c) + tol) return false;
                    }
                }
            }
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static List<String> bersihkan(List<String> simpul) {
        if (simpul == null) throw new IllegalArgumentException("Daftar simpul kosong (null)");
        return new ArrayList<>(new LinkedHashSet<>(simpul));   // buang duplikat, urutan tetap
    }

    // ---------- Kruskal ----------

    public static Hasil kruskal(List<String> simpulAsli, Map<String, Dijkstra.Hasil> sp) {
        List<String> simpul = bersihkan(simpulAsli);
        return kruskalInti(simpul, bentukSisi(simpul, sp),
                modeDari(simpul, sp), "Kruskal");
    }

    /**
     * MST pada graf jalan ASLI (semua vertex dan edge), memakai bobot W apa adanya.
     * Dipakai untuk membandingkan total MST dengan total SPT Dijkstra pada graf yang sama.
     */
    public static Hasil kruskalGraf(GrafJalan g) {
        return kruskalInti(simpulGraf(g), sisiGraf(g), Dijkstra.Mode.BIAYA, "Kruskal graf asli");
    }

    /** Semua vertex pada peta, urut sesuai data. */
    private static List<String> simpulGraf(GrafJalan g) {
        List<String> simpul = new ArrayList<>();
        for (GrafJalan.Vertex v : g.semuaVertex()) simpul.add(v.kode);
        return bersihkan(simpul);
    }

    /** Semua edge asli peta sebagai kandidat MST, bobot W apa adanya. */
    private static List<Sisi> sisiGraf(GrafJalan g) {
        List<Sisi> kandidat = new ArrayList<>();
        for (GrafJalan.Edge e : g.daftarEdge())
            kandidat.add(new Sisi(e.dari, e.ke, e.bobotW, Arrays.asList(e.dari, e.ke)));
        return kandidat;
    }

    private static Hasil kruskalInti(List<String> simpul, List<Sisi> kandidat,
                                    Dijkstra.Mode mode, String nama) {
        // urut bobot naik; bobot kembar diurutkan menurut kode agar hasil selalu sama
        kandidat.sort(Comparator.<Sisi>comparingDouble(s -> s.bobot)
                .thenComparing(s -> s.a).thenComparing(s -> s.b));

        Hasil h = new Hasil(nama, mode);
        h.simpul.addAll(simpul);
        UnionFind uf = new UnionFind(simpul);
        int perlu = Math.max(0, simpul.size() - 1);
        for (Sisi s : kandidat) {
            if (h.sisi.size() == perlu) break;
            if (uf.gabung(s.a, s.b)) {      // diambil jika tidak membentuk siklus
                h.sisi.add(s);
                h.total += s.bobot;
            }
        }
        selesai(h);
        return h;
    }

    // ---------- Prim (pembanding) ----------

    public static Hasil prim(List<String> simpulAsli, Map<String, Dijkstra.Hasil> sp) {
        List<String> simpul = bersihkan(simpulAsli);
        return primInti(simpul, bentukSisi(simpul, sp), modeDari(simpul, sp), "Prim");
    }

    /** Prim pada graf jalan ASLI (semua vertex dan edge), bobot W apa adanya. */
    public static Hasil primGraf(GrafJalan g) {
        return primInti(simpulGraf(g), sisiGraf(g), Dijkstra.Mode.BIAYA, "Prim graf asli");
    }

    private static Hasil primInti(List<String> simpul, List<Sisi> kandidat,
                                  Dijkstra.Mode mode, String nama) {
        Hasil h = new Hasil(nama, mode);
        h.simpul.addAll(simpul);
        if (simpul.isEmpty()) { selesai(h); return h; }

        Map<String, List<Sisi>> tetangga = new HashMap<>();
        for (String s : simpul) tetangga.put(s, new ArrayList<>());
        for (Sisi s : kandidat) { tetangga.get(s.a).add(s); tetangga.get(s.b).add(s); }

        Comparator<Sisi> urut = Comparator.<Sisi>comparingDouble(s -> s.bobot)
                .thenComparing(s -> s.a).thenComparing(s -> s.b);
        Set<String> dalam = new HashSet<>();

        // Jalankan Prim per komponen, sehingga graf tak terhubung menghasilkan
        // hutan (spanning forest) yang setara dengan Kruskal, bukan hanya komponen pertama.
        for (String mulai : simpul) {
            if (dalam.contains(mulai)) continue;
            dalam.add(mulai);
            PriorityQueue<Sisi> pq = new PriorityQueue<>(urut);
            pq.addAll(tetangga.get(mulai));

            while (!pq.isEmpty()) {
                Sisi s = pq.poll();
                boolean aDalam = dalam.contains(s.a), bDalam = dalam.contains(s.b);
                if (aDalam == bDalam) continue;       // keduanya di pohon / entri tidak terpakai
                String baru = aDalam ? s.b : s.a;
                dalam.add(baru);
                h.sisi.add(s);
                h.total += s.bobot;
                pq.addAll(tetangga.get(baru));
            }
        }
        selesai(h);
        return h;
    }

    /** Menghitung komponen dari sisi yang benar-benar terpilih (bukan sekadar n - jumlah sisi). */
    private static void selesai(Hasil h) {
        UnionFind uf = new UnionFind(h.simpul);
        for (Sisi s : h.sisi) {
            if (!uf.gabung(s.a, s.b))
                throw new IllegalStateException("Hasil " + h.algoritma + " mengandung siklus");
        }
        Set<String> akar = new HashSet<>();
        for (String v : h.simpul) akar.add(uf.cari(v));
        h.komponen = Math.max(1, akar.size());
        h.terhubung = h.komponen == 1;
    }

    /** Pemeriksaan: hasil tidak mengandung siklus dan hanya memakai simpul yang dikenal. */
    public static boolean tanpaSiklus(List<String> simpul, Hasil h) {
        UnionFind uf = new UnionFind(bersihkan(simpul));
        for (Sisi s : h.sisi) {
            if (!uf.ada(s.a) || !uf.ada(s.b)) return false;
            if (!uf.gabung(s.a, s.b)) return false;
        }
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
        List<String> semua = new ArrayList<>(h.simpul);
        if (semua.isEmpty()) semua.addAll(adj.keySet());

        StringBuilder sb = new StringBuilder();
        if (semua.isEmpty()) return sb.toString();

        Set<String> lihat = new HashSet<>();
        // Akar harus simpul yang benar-benar dicakup; jika tidak, pakai simpul pertama.
        String awal = (akar != null && semua.contains(akar)) ? akar : semua.get(0);
        gambar(awal, null, "", adj, nama, lihat, sb, true);

        // Termasuk simpul terisolasi yang tidak muncul pada daftar sisi.
        for (String v : semua) {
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

    /**
     * Membuat metric closure yang sebenarnya dari graf kecil pada skenario uji:
     * jarak semua pasangan dihitung dengan Floyd-Warshall, bukan sekadar menyalin edge.
     */
    private static Map<String, Dijkstra.Hasil> buatSp(String[] simpul, Object[][] sisi) {
        int n = simpul.length;
        Map<String, Integer> indeks = new HashMap<>();
        for (int i = 0; i < n; i++) indeks.put(simpul[i], i);

        final double INF = Double.POSITIVE_INFINITY;
        double[][] d = new double[n][n];
        int[][] next = new int[n][n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(d[i], INF);
            Arrays.fill(next[i], -1);
            d[i][i] = 0.0;
            next[i][i] = i;
        }
        for (Object[] e : sisi) {
            String a = (String) e[0], b = (String) e[1];
            double w = ((Number) e[2]).doubleValue();
            Integer ia = indeks.get(a), ib = indeks.get(b);
            if (ia == null || ib == null)
                throw new IllegalArgumentException("Sisi uji memakai simpul yang tidak ada: " + a + "-" + b);
            if (w < d[ia][ib]) { d[ia][ib] = w; next[ia][ib] = ib; }
            if (w < d[ib][ia]) { d[ib][ia] = w; next[ib][ia] = ia; }
        }
        for (int k = 0; k < n; k++)
            for (int i = 0; i < n; i++)
                if (!Double.isInfinite(d[i][k]))
                    for (int j = 0; j < n; j++)
                        if (!Double.isInfinite(d[k][j])) {
                            double alt = d[i][k] + d[k][j];
                            if (alt < d[i][j]) { d[i][j] = alt; next[i][j] = next[i][k]; }
                        }

        Map<String, Dijkstra.Hasil> sp = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            Dijkstra.Hasil h = new Dijkstra.Hasil(simpul[i], Dijkstra.Mode.BIAYA);
            for (int j = 0; j < n; j++) {
                h.dist.put(simpul[j], d[i][j]);
                if (i != j && !Double.isInfinite(d[i][j])) {
                    int cur = i;
                    while (cur != j) {
                        int nx = next[cur][j];
                        if (nx < 0) throw new IllegalStateException("Rekonstruksi rute uji gagal");
                        h.prev.put(simpul[nx], simpul[cur]);
                        cur = nx;
                    }
                }
            }
            sp.put(simpul[i], h);
        }
        return sp;
    }
   
}
