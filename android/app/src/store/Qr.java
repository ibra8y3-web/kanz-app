package store.almasdar;

/**
 * A small QR Code encoder, byte mode, error correction level L, versions 1-10.
 *
 * Kanz draws the QR on the phone instead of downloading a picture, so the QR,
 * the share text and the NAYR code all carry the same address: the one this
 * class is handed. No network, no third-party library, nothing that can drift
 * from the other two surfaces.
 *
 * Written from the QR Code specification (ISO/IEC 18004). The tests compare the
 * module matrix it produces with an independent encoder for the same input.
 */
final class Qr {
    private Qr() {}

    /** Modules per side for a version. */
    private static int size(int ver) { return 17 + 4 * ver; }

    /** Error-correction codewords per block, and the block layout, for level L. */
    private static int[] blocks(int ver) {
        // {ecCodewordsPerBlock, group1Blocks, group1DataCodewords, group2Blocks, group2DataCodewords}
        switch (ver) {
            case 1: return new int[]{7, 1, 19, 0, 0};
            case 2: return new int[]{10, 1, 34, 0, 0};
            case 3: return new int[]{15, 1, 55, 0, 0};
            case 4: return new int[]{20, 1, 80, 0, 0};
            case 5: return new int[]{26, 1, 108, 0, 0};
            case 6: return new int[]{18, 2, 68, 0, 0};
            case 7: return new int[]{20, 2, 78, 0, 0};
            case 8: return new int[]{24, 2, 97, 0, 0};
            case 9: return new int[]{30, 2, 116, 0, 0};
            case 10: return new int[]{18, 2, 68, 2, 69};
            default: return null;
        }
    }

    private static int dataCodewords(int ver) {
        int[] b = blocks(ver);
        return b[1] * b[2] + b[3] * b[4];
    }

    /** Alignment pattern centre coordinates. */
    private static int[] align(int ver) {
        switch (ver) {
            case 1: return new int[]{};
            case 2: return new int[]{6, 18};
            case 3: return new int[]{6, 22};
            case 4: return new int[]{6, 26};
            case 5: return new int[]{6, 30};
            case 6: return new int[]{6, 34};
            case 7: return new int[]{6, 22, 38};
            case 8: return new int[]{6, 24, 42};
            case 9: return new int[]{6, 26, 46};
            case 10: return new int[]{6, 28, 50};
            default: return new int[]{};
        }
    }

    /**
     * Encode `text` (UTF-8 bytes) and return the module matrix, true = dark.
     * Returns null when the text does not fit in version 10 at level L.
     */
    static boolean[][] encode(String text) {
        byte[] data;
        try { data = text.getBytes("UTF-8"); } catch (Exception e) { data = text.getBytes(); }
        int ver = 0;
        for (int v = 1; v <= 10; v++) {
            int countBits = v <= 9 ? 8 : 16;
            if (data.length * 8 + 4 + countBits <= dataCodewords(v) * 8) { ver = v; break; }
        }
        if (ver == 0) return null;

        int countBits = ver <= 9 ? 8 : 16;
        int capacity = dataCodewords(ver) * 8;
        Bits bb = new Bits(capacity);
        bb.append(0b0100, 4);              // byte mode
        bb.append(data.length, countBits);
        for (byte b : data) bb.append(b & 0xFF, 8);
        int term = Math.min(4, capacity - bb.len);
        bb.append(0, term);
        bb.append(0, (8 - bb.len % 8) % 8);
        for (int pad = 0xEC; bb.len < capacity; pad ^= 0xEC ^ 0x11) bb.append(pad, 8);

        int[] codewords = addEcc(bb.bytes(), ver);
        boolean[][] m = build(ver, codewords);
        int mask = bestMask(m);
        applyMask(m, mask);
        drawFormat(m, null, mask);
        return m;
    }

    // ---- data ----

    private static final class Bits {
        final byte[] buf;
        int len;
        Bits(int bytes) { buf = new byte[bytes]; }
        void append(int value, int bits) {
            for (int i = bits - 1; i >= 0; i--) {
                if (((value >>> i) & 1) != 0) buf[len >>> 3] |= (byte) (0x80 >>> (len & 7));
                len++;
            }
        }
        byte[] bytes() { return buf; }
    }

    private static int[] addEcc(byte[] data, int ver) {
        int[] b = blocks(ver);
        int ecLen = b[0], g1 = b[1], d1 = b[2], g2 = b[3], d2 = b[4];
        int[] gen = rsGenerator(ecLen);
        int[] out = new int[data.length + ecLen * (g1 + g2)];
        int pos = 0, outPos = 0;
        int[][] ecBlocks = new int[g1 + g2][];
        int[][] dataBlocks = new int[g1 + g2][];
        for (int i = 0; i < g1 + g2; i++) {
            int len = i < g1 ? d1 : d2;
            dataBlocks[i] = new int[len];
            for (int j = 0; j < len; j++) dataBlocks[i][j] = data[pos++] & 0xFF;
            ecBlocks[i] = rsRemainder(dataBlocks[i], gen);
        }
        int maxData = Math.max(d1, d2);
        for (int j = 0; j < maxData; j++)
            for (int i = 0; i < g1 + g2; i++)
                if (j < dataBlocks[i].length) out[outPos++] = dataBlocks[i][j];
        for (int j = 0; j < ecLen; j++)
            for (int i = 0; i < g1 + g2; i++)
                out[outPos++] = ecBlocks[i][j];
        return out;
    }

