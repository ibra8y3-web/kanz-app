package store.almasdar;

import android.content.*;
import android.content.pm.PackageInfo;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

/**
 * Kanz Lite + Nearby + the offline bag: the screens and the download glue.
 * Everything here degrades to the normal full download on any problem, so a bug in this file can
 * cost a little data, never a broken install.
 */
final class LiteUI {

  static boolean on(MainActivity m) { return m.sp.getBoolean("lite", true); }
  static boolean nearbyOn(MainActivity m) { return m.sp.getBoolean("nearby", false); }
  static String keyOf(String appId) { return appId == null ? "" : appId.replaceAll("[^A-Za-z0-9._-]", "_"); }

  /** the patch that turns the version on this phone into the new one, cached on disk.
   *  The catalog names some apps by package name and some as fdroid:<package>, so try both. */
  static File fetchPatch(MainActivity m, String appId, String newSha, String oldSha) throws Exception {
    if (newSha == null || newSha.length() < 12 || oldSha == null || oldSha.length() < 12) throw new IOException("no sha");
    File dir = new File(m.getCacheDir(), "patches"); dir.mkdirs();
    String tail = "-" + newSha.substring(0, 12) + "-" + oldSha.substring(0, 12) + ".patch";
    String base = keyOf(appId);
    String[] cands = base.startsWith("fdroid_") ? new String[]{base} : new String[]{base, "fdroid_" + base};
    String[] hosts = {MainActivity.CAT_BASE + "p/", m.catBase() + "p/", "https://ibra8y3-web.github.io/kanz/p/"};
    for (String c : cands) {
      File f = new File(dir, c + tail);
      if (f.isFile() && f.length() > 0) {
        // a cached file that is not a patch (a host answering with a page) must not be reused
        if (!looksPatch(head(f))) f.delete(); else return f;
      }
      for (String host : hosts) {
        try {
          byte[] b = m.httpBytes(host + f.getName());
          if (!looksPatch(b)) continue;
          FileOutputStream o = new FileOutputStream(f); o.write(b); o.close();
          return f;
        } catch (Exception e) { }
      }
    }
    throw new IOException("no patch");
  }

  /** a real patch is a zlib stream whose first decompressed bytes are "KZP1 "; anything else
   *  (the site's HTML fallback, an error page, a truncated body) is rejected here */
  static boolean looksPatch(byte[] b) {
    if (b == null || b.length < 64 || b[0] == '<') return false;
    try {
      java.util.zip.InflaterInputStream in = new java.util.zip.InflaterInputStream(new ByteArrayInputStream(b));
      byte[] h = new byte[5]; int n = 0;
      while (n < 5) { int r = in.read(h, n, 5 - n); if (r < 0) break; n += r; }
      in.close();
      return n == 5 && new String(h, "UTF-8").equals("KZP1 ");
    } catch (Exception e) { return false; }
  }

  static byte[] head(File f) {
    try {
      FileInputStream in = new FileInputStream(f);
      byte[] b = new byte[4096]; int n = in.read(b); in.close();
      if (n <= 0) return null;
      byte[] o = new byte[n]; System.arraycopy(b, 0, o, 0, n); return o;
    } catch (Exception e) { return null; }
  }

  /** a phone on this Wi-Fi that already holds this exact file */
  static final class Hit { Nearby.Peer p; String key; }

  static Hit find(String sha) {
    if (sha == null || sha.isEmpty()) return null;
    for (Nearby.Peer p : Nearby.peers()) {
      try {
        JSONObject o = new JSONObject(Nearby.index(p));
        JSONArray a = o.optJSONArray("a");
        for (int i = 0; a != null && i < a.length(); i++) {
          JSONObject x = a.getJSONObject(i);
          if (sha.equalsIgnoreCase(x.optString("sha"))) { Hit h = new Hit(); h.p = p; h.key = x.optString("k"); return h; }
        }
      } catch (Exception e) { }
    }
    return null;
  }

