package cr.luis.escritorio;

/** Deriva todos los colores de la interfaz a partir de un color semilla. Sin dependencias de Android. */
final class Paleta {
    final int panel, vidrio, widget, tarjeta, acento, acentoVivo, acentoClaro, icono, iconoFondo, suave, tenue, tinte;

    Paleta(int seed) {
        float[] c = hsl(seed);
        float h = c[0];
        // Un fondo casi gris produce una interfaz casi neutra.
        float k = c[1] < 0.12f ? 0.15f : 1f;
        float s = Math.max(0.30f, c[1]) * k;
        panel = argb(0xF5, h, Math.min(s, 0.40f), 0.18f);
        vidrio = argb(0x4D, h, Math.min(s, 0.55f), 0.80f);
        widget = argb(0x59, h, Math.min(s, 0.30f), 0.68f);
        tarjeta = argb(0xFF, h, Math.min(s, 0.38f), 0.24f);
        float sa = Math.max(0.55f, Math.min(c[1], 0.85f)) * k, la = 0.56f;
        // El texto blanco sobre el acento debe seguir leyéndose (amarillos y verdes se oscurecen).
        while (la > 0.20f && contrasteBlanco(argb(0xFF, h, sa, la)) < 3.2) la -= 0.02f;
        acento = argb(0xFF, h, sa, la);
        acentoVivo = argb(0xFF, h, sa, Math.min(0.80f, la + 0.12f));
        acentoClaro = argb(0xFF, h, 0.90f * k, 0.82f);
        iconoFondo = argb(0xFF, h, 0.70f * k, 0.90f);
        icono = argb(0xFF, h, 0.65f * k, 0.28f);
        suave = argb(0xFF, h, 0.45f * k, 0.91f);
        tenue = argb(0xFF, h, 0.30f * k, 0.74f);
        tinte = argb(0xFF, h, sa, 0.68f);
    }

    static float[] hsl(int rgb) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min, l = (max + min) / 2, h = 0, s = 0;
        if (d > 0) {
            s = d / (1 - Math.abs(2 * l - 1));
            if (max == r) h = ((g - b) / d + 6) % 6;
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h *= 60;
        }
        return new float[] { h, Math.min(1, s), l };
    }

    static int argb(int a, float h, float s, float l) {
        float c = (1 - Math.abs(2 * l - 1)) * s, x = c * (1 - Math.abs(h / 60 % 2 - 1)), m = l - c / 2;
        float r = 0, g = 0, b = 0;
        if (h < 60) { r = c; g = x; } else if (h < 120) { r = x; g = c; } else if (h < 180) { g = c; b = x; }
        else if (h < 240) { g = x; b = c; } else if (h < 300) { r = x; b = c; } else { r = c; b = x; }
        return a << 24 | Math.round((r + m) * 255) << 16 | Math.round((g + m) * 255) << 8 | Math.round((b + m) * 255);
    }

    private static double linear(int v) {
        double x = v / 255.0;
        return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
    }

    static double contrasteBlanco(int c) {
        double lum = 0.2126 * linear(c >> 16 & 255) + 0.7152 * linear(c >> 8 & 255) + 0.0722 * linear(c & 255);
        return 1.05 / (lum + 0.05);
    }

    /** El primer color con suficiente saturación; si ninguno la tiene, el principal. */
    static int elegir(int[] colors) {
        for (int c : colors) {
            float[] x = hsl(c);
            if (x[1] >= 0.22f && x[2] >= 0.10f && x[2] <= 0.90f) return c;
        }
        return colors[0];
    }
}
