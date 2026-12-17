package store.almasdar;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Kanz Nearby: one phone serves the apps it holds to the phones next to it, over the Wi-Fi or
 * hotspot they already share. No internet, no account, no server in between.
 *
 *  GET /?t=TOKEN                      -> {"n":device,"a":[{k,name,f,s,sha},...]}
 *  GET /m?t=TOKEN&k=KEY               -> chunk manifest for that file (plain text, "KZL1 ...")
 *  GET /b?t=TOKEN&k=KEY&o=OFF&l=LEN   -> raw bytes (used for whole files and for missing pieces)
 *
 * Discovery is a UDP broadcast beacon, so the other phone shows up on its own. The token keeps a
 * stranger on the same network from pulling files without the code that is shown on screen.
 */
public final class Nearby {

  public static final int PORT = 8099, BEACON_PORT = 8098;
  public static final String MAGIC = "KANZ2";

  /** what this phone is willing to serve */
  public interface Catalog { String json() throws Exception; File file(String key); String name(); }

  static volatile ServerSocket ss;
  static volatile Thread accept, beacon;
  static volatile boolean running;
  static DatagramSocket bc, bl;
  static String token = "";
  static final Map<String, String> manCache = new ConcurrentHashMap<>();

  public static boolean running() { return running; }
  public static String token() { return token; }

  public static String newToken() {
    StringBuilder sb = new StringBuilder();
    Random r = new Random();
    String a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    for (int i = 0; i < 8; i++) sb.append(a.charAt(r.nextInt(a.length())));
    return sb.toString();
  }

  public static synchronized void start(final Catalog cat, String tok) throws IOException {
    stop();
    token = tok;
    final ServerSocket s = new ServerSocket();
    s.setReuseAddress(true);
    s.bind(new InetSocketAddress(PORT));
    ss = s; running = true;
    accept = new Thread(() -> {
      while (running) {
        try {
          final Socket c = s.accept();
          new Thread(() -> serve(c, cat)).start();
        } catch (Exception e) { if (!running) break; }
      }
    });
    accept.setDaemon(true); accept.start();
    beacon = new Thread(() -> {
      byte[] msg;
      try { msg = (MAGIC + "|" + token + "|" + PORT + "|" + cat.name()).getBytes("UTF-8"); } catch (Exception e0) { return; }
      while (running) {
        try {
          if (bc == null || bc.isClosed()) { bc = new DatagramSocket(); bc.setBroadcast(true); }
          bc.send(new DatagramPacket(msg, msg.length, InetAddress.getByName("255.255.255.255"), BEACON_PORT));
        } catch (Exception e) { try { if (bc != null) bc.close(); } catch (Exception e2) { } bc = null; }
        try { Thread.sleep(2000); } catch (Exception e) { }
      }
    });
    beacon.setDaemon(true); beacon.start();
  }

  public static synchronized void stop() {
    running = false;
    try { if (ss != null) ss.close(); } catch (Exception e) { }
    try { if (bc != null) bc.close(); } catch (Exception e) { }
    try { if (bl != null) bl.close(); } catch (Exception e) { }
    ss = null; bc = null; bl = null; accept = null; beacon = null;
  }

  // ---------------- serving ----------------
  static void serve(Socket c, Catalog cat) {
    try {
      c.setSoTimeout(20000);
      BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
      String line = in.readLine();
      if (line == null) { c.close(); return; }
      String path = line.split(" ").length > 1 ? line.split(" ")[1] : "/";
      Map<String, String> q = query(path);
      OutputStream out = c.getOutputStream();
      if (!token.equals(q.get("t"))) { head(out, "403 Forbidden", "text/plain", -1); out.write("no".getBytes("UTF-8")); c.close(); return; }
      if (path.startsWith("/m")) {
        String k = q.get("k");
        File f = cat.file(k);
        if (f == null || !f.isFile()) { head(out, "404 Not Found", "text/plain", -1); c.close(); return; }
        String man = manCache.get(k);
        if (man == null) { man = Lite.manifest(f, f.getName()); if (manCache.size() > 40) manCache.clear(); manCache.put(k, man); }
        byte[] b = man.getBytes("UTF-8");
        head(out, "200 OK", "text/plain; charset=utf-8", b.length);
        out.write(b);
      } else if (path.startsWith("/b")) {
        String k = q.get("k");
        long off = Long.parseLong(q.containsKey("o") ? q.get("o") : "0");
        long len = Long.parseLong(q.containsKey("l") ? q.get("l") : "0");
        File f = cat.file(k);
        if (f == null || !f.isFile()) { head(out, "404 Not Found", "text/plain", -1); c.close(); return; }
        if (len <= 0 || off < 0 || off + len > f.length()) len = f.length() - off;
        head(out, "200 OK", "application/octet-stream", len);
        RandomAccessFile raf = new RandomAccessFile(f, "r");
        raf.seek(off);
        byte[] b = new byte[1 << 16];
        long left = len;
        while (left > 0) {
          int n = raf.read(b, 0, (int) Math.min(b.length, left));
          if (n <= 0) break;
          out.write(b, 0, n); left -= n;
        }
        raf.close();
      } else {
        byte[] b = cat.json().getBytes("UTF-8");
        head(out, "200 OK", "application/json; charset=utf-8", b.length);
        out.write(b);
      }
      out.flush();
      c.close();
    } catch (Exception e) { try { c.close(); } catch (Exception e2) { } }
  }