  // ================= the light update =================
  /** Returns true when this download is handled here; false means: use the normal full download. */
  static boolean startUpdate(final MainActivity m, final String key, final String appId, final String name,
                             final String sha, final String fileName, final List<String> urls,
                             final boolean auto, final String tag) {
    if (!on(m) || sha == null || sha.length() < 12 || urls == null || urls.isEmpty()) return false;
    MainActivity.Rec r = m.recs.get(key);
    final File old = (r != null && r.file != null && !r.file.isEmpty()) ? new File(r.file) : null;
    if (old == null || !old.isFile() || old.length() < 64 * 1024) return false;
    final String fn = fileName.replace('/', '_');
    final File dir = new File(m.getExternalFilesDir(null), "dl");
    final File out = new File(dir, fn);
    if (out.getAbsolutePath().equals(old.getAbsolutePath())) return false;   // same file: nothing to build on
    m.downloading.add(key);
    m.dlMsg.put(key, "⚡ بنجهّز التحديث الخفيف…"); m.dlProg.put(key, 0);
    m.ui.post(() -> { if (m.detailFill != null) m.detailFill.run(); else m.refreshCurrent(); });
    m.net.execute(() -> {
      final File tmp = new File(dir, fn + ".part");
      String err = null;
      try {
        dir.mkdirs();
        String oldSha = m.sp.getString("sha:" + key, "");
        if (oldSha.length() != 64) oldSha = Lite.sha256(old);
        if (oldSha.equalsIgnoreCase(sha)) throw new IOException("already this version");
        File patch = fetchPatch(m, appId, sha, oldSha);
        m.post(key, "⚡ تحميل الفرق (" + m.mb(patch.length()) + ")…", 400);
        tmp.delete();
        Patch.apply(old, patch, tmp);
        m.post(key, "⚡ بنركّب النسخة الجديدة…", 800);
        if (!Lite.sha256(tmp).equalsIgnoreCase(sha)) throw new IOException("sha mismatch");
        out.delete();
        if (!tmp.renameTo(out)) throw new IOException("rename");
        PackageInfo pi = m.getPackageManager().getPackageArchiveInfo(out.getPath(), 0);
        if (pi == null) throw new IOException("not an apk");
        long saved = out.length() - patch.length();
        if (saved > 0) m.sp.edit().putLong("saved", m.sp.getLong("saved", 0) + saved).apply();
        JSONObject job = new JSONObject();
        job.put("key", key); job.put("name", name); job.put("gh", tag != null && !tag.isEmpty());
        job.put("tag", tag == null ? "" : tag); job.put("file", out.getPath());
        final JSONObject fj = job; final File fo = out; final String fp = pi.packageName;
        m.post(key, "⚡ نزّلنا " + m.mb(patch.length()) + " بدل " + m.mb(out.length()) + " ✅", 1000);
        m.ui.post(() -> m.onDlDone(fj, fo, fp, null));
        return;
      } catch (Exception e) {
        err = String.valueOf(e.getMessage());
        try {   // a cached patch that did not work must not poison the next try
          File[] fl = new File(m.getCacheDir(), "patches").listFiles();
          if (fl != null) for (File f1 : fl) if (f1.getName().startsWith(keyOf(appId) + "-")) f1.delete();
        } catch (Exception e2) { }
      }
      tmp.delete();
      m.downloading.remove(key); m.dlMsg.remove(key); m.dlProg.remove(key);
      m.ui.post(() -> {
        if (m.detailFill != null) m.detailFill.run(); else m.refreshCurrent();
        m.enqueue(key, name, "", tag != null && !tag.isEmpty(), urls, fileName, sha, false, auto, tag);
      });
    });
    return true;
  }

