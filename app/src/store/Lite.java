package store.almasdar;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * Kanz Lite: content-defined chunking + range assembly.
 * Every APK is described by a manifest of chunks (length + 16-hex hash of SHA-256).
 * A phone that already has an older version of the file reuses every chunk it already holds,
 * and fetches only the missing byte ranges from the internet or from a nearby Kanz phone.
 * No Android imports here on purpose: this class is unit-tested on a plain JVM.
 */
public final class Lite {

  // ---- chunking parameters (must match crawler/chunk.py exactly) ----
  static final int MINC = 16 * 1024, MAXC = 256 * 1024, BITS = 16;
  static final long MASK64 = -1L; // 0xFFFFFFFFFFFFFFFF as signed long
  static final long MASK = (1L << BITS) - 1;

  static final long[] GEAR = new long[256];
  static {
    for (int i = 0; i < 256; i++) {
      long x = ((long) (i + 1)) * 0x9E3779B97F4A7C15L;
      x ^= x >>> 30; x *= 0xBF58476D1CE4E5B9L;
      x ^= x >>> 27; x *= 0x94D049BB133111EBL;
      x ^= x >>> 31;
      GEAR[i] = x;
    }
  }

  public interface ChunkSink { void chunk(long off, int len, String hash); }

  /** Walk a stream and report content-defined chunks. Deterministic across platforms. */
  static void scan(InputStream in, ChunkSink sink) throws IOException {
    MessageDigest md;
    try { md = MessageDigest.getInstance("SHA-256"); } catch (Exception e) { throw new IOException("sha"); }
    byte[] buf = new byte[1 << 16], cur = new byte[MAXC];
    long off = 0, start = 0, h = 0;
    int cl = 0, n;
    while ((n = in.read(buf)) > 0) {
      for (int i = 0; i < n; i++) {
        byte b = buf[i];
        cur[cl++] = b; off++;
        h = (h << 1) + GEAR[b & 0xFF];
        long len = off - start;
        if (len >= MINC && ((h & MASK) == 0 || len >= MAXC)) {
          md.update(cur, 0, cl);
          sink.chunk(start, cl, hex8(md.digest()));
          md.reset(); cl = 0; start = off; h = 0;
        }
      }
    }
    if (off > start) { md.update(cur, 0, cl); sink.chunk(start, cl, hex8(md.digest())); }
  }

  static void scan(File f, ChunkSink sink) throws IOException {
    InputStream in = new BufferedInputStream(new FileInputStream(f), 1 << 16);
    try { scan(in, sink); } finally { in.close(); }
  }

  static String hex8(byte[] d) {
    StringBuilder sb = new StringBuilder(16);
    for (int i = 0; i < 8; i++) sb.append(Character.forDigit((d[i] >> 4) & 15, 16)).append(Character.forDigit(d[i] & 15, 16));
    return sb.toString();
  }

