import java.util.*;

/** Dijkstra dengan PriorityQueue. Mode JARAK memakai D, mode BIAYA memakai W. */
public class Dijkstra {

    public enum Mode { JARAK, BIAYA }

    public static class Hasil {
        public final String asal;
        public final Mode mode;
        public final Map<String, Double> dist = new HashMap<>();
        public final Map<String, String> prev = new HashMap<>();

        Hasil(String asal, Mode mode) { this.asal = asal; this.mode = mode; }

        public boolean terjangkau(String v) {
            Double d = dist.get(v);
            return d != null && !d.isInfinite();
        }

        /** Urutan vertex dari asal ke tujuan, atau null jika tidak ada lintasan. */
        public List<String> rute(String tujuan) {
            if (!terjangkau(tujuan)) return null;
            LinkedList<String> r = new LinkedList<>();
            for (String v = tujuan; v != null; v = prev.get(v)) r.addFirst(v);
            return r;
        }
    }

    private static class Item implements Comparable<Item> {
        final String kode;
        final double jarak;
        Item(String kode, double jarak) { this.kode = kode; this.jarak = jarak; }
        public int compareTo(Item o) { return Double.compare(jarak, o.jarak); }
    }

    private static double bobot(GrafJalan.Edge e, Mode mode) {
        return mode == Mode.JARAK ? e.jarak : e.bobotW;
    }

    public static Hasil jalankan(GrafJalan g, String asal, Mode mode) {
        if (!g.ada(asal)) throw new IllegalArgumentException("Vertex tidak ditemukan: " + asal);

        Hasil h = new Hasil(asal, mode);
        for (GrafJalan.Vertex v : g.semuaVertex()) h.dist.put(v.kode, Double.POSITIVE_INFINITY);
        h.dist.put(asal, 0.0);

        PriorityQueue<Item> pq = new PriorityQueue<>();
        pq.add(new Item(asal, 0.0));

        while (!pq.isEmpty()) {
            Item cur = pq.poll();
            if (cur.jarak > h.dist.get(cur.kode)) continue;     // entri usang
            for (GrafJalan.Edge e : g.tetangga(cur.kode)) {
                double w = bobot(e, mode);
                if (w < 0) throw new IllegalStateException("Bobot negatif tidak diizinkan pada Dijkstra");
                double alt = cur.jarak + w;
                if (alt < h.dist.get(e.ke)) {
                    h.dist.put(e.ke, alt);
                    h.prev.put(e.ke, cur.kode);
                    pq.add(new Item(e.ke, alt));
                }
            }
        }
        return h;
    }
}
