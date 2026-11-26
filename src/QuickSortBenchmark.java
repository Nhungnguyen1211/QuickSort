import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Random;

/**
 * Do toc do QuickSort (co cutoff sang Insertion Sort) voi cutoff tu 0 den 10.
 * Ket qua: in ra console, ghi file cutoff_results.csv va ve bieu do cutoff_chart.png.
 * Khong can thu vien ngoai, chi can JDK.
 *
 * Bien dich:  javac QuickSortBenchmark.java
 * Chay:       java QuickSortBenchmark            (mac dinh N = 1_000_000)
 *             java QuickSortBenchmark 2000000    (tuy chinh N)
 */
public class QuickSortBenchmark {

    // ---------- Thuat toan ----------
    private static int CUTOFF = 10; // thay doi trong luc benchmark nen khong de final

    private static void sort(Comparable[] a) {
        sort(a, 0, a.length - 1);
    }

    private static void sort(Comparable[] a, int lo, int hi) {
        if (hi <= lo) return; // mang rong hoac 1 phan tu (can thiet khi CUTOFF = 0)
        if (hi <= lo + CUTOFF - 1) {
            insertionSort(a, lo, hi);
            return;
        }
        int j = partition(a, lo, hi);
        sort(a, lo, j - 1);
        sort(a, j + 1, hi);
    }

    private static int partition(Comparable[] a, int lo, int hi) {
        int i = lo, j = hi + 1;
        Comparable v = a[lo];
        while (true) {
            while (less(a[++i], v)) if (i == hi) break;
            while (less(v, a[--j])) if (j == lo) break;
            if (i >= j) break;
            exch(a, i, j);
        }
        exch(a, lo, j);
        return j;
    }

    private static void insertionSort(Comparable[] a, int lo, int hi) {
        for (int i = lo + 1; i <= hi; i++)
            for (int j = i; j > lo && less(a[j], a[j - 1]); j--)
                exch(a, j, j - 1);
    }

    @SuppressWarnings("unchecked")
    private static boolean less(Comparable v, Comparable w) {
        return v.compareTo(w) < 0;
    }

    private static void exch(Comparable[] a, int i, int j) {
        Comparable t = a[i];
        a[i] = a[j];
        a[j] = t;
    }

    private static boolean isSorted(Comparable[] a) {
        for (int i = 1; i < a.length; i++)
            if (less(a[i], a[i - 1])) return false;
        return true;
    }

    // ---------- Benchmark ----------
    static final int MIN_CUTOFF = 0;
    static final int MAX_CUTOFF = 10;

    public static void main(String[] args) throws Exception {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 1_000_000;
        int rounds = 15;   // so lan do cho moi cutoff (lay trung vi)
        int warmup = 3;    // so vong khoi dong de JIT toi uu

        System.out.println("N = " + n + ", so vong do = " + rounds + ", khoi dong = " + warmup);
        System.out.println("CPU: " + Runtime.getRuntime().availableProcessors() + " luong, Java "
                + System.getProperty("java.version"));

        // Du lieu ngau nhien co dinh seed de moi cutoff sort cung mot mang
        Random rnd = new Random(12345);
        Integer[] original = new Integer[n];
        for (int i = 0; i < n; i++) original[i] = rnd.nextInt();

        int k = MAX_CUTOFF - MIN_CUTOFF + 1;
        double[][] times = new double[k][rounds]; // mili-giay

        // Khoi dong JIT
        System.out.println("Dang khoi dong JIT...");
        for (int w = 0; w < warmup; w++) {
            for (int c = MIN_CUTOFF; c <= MAX_CUTOFF; c++) {
                CUTOFF = c;
                Integer[] a = original.clone();
                sort(a);
            }
        }

        // Do thuc te: xen ke cac cutoff trong moi vong de tranh sai lech do nhiet/CPU
        for (int r = 0; r < rounds; r++) {
            for (int c = MIN_CUTOFF; c <= MAX_CUTOFF; c++) {
                CUTOFF = c;
                Integer[] a = original.clone();
                long start = System.nanoTime();
                sort(a);
                long end = System.nanoTime();
                if (!isSorted(a)) throw new IllegalStateException("Sap xep sai voi cutoff = " + c);
                times[c - MIN_CUTOFF][r] = (end - start) / 1e6;
            }
            System.out.printf("Hoan thanh vong %d/%d%n", r + 1, rounds);
        }

        // Thong ke: trung vi, nho nhat, trung binh
        double[] median = new double[k];
        double[] min = new double[k];
        double[] mean = new double[k];
        for (int i = 0; i < k; i++) {
            double[] t = times[i].clone();
            Arrays.sort(t);
            median[i] = (rounds % 2 == 1) ? t[rounds / 2] : (t[rounds / 2 - 1] + t[rounds / 2]) / 2;
            min[i] = t[0];
            mean[i] = Arrays.stream(t).average().orElse(0);
        }

        System.out.println();
        System.out.println("Cutoff | Trung vi (ms) | Nho nhat (ms) | Trung binh (ms)");
        System.out.println("-------+---------------+---------------+----------------");
        int best = 0;
        for (int i = 0; i < k; i++) {
            System.out.printf("%6d | %13.2f | %13.2f | %15.2f%n", MIN_CUTOFF + i, median[i], min[i], mean[i]);
            if (median[i] < median[best]) best = i;
        }
        System.out.printf("%nCutoff nhanh nhat (theo trung vi): %d (%.2f ms)%n", MIN_CUTOFF + best, median[best]);

        try (PrintWriter pw = new PrintWriter("cutoff_results.csv")) {
            pw.println("cutoff,median_ms,min_ms,mean_ms");
            for (int i = 0; i < k; i++)
                pw.printf(java.util.Locale.ROOT, "%d,%.3f,%.3f,%.3f%n", MIN_CUTOFF + i, median[i], min[i], mean[i]);
        }

        drawChart(median, min, best, n, "cutoff_chart.png");
        System.out.println("Da luu: cutoff_results.csv va cutoff_chart.png");
    }

