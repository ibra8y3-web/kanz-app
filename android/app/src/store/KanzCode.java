package store.almasdar;

import android.graphics.Bitmap;
import nayr.sdk.NayrNative;

/**
 * The NAYR code Kanz shows for an app: the circular mark, generated on the
 * phone by the NAYR engine from the app's page address.
 *
 * This is the NAYR code only. The QR shown by showQr() is a separate surface
 * and is not built, drawn or read here.
 *
 * Only generation lives here. Reading a NAYR code back is not wired into Kanz
 * yet, because the NAYR reader is not proven on a device.
 */
final class KanzCode {
    private KanzCode() {}

    static String payload(String shareUrl) {
        return shareUrl;
    }

    /**
     * Draw the mark for a payload, in the published colours. Returns null when
     * the payload does not fit or the engine is not loaded, so the caller shows
     * a message instead of an empty box.
     */
    static Bitmap render(String text, int size) {
        try {
            byte[] stream = NayrNative.opticalStream(5 /* URI */, null, text.getBytes("UTF-8"));
            if (stream == null) return null;
            int cap = NayrNative.opticalCapacity(size);
            if (stream.length > cap) return null;
            byte[] raw = NayrNative.opticalRenderRgb(stream, size);
            if (raw == null || raw.length < 8) return null;
            int w = ((raw[0] & 0xFF) << 24) | ((raw[1] & 0xFF) << 16) | ((raw[2] & 0xFF) << 8) | (raw[3] & 0xFF);
            int h = ((raw[4] & 0xFF) << 24) | ((raw[5] & 0xFF) << 16) | ((raw[6] & 0xFF) << 8) | (raw[7] & 0xFF);
            int[] px = new int[w * h];
            for (int i = 0; i < px.length; i++) {
                int r = raw[8 + i * 3] & 0xFF;
                int g = raw[9 + i * 3] & 0xFF;
                int b = raw[10 + i * 3] & 0xFF;
                px[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
            return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
        } catch (Throwable t) {
            return null;
        }
    }
}
