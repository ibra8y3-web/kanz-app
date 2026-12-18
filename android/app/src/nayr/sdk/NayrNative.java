package nayr.sdk;

/**
 * The NAYR engine, as Kanz uses it: a thin Java door onto the same native
 * library the NAYR app ships.
 *
 * Kanz is a plain javac build with no Kotlin, so this class is written in Java
 * with the exact package and method names the native side exports
 * (Java_nayr_sdk_NayrNative_*). The byte formats are the SDK's own: a stream is
 * [length u32][type u8][label length u8][label][data], and a picture is RGB with
 * three bytes per pixel.
 */
public final class NayrNative {
    static {
        System.loadLibrary("nayr_jni");
    }

    private NayrNative() {}

    public static native int opticalCapacity(int size);

    public static native byte[] opticalStream(int type, String label, byte[] data);

    public static native byte[] opticalRenderRgb(byte[] stream, int size);

    public static native byte[] opticalDecodeRgb(byte[] rgb, int width, int height);

    public static final int DOT = 0xFF111111;
    public static final int MARK = 0xFF5B2BFF;
    public static final int PAPER = 0xFFFFFFFF;
    public static final int SIZE = 1024;
}
