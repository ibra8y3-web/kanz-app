package store.almasdar;

import android.app.AlertDialog;
import android.content.*;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import java.io.*;
import java.net.*;
import org.json.*;

/**
 * Private AI link. Asks the Kanz AI server (address read from the site's ai.json, so a server move
 * never needs an app update) for a private link, keeps it on the phone, and lets the user copy or
 * share it. Any AI tool that gets the link can use the real store (MCP, OpenAPI/REST, plain page).
 */
final class AiLink {
  private static String http(String url, String method) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(20000); c.setReadTimeout(60000); c.setRequestMethod(method);
    if (method.equals("POST")) { c.setDoOutput(true); c.getOutputStream().close(); }
    if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
    ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; int n;
    try (InputStream in = c.getInputStream()) { while ((n = in.read(b)) > 0) o.write(b, 0, n); }
    return o.toString("UTF-8");
  }

  static void open(final MainActivity m, final boolean fresh) {
    final String have = m.sp.getString("ai_link", "");
    if (!fresh && !have.isEmpty()) { dialog(m, have); return; }
    Toast.makeText(m, "بجهّز الرابط...", Toast.LENGTH_SHORT).show();
    new Thread(() -> {
      String link = null, err = null;
      try {
        String server = new JSONObject(http(MainActivity.SITE + "ai.json", "GET")).getString("server");
        if (server.endsWith("/")) server = server.substring(0, server.length() - 1);
        link = new JSONObject(http(server + "/ai/new", "POST")).getString("url");
      } catch (Exception e) { err = String.valueOf(e.getMessage()); }
      final String fl = link, fe = err;
      new Handler(Looper.getMainLooper()).post(() -> {
        if (fl != null) { m.sp.edit().putString("ai_link", fl).apply(); dialog(m, fl); }
        else Toast.makeText(m, "تعذّر تجهيز الرابط الآن (" + fe + "). جرّب بعد شوية.", Toast.LENGTH_LONG).show();
      });
    }).start();
  }

  static void dialog(final MainActivity m, final String link) {
    new AlertDialog.Builder(m).setTitle("🤖 رابط الذكاء الاصطناعي الخاص")
      .setMessage("رابط خاص بيك. ابعته لأي أداة ذكاء اصطناعي (ChatGPT, Claude, Cursor, n8n وغيرها) وهتدخل متجر كنز الحقيقي: تتصفح وتبحث وتقارن وتشوف الإصدارات ومصادر التحميل.\n\nالرابط للقراءة فقط. اللي معاه الرابط يقدر يتصفح المتجر بس، ومايقدرش يثبّت حاجة على جهازك.\n\n" + link)
      .setPositiveButton("نسخ", (d, w) -> { ((ClipboardManager) m.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("kanz-ai", link)); Toast.makeText(m, "اتنسخ", Toast.LENGTH_SHORT).show(); })
      .setNeutralButton("مشاركة", (d, w) -> { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, link); m.startActivity(Intent.createChooser(i, "مشاركة")); })
      .setNegativeButton("رابط جديد", (d, w) -> open(m, true)).show();
  }
}