    private static int[] rsGenerator(int degree) {
        int[] result = new int[degree];
        result[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                result[j] = gfMul(result[j], root);
                if (j + 1 < degree) result[j] ^= result[j + 1];
            }
            root = gfMul(root, 2);
        }
        return result;
    }

    private static int[] rsRemainder(int[] data, int[] gen) {
        int[] result = new int[gen.length];
        for (int d : data) {
            int factor = d ^ result[0];
            System.arraycopy(result, 1, result, 0, result.length - 1);
            result[result.length - 1] = 0;
            for (int i = 0; i < result.length; i++) result[i] ^= gfMul(gen[i], factor);
        }
        return result;
    }

    private static int gfMul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z & 0xFF;
    }

    // ---- matrix ----

    private static boolean[][] build(int ver, int[] codewords) {
        int n = size(ver);
        boolean[][] m = new boolean[n][n];
        boolean[][] fn = new boolean[n][n];   // function modules: not data

        for (int i = 0; i < n; i++) {         // timing patterns
            set(m, fn, 6, i, i % 2 == 0);
            set(m, fn, i, 6, i % 2 == 0);
        }
        finder(m, fn, 3, 3);
        finder(m, fn, n - 4, 3);
        finder(m, fn, 3, n - 4);

        int[] al = align(ver);
        for (int i = 0; i < al.length; i++) {
            for (int j = 0; j < al.length; j++) {
                if ((i == 0 && j == 0) || (i == 0 && j == al.length - 1) || (i == al.length - 1 && j == 0)) continue;
                alignment(m, fn, al[i], al[j]);
            }
        }
        drawFormat(m, fn, 0);
        if (ver >= 7) drawVersion(m, fn, ver);

        int bit = 0, total = codewords.length * 8;
        for (int right = n - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < n; vert++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean upward = ((right + 1) & 2) == 0;
                    int y = upward ? n - 1 - vert : vert;
                    if (!fn[y][x] && bit < total) {
                        m[y][x] = ((codewords[bit >>> 3] >>> (7 - (bit & 7))) & 1) != 0;
                        bit++;
                    }
                }
            }
        }
        return m;
    }

    private static void set(boolean[][] m, boolean[][] fn, int x, int y, boolean dark) {
        int n = m.length;
        if (x < 0 || y < 0 || x >= n || y >= n) return;
        m[y][x] = dark;
        if (fn != null) fn[y][x] = true;
    }

    private static void finder(boolean[][] m, boolean[][] fn, int cx, int cy) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int dist = Math.max(Math.abs(dx), Math.abs(dy));
                set(m, fn, cx + dx, cy + dy, dist != 2 && dist != 4);
            }
        }
    }

    private static void alignment(boolean[][] m, boolean[][] fn, int cx, int cy) {
        for (int dy = -2; dy <= 2; dy++)
            for (int dx = -2; dx <= 2; dx++)
                set(m, fn, cx + dx, cy + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
    }

    private static void drawFormat(boolean[][] m, boolean[][] fn, int mask) {
        // fn is null when the format area is already marked as function modules.
        int data = 0b01 << 3 | mask;          // level L = 01
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(m, fn, 8, i, bit(bits, i));
        set(m, fn, 8, 7, bit(bits, 6));
        set(m, fn, 8, 8, bit(bits, 7));
        set(m, fn, 7, 8, bit(bits, 8));
        for (int i = 9; i < 15; i++) set(m, fn, 14 - i, 8, bit(bits, i));
        int n = m.length;
        for (int i = 0; i < 8; i++) set(m, fn, n - 1 - i, 8, bit(bits, i));
        for (int i = 8; i < 15; i++) set(m, fn, 8, n - 15 + i, bit(bits, i));
        set(m, fn, 8, n - 8, true);           // dark module
    }

    private static boolean bit(int v, int i) { return ((v >>> i) & 1) != 0; }

    private static void drawVersion(boolean[][] m, boolean[][] fn, int ver) {
        int rem = ver;
        for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
        int bits = ver << 12 | rem;
        int n = m.length;
        for (int i = 0; i < 18; i++) {
            boolean b = bit(bits, i);
            int a = n - 11 + i % 3, c = i / 3;
            set(m, fn, a, c, b);
            set(m, fn, c, a, b);
        }
    }

    // ---- mask ----

    private static void applyMask(boolean[][] m, int mask) {
        int n = m.length;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                boolean invert;
                switch (mask) {
                    case 0: invert = (x + y) % 2 == 0; break;
                    case 1: invert = y % 2 == 0; break;
                    case 2: invert = x % 3 == 0; break;
                    case 3: invert = (x + y) % 3 == 0; break;
                    case 4: invert = (x / 3 + y / 2) % 2 == 0; break;
                    case 5: invert = x * y % 2 + x * y % 3 == 0; break;
                    case 6: invert = (x * y % 2 + x * y % 3) % 2 == 0; break;
                    default: invert = ((x + y) % 2 + x * y % 3) % 2 == 0; break;
                }
                if (invert && !isFunction(m, x, y)) m[y][x] = !m[y][x];
            }
        }
    }

    /** Function modules are the ones a mask must not touch; they are re-derived here. */
    private static boolean isFunction(boolean[][] m, int x, int y) {
        int n = m.length;
        if (x == 6 || y == 6) return true;
        if (x < 9 && y < 9) return true;
        if (x >= n - 8 && y < 9) return true;
        if (x < 9 && y >= n - 8) return true;
        int ver = (n - 17) / 4;
        int[] al = align(ver);
        for (int a : al)
            for (int b : al) {
                if ((a == 6 && b == 6) || (a == 6 && b == al[al.length - 1]) || (a == al[al.length - 1] && b == 6)) continue;
                if (Math.abs(x - a) <= 2 && Math.abs(y - b) <= 2) return true;
            }
        if (ver >= 7 && ((x >= n - 11 && y < 6) || (y >= n - 11 && x < 6))) return true;
        return false;
    }

    private static int bestMask(boolean[][] base) {
        int best = 0;
        long bestScore = Long.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            boolean[][] m = copy(base);
            applyMask(m, mask);
            drawFormat(m, null, mask);
            long s = penalty(m);
            if (s < bestScore) { bestScore = s; best = mask; }
        }
        return best;
    }

    private static boolean[][] copy(boolean[][] src) {
        boolean[][] out = new boolean[src.length][];
        for (int i = 0; i < src.length; i++) out[i] = src[i].clone();
        return out;
    }

    private static long penalty(boolean[][] m) {
        int n = m.length;
        long score = 0;
        for (int y = 0; y < n; y++) score += lineRun(m, y, true);
        for (int x = 0; x < n; x++) score += lineRun(m, x, false);
        for (int y = 0; y < n - 1; y++)
            for (int x = 0; x < n - 1; x++) {
                boolean c = m[y][x];
                if (c == m[y][x + 1] && c == m[y + 1][x] && c == m[y + 1][x + 1]) score += 3;
            }
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                if (x + 10 < n && pattern(m, x, y, 1, 0)) score += 40;
                if (y + 10 < n && pattern(m, x, y, 0, 1)) score += 40;
            }
        int dark = 0;
        for (boolean[] row : m) for (boolean c : row) if (c) dark++;
        int total = n * n;
        int k = (int) (Math.abs(dark * 20 - total * 10) / total);
        score += k * 10;
        return score;
    }

    private static long lineRun(boolean[][] m, int i, boolean row) {
        int n = m.length;
        long score = 0;
        boolean prev = row ? m[i][0] : m[0][i];
        int run = 1;
        for (int j = 1; j < n; j++) {
            boolean c = row ? m[i][j] : m[j][i];
            if (c == prev) {
                run++;
                if (run == 5) score += 3;
                else if (run > 5) score += 1;
            } else { prev = c; run = 1; }
        }
        return score;
    }

    /** The 1:1:3:1:1 finder-like pattern with four light modules on one side. */
    private static boolean pattern(boolean[][] m, int x, int y, int dx, int dy) {
        int n = m.length;
        int[] want = {1, 0, 1, 1, 1, 0, 1};
        for (int i = 0; i < 7; i++) {
            int xx = x + dx * i, yy = y + dy * i;
            if (xx < 0 || yy < 0 || xx >= n || yy >= n) return false;
            if ((m[yy][xx] ? 1 : 0) != want[i]) return false;
        }
        // four light modules before or after
        int bx = x - dx * 4, by = y - dy * 4;
        boolean before = true;
        for (int i = 0; i < 4; i++) {
            int xx = bx + dx * i, yy = by + dy * i;
            if (xx < 0 || yy < 0 || xx >= n || yy >= n || m[yy][xx]) { before = false; break; }
        }
        int ax = x + dx * 7, ay = y + dy * 7;
        boolean after = true;
        for (int i = 0; i < 4; i++) {
            int xx = ax + dx * i, yy = ay + dy * i;
            if (xx < 0 || yy < 0 || xx >= n || yy >= n || m[yy][xx]) { after = false; break; }
        }
        return before || after;
    }
}
