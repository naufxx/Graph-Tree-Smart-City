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
}