  static void head(OutputStream o, String status, String type, long len) throws IOException {
    String h = "HTTP/1.1 " + status + "\r\nContent-Type: " + type + "\r\nConnection: close\r\n" +
        (len >= 0 ? "Content-Length: " + len + "\r\n" : "") + "\r\n";
    o.write(h.getBytes("UTF-8"));
  }

  static Map<String, String> query(String path) {
    Map<String, String> m = new HashMap<>();
    int q = path.indexOf('?');
    if (q < 0) return m;
    for (String p : path.substring(q + 1).split("&")) {
      int e = p.indexOf('=');
      if (e > 0) try { m.put(p.substring(0, e), URLDecoder.decode(p.substring(e + 1), "UTF-8")); } catch (Exception ex) { }
    }
    return m;
  }

  // ---------------- finding ----------------
  public static final class Peer { public String ip, token, name; public int port; public long seen; }

  static final Map<String, Peer> peers = new ConcurrentHashMap<>();
  static volatile Thread listener;

  public static void listen() {
    if (listener != null && listener.isAlive()) return;
    listener = new Thread(() -> {
      try {
        if (bl == null || bl.isClosed()) { bl = new DatagramSocket(null); bl.setReuseAddress(true); bl.bind(new InetSocketAddress(BEACON_PORT)); }
        byte[] b = new byte[512];
        while (true) {
          DatagramPacket p = new DatagramPacket(b, b.length);
          try { bl.receive(p); } catch (Exception e) { break; }
          String s = new String(p.getData(), 0, p.getLength(), "UTF-8");
          String[] f = s.split("\\|", 4);
          if (f.length < 4 || !MAGIC.equals(f[0])) continue;
          Peer pe = new Peer();
          pe.ip = p.getAddress().getHostAddress(); pe.token = f[1];
          try { pe.port = Integer.parseInt(f[2]); } catch (Exception e) { continue; }
          pe.name = f[3]; pe.seen = System.currentTimeMillis();
          peers.put(pe.ip + ":" + pe.port, pe);
        }
      } catch (Exception e) { }
    });
    listener.setDaemon(true); listener.start();
  }

  public static void stopListen() { try { if (bl != null) bl.close(); } catch (Exception e) { } bl = null; listener = null; }

  /** peers heard in the last 8 seconds */
  public static List<Peer> peers() {
    List<Peer> out = new ArrayList<>();
    long now = System.currentTimeMillis();
    for (Iterator<Peer> it = peers.values().iterator(); it.hasNext(); ) {
      Peer p = it.next();
      if (now - p.seen > 8000) it.remove(); else out.add(p);
    }
    return out;
  }

  // ---------------- fetching ----------------
  static String get(String url, int timeoutMs) throws IOException {
    HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
    cn.setConnectTimeout(timeoutMs); cn.setReadTimeout(Math.max(timeoutMs, 15000));
    cn.setRequestProperty("User-Agent", "Kanz-Store");
    if (cn.getResponseCode() != 200) throw new IOException("HTTP " + cn.getResponseCode());
    InputStream in = cn.getInputStream();
    ByteArrayOutputStream bo = new ByteArrayOutputStream();
    byte[] b = new byte[1 << 15]; int n;
    while ((n = in.read(b)) > 0) bo.write(b, 0, n);
    in.close();
    return bo.toString("UTF-8");
  }

  static String index(Peer p) throws IOException { return get("http://" + p.ip + ":" + p.port + "/?t=" + p.token, 4000); }

  static Lite.Man manifest(Peer p, String key) throws IOException {
    return Lite.parseManifest(get("http://" + p.ip + ":" + p.port + "/m?t=" + p.token + "&k=" + URLEncoder.encode(key, "UTF-8"), 6000).getBytes("UTF-8"));
  }

  static Lite.RangeSource source(Peer p, String key) {
    return (off, len) -> {
      HttpURLConnection cn = (HttpURLConnection) new URL("http://" + p.ip + ":" + p.port + "/b?t=" + p.token + "&k=" +
          URLEncoder.encode(key, "UTF-8") + "&o=" + off + "&l=" + len).openConnection();
      cn.setConnectTimeout(6000); cn.setReadTimeout(20000);
      cn.setRequestProperty("User-Agent", "Kanz-Store");
      if (cn.getResponseCode() != 200) throw new IOException("HTTP " + cn.getResponseCode());
      InputStream in = cn.getInputStream();
      byte[] out = new byte[(int) len]; int got = 0;
      while (got < len) { int n = in.read(out, got, (int) len - got); if (n <= 0) break; got += n; }
      in.close();
      if (got != len) throw new IOException("short");
      return out;
    };
  }

  /** a phone on this network that already has this exact file, or null */
  public static Peer holder(String wantSha) {
    if (wantSha == null || wantSha.isEmpty()) return null;
    for (Peer p : peers()) {
      try {
        String j = index(p);
        if (j.contains(wantSha)) return p;
      } catch (Exception e) { }
    }
    return null;
  }
}