    // ---------- Ve bieu do bang Java2D (khong can thu vien) ----------
    private static void drawChart(double[] median, double[] min, int best, int n, String file) throws Exception {
        System.setProperty("java.awt.headless", "true");
        int W = 1000, H = 620;
        int left = 90, right = 40, top = 80, bottom = 90;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);

        int k = median.length;
        double lo = Double.MAX_VALUE, hi = 0;
        for (int i = 0; i < k; i++) {
            lo = Math.min(lo, Math.min(median[i], min[i]));
            hi = Math.max(hi, Math.max(median[i], min[i]));
        }
        double pad = (hi - lo) * 0.15 + 1e-9;
        double yMin = Math.max(0, lo - pad), yMax = hi + pad;

        int pw = W - left - right, ph = H - top - bottom;

        // Tieu de
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        String title = "Thoi gian QuickSort theo CUTOFF (N = " + String.format("%,d", n) + ")";
        g.drawString(title, left, 40);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(Color.GRAY);
        g.drawString("Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name"), left, 62);

        // Luoi + truc Y
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        int yTicks = 6;
        for (int t = 0; t <= yTicks; t++) {
            double v = yMin + (yMax - yMin) * t / yTicks;
            int y = top + ph - (int) (ph * t / (double) yTicks);
            g.setColor(new Color(225, 225, 225));
            g.drawLine(left, y, left + pw, y);
            g.setColor(Color.DARK_GRAY);
            String s = String.format("%.0f", v);
            g.drawString(s, left - 10 - g.getFontMetrics().stringWidth(s), y + 4);
        }

        // Truc X
        int[] xs = new int[k];
        for (int i = 0; i < k; i++) {
            xs[i] = left + (int) (pw * i / (double) (k - 1));
            g.setColor(Color.DARK_GRAY);
            String s = String.valueOf(MIN_CUTOFF + i);
            g.drawString(s, xs[i] - g.getFontMetrics().stringWidth(s) / 2, top + ph + 22);
        }
        g.setColor(Color.BLACK);
        g.drawLine(left, top, left, top + ph);
        g.drawLine(left, top + ph, left + pw, top + ph);

        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString("CUTOFF", left + pw / 2 - 25, top + ph + 52);
        Graphics2D gr = (Graphics2D) g.create();
        gr.rotate(-Math.PI / 2);
        gr.setFont(new Font("SansSerif", Font.BOLD, 14));
        gr.setColor(Color.BLACK);
        gr.drawString("Thoi gian (ms)", -(top + ph / 2 + 50), 30);
        gr.dispose();

        // Duong nho nhat (net dut, xam) va trung vi (xanh)
        drawSeries(g, xs, min, yMin, yMax, top, ph, new Color(150, 150, 150), true);
        drawSeries(g, xs, median, yMin, yMax, top, ph, new Color(30, 100, 200), false);

        // Danh dau cutoff tot nhat
        int bx = xs[best];
        int by = top + ph - (int) (ph * (median[best] - yMin) / (yMax - yMin));
        g.setColor(new Color(220, 50, 50));
        g.fillOval(bx - 8, by - 8, 16, 16);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        String bt = "Tot nhat: cutoff = " + (MIN_CUTOFF + best) + " (" + String.format("%.1f", median[best]) + " ms)";
        int tw = g.getFontMetrics().stringWidth(bt);
        int tx = Math.min(bx - tw / 2, left + pw - tw);
        g.drawString(bt, Math.max(left, tx), by - 16);

        // Chu thich
        int lx = left + pw - 210, ly = top + 10;
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(30, 100, 200));
        g.drawLine(lx, ly, lx + 30, ly);
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("Trung vi", lx + 38, ly + 4);
        g.setColor(new Color(150, 150, 150));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
        g.drawLine(lx + 105, ly, lx + 135, ly);
        g.setColor(Color.BLACK);
        g.drawString("Nho nhat", lx + 143, ly + 4);

        g.dispose();
        ImageIO.write(img, "png", new File(file));
    }

    private static void drawSeries(Graphics2D g, int[] xs, double[] v, double yMin, double yMax,
                                   int top, int ph, Color c, boolean dashed) {
        g.setColor(c);
        g.setStroke(dashed
                ? new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f)
                : new BasicStroke(3f));
        int[] ys = new int[v.length];
        for (int i = 0; i < v.length; i++)
            ys[i] = top + ph - (int) (ph * (v[i] - yMin) / (yMax - yMin));
        for (int i = 0; i + 1 < v.length; i++) g.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i < v.length; i++) g.fillOval(xs[i] - 4, ys[i] - 4, 8, 8);
    }
    
}