  static String sha256(File f) throws IOException {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      InputStream in = new BufferedInputStream(new FileInputStream(f), 1 << 16);
      byte[] b = new byte[1 << 16]; int n;
      while ((n = in.read(b)) > 0) md.update(b, 0, n);
      in.close();
      StringBuilder sb = new StringBuilder();
      for (byte x : md.digest()) sb.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
      return sb.toString();
    } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException("sha"); }
  }

  // ---------------- manifest ----------------
  /** v1 text manifest: first line "KZL1 <size> <sha256> <chunkCount> <fileName>", then one "<len> <hash>" per chunk. */
  public static final class Man {
    public long size; public String sha = "", file = ""; public int[] len = new int[0]; public String[] hash = new String[0];
    public int count() { return len.length; }
    public long off(int i) { long o = 0; for (int k = 0; k < i; k++) o += len[k]; return o; }
  }

  static String manifest(File apk, String name) throws IOException {
    final StringBuilder sb = new StringBuilder(4096);
    final int[] cnt = {0};
    final long[] total = {0};
    ByteArrayOutputStream body = new ByteArrayOutputStream(1 << 16);
    scan(apk, (off, ln, h) -> {
      byte[] line = (ln + " " + h + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
      body.write(line, 0, line.length);
      cnt[0]++; total[0] += ln;
    });
    sb.append("KZL1 ").append(total[0]).append(' ').append(sha256(apk)).append(' ').append(cnt[0]).append(' ').append(name == null ? apk.getName() : name).append('\n');
    sb.append(new String(body.toByteArray(), java.nio.charset.StandardCharsets.UTF_8));
    return sb.toString();
  }

  static Man parseManifest(byte[] raw) throws IOException {
    byte[] data = raw;
    if (raw.length > 2 && (raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B) {
      ByteArrayOutputStream bo = new ByteArrayOutputStream(raw.length * 4);
      InputStream gz = new GZIPInputStream(new ByteArrayInputStream(raw));
      byte[] b = new byte[1 << 15]; int n;
      while ((n = gz.read(b)) > 0) bo.write(b, 0, n);
      gz.close(); data = bo.toByteArray();
    }
    BufferedReader r = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(data), java.nio.charset.StandardCharsets.UTF_8), 1 << 16);
    String head = r.readLine();
    if (head == null || !head.startsWith("KZL1 ")) throw new IOException("manifest");
    String[] p = head.split(" ", 5);
    if (p.length < 5) throw new IOException("manifest");
    Man m = new Man();
    m.size = Long.parseLong(p[1]); m.sha = p[2];
    int n = Integer.parseInt(p[3]); m.file = p[4];
    m.len = new int[n]; m.hash = new String[n];
    for (int i = 0; i < n; i++) {
      String l = r.readLine();
      if (l == null) throw new IOException("manifest short");
      int sp = l.indexOf(' ');
      if (sp <= 0) throw new IOException("manifest line");
      m.len[i] = Integer.parseInt(l.substring(0, sp));
      m.hash[i] = l.substring(sp + 1).trim();
    }
    r.close();
    return m;
  }

  // ---------------- plan ----------------
  /** For each chunk of the new file: where to take it from. */
  public static final class Plan {
    public Man man;
    public long[] fromOld;     // offset in the old file, or -1
    public int[] oldIndex;     // index of the old-file chunk used (for stats), or -1
    public long needBytes;     // bytes that must come from the network / a peer
    public int needChunks;
    public long reuseBytes;
  }

  /** Match the new manifest against an older local file of the same app. */
  static Plan plan(Man man, File oldFile) throws IOException {
    Plan p = new Plan(); p.man = man;
    p.fromOld = new long[man.count()]; p.oldIndex = new int[man.count()];
    Arrays.fill(p.fromOld, -1); Arrays.fill(p.oldIndex, -1);
    if (oldFile == null || !oldFile.isFile()) { for (int i = 0; i < man.count(); i++) p.needBytes += man.len[i]; p.needChunks = man.count(); return p; }
    final Map<String, long[]> have = new HashMap<>(4096);
    final long[] idx = {0};
    scan(oldFile, (off, ln, h) -> {
      if (!have.containsKey(h)) have.put(h, new long[]{off, ln, idx[0]});
      idx[0]++;
    });
    for (int i = 0; i < man.count(); i++) {
      long[] hit = have.get(man.hash[i]);
      if (hit != null && hit[1] == man.len[i]) { p.fromOld[i] = hit[0]; p.oldIndex[i] = (int) hit[2]; p.reuseBytes += man.len[i]; }
      else { p.needBytes += man.len[i]; p.needChunks++; }
    }
    return p;
  }

  /** Build the new file from the old one + the given byte source for the missing ranges. */
  public interface RangeSource { byte[] get(long off, int len) throws IOException; }

  static void assemble(Plan p, File oldFile, RangeSource src, File out) throws IOException {
    RandomAccessFile old = (oldFile != null && oldFile.isFile()) ? new RandomAccessFile(oldFile, "r") : null;
    FileOutputStream o = new FileOutputStream(out);
    try {
      byte[] b;
      int i = 0;
      while (i < p.man.count()) {
        if (p.fromOld[i] >= 0) {
          if (old == null) throw new IOException("old file missing");
          byte[] t = new byte[p.man.len[i]];
          old.seek(p.fromOld[i]);
          old.readFully(t);
          o.write(t);
          i++;
        } else {
          // fetch a run of consecutive missing chunks, but never more than 4 MB at a time:
          // a long run must not become one huge allocation on a small phone.
          long off = p.man.off(i); int len = 0; int j = i;
          while (j < p.man.count() && p.fromOld[j] < 0 && len + p.man.len[j] <= 4 * 1024 * 1024) { len += p.man.len[j]; j++; }
          b = src.get(off, len);
          if (b == null || b.length != len) throw new IOException("range short");
          o.write(b);
          i = j;
        }
      }
      o.flush();
    } finally {
      try { o.close(); } catch (Exception e) { }
      if (old != null) try { old.close(); } catch (Exception e) { }
    }
  }

  /** HTTP byte-range source (works with F-Droid, GitHub releases and Pages: all answer 206). */
  static RangeSource http(final String url) {
    return (off, len) -> {
      HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
      cn.setConnectTimeout(15000); cn.setReadTimeout(30000);
      cn.setRequestProperty("User-Agent", "Kanz-Store");
      cn.setRequestProperty("Range", "bytes=" + off + "-" + (off + len - 1));
      int code = cn.getResponseCode();
      InputStream in = cn.getInputStream();
      byte[] out = new byte[len]; int got = 0;
      if (code == 206) {
        while (got < len) { int n = in.read(out, got, len - got); if (n <= 0) break; got += n; }
        in.close();
        if (got != len) throw new IOException("range " + got + "/" + len);
      } else if (code == 200) {           // server ignored Range: skip forward, read what we need
        long skip = off;
        while (skip > 0) { long s = in.skip(skip); if (s <= 0) { if (in.read() < 0) break; s = 1; } skip -= s; }
        while (got < len) { int n = in.read(out, got, len - got); if (n <= 0) break; got += n; }
        in.close();
        if (got != len) throw new IOException("range " + got + "/" + len);
      } else { in.close(); throw new IOException("HTTP " + code); }
      return out;
    };
  }
}
