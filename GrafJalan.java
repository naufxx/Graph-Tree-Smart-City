import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * GRAFJALAN SEMENTARA: hanya untuk menguji Mst.java.
 * Jangan di-commit jika GrafJalan.java asli sudah ada di repo.
 * Membaca CSV Excel (pemisah koma atau titik koma, tanda kutip, BOM, baris kosong).
 */
public class GrafJalan {

    public static class Vertex {
        public final String kode, nama, jenis, koordinat;
        Vertex(String k, String n, String j, String c) { kode = k; nama = n; jenis = j; koordinat = c; }
    }

    public static class Edge {
        public final String dari, ke;
        public final double jarak, kepadatan, bobotW;
        Edge(String d, String k, double j, double c, double w) { dari = d; ke = k; jarak = j; kepadatan = c; bobotW = w; }
    }

    private final Map<String, Vertex> vertex = new LinkedHashMap<>();
    private final Map<String, List<Edge>> adj = new HashMap<>();
    private final List<Edge> edges = new ArrayList<>();

    public void muat(String fileVertex, String fileEdge) throws IOException {
        for (String[] p : baca(fileVertex)) {
            if (p.length < 3) throw new IOException("Baris vertex tidak valid: " + String.join(",", p));
            String kode = p[0].trim();
            vertex.put(kode, new Vertex(kode, p[1].trim(), p[2].trim().toUpperCase(), p.length > 3 ? p[3].trim() : ""));
            adj.put(kode, new ArrayList<>());
        }
        for (String[] p : baca(fileEdge)) {
            if (p.length < 4) throw new IOException("Baris edge tidak valid: " + String.join(",", p));
            String a = p[0].trim(), b = p[1].trim();
            if (!vertex.containsKey(a) || !vertex.containsKey(b))
                throw new IOException("Edge memakai vertex yang tidak ada: " + a + "-" + b);
            double d = angka(p[2]), c = angka(p[3]);
            double w = (p.length > 4 && !p[4].trim().isEmpty()) ? angka(p[4]) : d * (1 + 2 * c);
            edges.add(new Edge(a, b, d, c, w));
            adj.get(a).add(new Edge(a, b, d, c, w));
            adj.get(b).add(new Edge(b, a, d, c, w));
        }
    }

    // ---- pembacaan CSV ----
    private static List<String[]> baca(String file) throws IOException {
        List<String> baris = Files.readAllLines(Paths.get(file), StandardCharsets.UTF_8);
        List<String[]> out = new ArrayList<>();
        for (int i = 1; i < baris.size(); i++) {                // baris 0 = header
            String s = baris.get(i);
            if (i == 1 && s.startsWith("\uFEFF")) s = s.substring(1);
            String[] f = pisah(s);
            if (f.length == 0 || f[0].trim().isEmpty()) continue; // lewati baris kosong
            out.add(f);
        }
        return out;
    }

    /** Memisah satu baris CSV; pemisah (, atau ;) di dalam tanda kutip tidak dipisah. */
    private static String[] pisah(String s) {
        char sep = (s.indexOf(';') >= 0 && s.indexOf(';') < (s.indexOf(',') < 0 ? Integer.MAX_VALUE : s.indexOf(','))) ? ';' : ',';
        List<String> f = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean kutip = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"') kutip = !kutip;
            else if (ch == sep && !kutip) { f.add(cur.toString()); cur.setLength(0); }
            else cur.append(ch);
        }
        f.add(cur.toString());
        return f.toArray(new String[0]);
    }

    private static double angka(String s) { return Double.parseDouble(s.trim().replace(',', '.')); }

    // ---- akses data (dipakai Main dan Dijkstra) ----
    public boolean ada(String kode) { return vertex.containsKey(kode); }
    public Vertex getVertex(String kode) { return vertex.get(kode); }
    public Collection<Vertex> semuaVertex() { return vertex.values(); }
    public List<Edge> daftarEdge() { return edges; }
    public List<Edge> tetangga(String kode) { return adj.getOrDefault(kode, Collections.emptyList()); }

    public String kodeRumah() {
        for (Vertex v : vertex.values()) if (v.jenis.equals("RUMAH")) return v.kode;
        return null;
    }

    public List<String> kodeTujuan() {
        List<String> o = new ArrayList<>();
        for (Vertex v : vertex.values()) if (v.jenis.equals("TUJUAN")) o.add(v.kode);
        return o;
    }

    /** Total {D, W} sepanjang rute (urutan vertex). */
    public double[] totalRute(List<String> rute) {
        double d = 0, w = 0;
        for (int i = 0; i + 1 < rute.size(); i++)
            for (Edge e : adj.get(rute.get(i)))
                if (e.ke.equals(rute.get(i + 1))) { d += e.jarak; w += e.bobotW; break; }
        return new double[]{d, w};
    }
}