  // ================= nearby screen =================
  static View nearbyPage(final MainActivity m) {
    LinearLayout pg = m.page();
    pg.addView(m.topBar("المشاركة القريبة", "نفس الواي فاي أو الهوت سبوت — من غير إنترنت", true));
    ScrollView sv = new ScrollView(m);
    final LinearLayout box = m.vbox(); box.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(24));
    sv.addView(box);
    pg.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    fillNearby(m, box);
    return pg;
  }

  static void fillNearby(final MainActivity m, final LinearLayout box) {
    box.removeAllViews();
    LinearLayout c = m.card();
    c.addView(m.tv("بتشارك تطبيقاتك اللي نزّلتها من كنز مع أي موبايل جنبك عليه كنز، على نفس الشبكة. مفيش إنترنت، ومفيش حساب، ومحدش يقدر ياخد حاجة من غير الكود اللي على الشاشة.", 13, MainActivity.INK, false));
    box.addView(c, m.lp(-1, -2, 0, 0, 0, 10));

    final Button b = m.pbtn(Nearby.running() ? "إيقاف المشاركة" : "تشغيل المشاركة",
        Nearby.running() ? MainActivity.RED : MainActivity.PRIMARY);
    b.setOnClickListener(v -> {
      if (Nearby.running()) {
        Nearby.stop(); Nearby.stopListen();
        m.sp.edit().putBoolean("nearby", false).apply();
        m.mk("المشاركة اتوقفت", Toast.LENGTH_SHORT).show();
        fillNearby(m, box);
      } else {
        try {
          Nearby.start(new Sharer(m), Nearby.newToken());
          Nearby.listen();
          m.sp.edit().putBoolean("nearby", true).apply();
          fillNearby(m, box);
        } catch (Exception e) { m.mk("مش قادر أشغّل المشاركة: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
      }
    });
    box.addView(b, m.lp(-1, 52, 0, 0, 0, 10));

    if (Nearby.running()) {
      LinearLayout code = m.card();
      code.addView(m.tv("الكود", 12, MainActivity.SUB, false));
      TextView t = m.tv(Nearby.token(), 26, MainActivity.PRIMARY, true);
      t.setTextDirection(View.TEXT_DIRECTION_LTR); t.setLetterSpacing(0.25f);
      code.addView(t);
      code.addView(m.tv("الكود ده هو اللي بيأكد إن اللي بياخد الملفات منك مش غريب. الموبايل التاني هيلاقيك لوحده تحت.", 12, MainActivity.SUB, false));
      box.addView(code, m.lp(-1, -2, 0, 0, 0, 10));
    }

    LinearLayout head = m.card();
    head.addView(m.tv("موبايلات كنز قريبة", 15, MainActivity.PRIMARY, true));
    final List<Nearby.Peer> ps = Nearby.peers();
    if (ps.isEmpty()) head.addView(m.tv(Nearby.running() ? "مفيش موبايلات ظاهرة دلوقتي. خلي الموبايل التاني يفتح نفس الشاشة." : "شغّل المشاركة الأول، أو افتح الشاشة دي على الموبايل التاني.", 12, MainActivity.SUB, false));
    box.addView(head, m.lp(-1, -2, 0, 0, 0, 10));
    for (final Nearby.Peer p : ps) {
      LinearLayout row = m.card();
      row.addView(m.tv(p.name, 15, MainActivity.INK, true));
      row.addView(m.tv(p.ip + ":" + p.port, 11, MainActivity.SUB, false));
      row.setOnClickListener(v -> m.push(peerPage(m, p)));
      box.addView(row, m.lp(-1, -2, 0, 0, 0, 8));
    }

    Button man = m.obtn("⌨ عندي عنوان موبايل مش ظاهر");
    man.setOnClickListener(v -> {
      final EditText e1 = m.edit(); e1.setHint("192.168.1.5:8099"); e1.setTextDirection(View.TEXT_DIRECTION_LTR);
      final EditText e2 = m.edit(); e2.setHint("الكود"); e2.setTextDirection(View.TEXT_DIRECTION_LTR);
      LinearLayout l = m.vbox(); l.setPadding(m.dp(16), 0, m.dp(16), 0); l.addView(e1); l.addView(e2);
      m.new TB(m).setTitle("اتصال يدوي").setView(l)
        .setPositiveButton("اتصل", (d, w) -> {
          try {
            String a = e1.getText().toString().trim().replace("http://", "").replace("/", "");
            String ip = a, port = "8099";
            if (a.contains(":")) { ip = a.substring(0, a.indexOf(':')); port = a.substring(a.indexOf(':') + 1); }
            Nearby.Peer p = new Nearby.Peer();
            p.ip = ip; p.port = Integer.parseInt(port.trim()); p.token = e2.getText().toString().trim().toUpperCase(Locale.ROOT);
            p.name = ip;
            if (p.token.isEmpty()) { m.mk("اكتب الكود", Toast.LENGTH_SHORT).show(); return; }
            m.push(peerPage(m, p));
          } catch (Exception ex) { m.mk("العنوان مش مظبوط", Toast.LENGTH_SHORT).show(); }
        }).setNegativeButton("إلغاء", null).show();
    });
    box.addView(man, m.lp(-1, 46, 0, 0, 0, 10));

    if (Nearby.running()) {
      final Runnable[] again = new Runnable[1];
      again[0] = () -> {
        if (!box.isAttachedToWindow()) return;
        fillNearby(m, box);
      };
      m.ui.postDelayed(again[0], 3000);
    }
  }

  /** what this phone offers: apps it downloaded and still has the APK of */
  static final class Sharer implements Nearby.Catalog {
    final MainActivity m;
    Sharer(MainActivity m) { this.m = m; }
    public String name() { try { return android.os.Build.MODEL; } catch (Throwable e) { return "Kanz"; } }
    public File file(String key) {
      MainActivity.Rec r = m.recs.get(key);
      if (r == null || r.file == null) return null;
      File f = new File(r.file);
      return f.isFile() ? f : null;
    }
    public String json() throws Exception {
      JSONArray a = new JSONArray();
      // copy: a download finishing on the UI thread must not break a request in flight
      List<MainActivity.Rec> snapshot;
      try { snapshot = new ArrayList<>(m.recs.values()); } catch (Exception e) { snapshot = new ArrayList<>(); }
      for (MainActivity.Rec r : snapshot) {
        if (r.file == null || r.state == 4) continue;
        File f = new File(r.file);
        if (!f.isFile()) continue;
        JSONObject o = new JSONObject();
        o.put("k", r.key); o.put("name", r.name); o.put("f", f.getName()); o.put("s", f.length());
        String sha = m.sp.getString("sha:" + r.key, "");
        o.put("sha", sha);
        a.put(o);
      }
      JSONObject o = new JSONObject(); o.put("n", name()); o.put("a", a);
      return o.toString();
    }
  }

  // ================= nearby: one phone's apps =================
  static View peerPage(final MainActivity m, final Nearby.Peer p) {
    LinearLayout pg = m.page();
    pg.addView(m.topBar(p.name, p.ip, true));
    ScrollView sv = new ScrollView(m);
    LinearLayout box = m.vbox(); box.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(24));
    sv.addView(box);
    pg.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    box.addView(m.tv("بنجهّز القائمة…", 13, MainActivity.SUB, false));
    m.net.execute(() -> {
      String err = null; JSONArray apps = null;
      try { apps = new JSONObject(Nearby.index(p)).optJSONArray("a"); } catch (Exception e) { err = e.getMessage(); }
      final JSONArray fa = apps; final String fe = err;
      m.ui.post(() -> {
        box.removeAllViews();
        if (fa == null || fa.length() == 0) { box.addView(m.tv(fe != null ? "مش قادر أوصل للموبايل ده (" + fe + ")" : "الموبايل ده مش عنده تطبيقات جاهزة للمشاركة.", 13, MainActivity.SUB, false)); return; }
        box.addView(m.tv(fa.length() + " تطبيق متاح", 13, MainActivity.SUB, false), m.lp(-1, -2, 0, 0, 0, 8));
        for (int i = 0; i < fa.length(); i++) {
          final JSONObject o = fa.optJSONObject(i);
          if (o == null) continue;
          LinearLayout cd = m.card();
          cd.addView(m.tv(o.optString("name"), 15, MainActivity.INK, true));
          cd.addView(m.tv(m.mb(o.optLong("s")), 12, MainActivity.SUB, false));
          Button b = m.obtn("استقبل من الموبايل ده");
          b.setOnClickListener(v -> receiveFromPeer(m, p, o));
          cd.addView(b, m.lp(-1, 44, 0, 8, 0, 0));
          box.addView(cd, m.lp(-1, -2, 0, 0, 0, 8));
        }
      });
    });
    return pg;
  }

  static void receiveFromPeer(final MainActivity m, final Nearby.Peer p, final JSONObject o) {
    if (!m.canInstall()) return;
    final String key = o.optString("k"), name = o.optString("name"), sha = o.optString("sha");
    if (m.downloading.contains(key)) { m.mk("بيتحمّل بالفعل", Toast.LENGTH_SHORT).show(); return; }
    m.downloading.add(key); m.dlMsg.put(key, "📶 بيستقبل من الموبايل القريب…"); m.dlProg.put(key, 0);
    m.ui.post(() -> { if (m.detailFill != null) m.detailFill.run(); else m.refreshCurrent(); });
    final File dir = new File(m.getExternalFilesDir(null), "dl");
    final String fn = ("nearby_" + key + "_" + o.optString("f")).replaceAll("[^A-Za-z0-9._-]", "_");
    m.net.execute(() -> {
      String err = null; File out = new File(dir, fn);
      try {
        dir.mkdirs();
        MainActivity.Rec r = m.recs.get(key);
        File old = (r != null && r.file != null) ? new File(r.file) : null;
        Lite.Man man = Nearby.manifest(p, key);
        Lite.Plan plan = Lite.plan(man, old);
        final long need = Math.max(1, plan.needBytes);
        final long[] got = {0};
        Lite.RangeSource src = (off, len) -> {
          byte[] b = Nearby.source(p, key).get(off, len);
          got[0] += len;
          m.post(key, "📶 " + m.mb(got[0]) + " من " + m.mb(need), (int) (got[0] * 1000 / need));
          return b;
        };
        File tmp = new File(dir, fn + ".part"); tmp.delete();
        Lite.assemble(plan, old, src, tmp);
        if (!Lite.sha256(tmp).equalsIgnoreCase(man.sha)) throw new IOException("sha mismatch");
        out.delete(); tmp.renameTo(out);
        m.sp.edit().putLong("saved", m.sp.getLong("saved", 0) + (man.size - plan.needBytes)).apply();
        PackageInfo pi = m.getPackageManager().getPackageArchiveInfo(out.getPath(), 0);
        if (pi == null) throw new IOException("not an apk");
        JSONObject job = new JSONObject();
        job.put("key", key); job.put("name", name); job.put("gh", false); job.put("tag", ""); job.put("file", out.getPath());
        final JSONObject fj = job; final File fo = out; final String fp = pi.packageName;
        m.ui.post(() -> m.onDlDone(fj, fo, fp, null));
        return;
      } catch (Exception e) { err = String.valueOf(e.getMessage()); out.delete(); }
      final String fe = err;
      m.downloading.remove(key); m.dlMsg.remove(key); m.dlProg.remove(key);
      m.ui.post(() -> { m.post(key, "فشل الاستقبال: " + fe, 0); if (m.detailFill != null) m.detailFill.run(); else m.refreshCurrent(); });
    });
  }

  // ================= offline bag =================
  static List<JSONObject> bag(MainActivity m) {
    List<JSONObject> out = new ArrayList<>();
    try {
      JSONArray a = new JSONArray(m.sp.getString("bag", "[]"));
      for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.getJSONObject(i));
    } catch (Exception e) { }
    return out;
  }

  static void saveBag(MainActivity m, List<JSONObject> b) {
    JSONArray a = new JSONArray();
    for (JSONObject o : b) a.put(o);
    m.sp.edit().putString("bag", a.toString()).apply();
  }

  static void addToBag(MainActivity m, String key, String appId, String name, String sha, String fileName, List<String> urls, String tag) {
    List<JSONObject> b = bag(m);
    for (JSONObject o : b) if (key.equals(o.optString("key"))) { m.mk("التطبيق ده في الشنطة بالفعل", Toast.LENGTH_SHORT).show(); return; }
    try {
      JSONObject o = new JSONObject();
      o.put("key", key); o.put("appId", appId); o.put("name", name); o.put("sha", sha == null ? "" : sha);
      o.put("file", fileName); o.put("tag", tag == null ? "" : tag);
      JSONArray u = new JSONArray(); for (String s : urls) u.put(s); o.put("urls", u);
      b.add(o); saveBag(m, b);
      m.mk("اتضافت لشنطة الأوفلاين 🎒 — هتتنزّل لوحدها لما الواي فاي يرجع", Toast.LENGTH_LONG).show();
      BagJob.schedule(m);
    } catch (Exception e) { m.mk("فشل: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
  }

  static View bagPage(final MainActivity m) {
    LinearLayout pg = m.page();
    pg.addView(m.topBar("شنطة الأوفلاين", "تطبيقات محفوظة هتتنزّل لوحدها لما الواي فاي يرجع", true));
    ScrollView sv = new ScrollView(m);
    final LinearLayout box = m.vbox(); box.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(24));
    sv.addView(box);
    pg.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    fillBag(m, box);
    return pg;
  }

  static void fillBag(final MainActivity m, final LinearLayout box) {
    box.removeAllViews();
    final List<JSONObject> b = bag(m);
    if (b.isEmpty()) {
      LinearLayout c = m.card();
      c.addView(m.tv("الشنطة فاضية. من صفحة أي تطبيق اضغط \"🎒 ضيفه لشنطة الأوفلاين\" وهو هيتنزّل لوحده أول ما تلاقي واي فاي.", 13, MainActivity.SUB, false));
      box.addView(c);
      return;
    }
    long tot = 0;
    for (JSONObject o : b) tot += o.optLong("size", 0);
    LinearLayout head = m.card();
    head.addView(m.tv(b.size() + " تطبيق في الشنطة", 15, MainActivity.PRIMARY, true));
    head.addView(m.tv("هتتنزّل لوحدها على الواي فاي. تقدر تنزّلها دلوقتي برضه.", 12, MainActivity.SUB, false));
    box.addView(head, m.lp(-1, -2, 0, 0, 0, 10));
    for (final JSONObject o : b) {
      LinearLayout cd = m.card();
      cd.addView(m.tv(o.optString("name"), 15, MainActivity.INK, true));
      Button rm = m.obtn("🗑 شيلها من الشنطة");
      rm.setOnClickListener(v -> {
        List<JSONObject> nb = bag(m);
        for (int i = 0; i < nb.size(); i++) if (o.optString("key").equals(nb.get(i).optString("key"))) { nb.remove(i); break; }
        saveBag(m, nb); fillBag(m, box);
      });
      cd.addView(rm, m.lp(-1, 42, 0, 8, 0, 0));
      box.addView(cd, m.lp(-1, -2, 0, 0, 0, 8));
    }
    Button all = m.pbtn("نزّل كل اللي في الشنطة", MainActivity.PRIMARY);
    all.setOnClickListener(v -> { if (!m.canInstall()) return; enqueueBag(m); m.mk("بدأ التنزيل", Toast.LENGTH_SHORT).show(); });
    box.addView(all, m.lp(-1, 52, 0, 4, 0, 0));
  }

  /** queue every bag item through the normal downloader (works in the background too) */
  static void enqueueBag(Context c) {
    try {
      SharedPreferences sp = c.getSharedPreferences("s", 0);
      JSONArray a = new JSONArray(sp.getString("bag", "[]"));
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.optJSONObject(i);
        if (o == null) continue;
        JSONObject job = new JSONObject();
        job.put("key", o.optString("key")); job.put("name", o.optString("name"));
        job.put("gh", !o.optString("tag").isEmpty()); job.put("tag", o.optString("tag"));
        job.put("urls", o.optJSONArray("urls")); job.put("ui", 0);
        job.put("sha", o.optString("sha")); job.put("wifi", true); job.put("auto", false);
        job.put("file", new File(new File(c.getExternalFilesDir(null), "dl"), o.optString("file").replace('/', '_')).getPath());
        if (Dl.queued(c, o.optString("key"))) continue;
        Dl.start(c, job);
      }
    } catch (Exception e) { }
  }
}
