import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Mede o relógio nas capturas dos dois emuladores usados na integração contínua. */
class VerificarBarra {
    private static double linear(int channel) {
        double c = (channel & 255) / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double luminance(int rgb) {
        return 0.2126 * linear(rgb >> 16) + 0.7152 * linear(rgb >> 8) + 0.0722 * linear(rgb);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 4) throw new IllegalArgumentException("Informe API, densidade e as capturas.");
        int api = Integer.parseInt(args[0]);
        int height = Math.round(24 * Integer.parseInt(args[1]) / 160f);
        boolean passed = true;
        for (int i = 2; i < args.length; i++) {
            File file = new File(args[i]);
            String name = file.getName();
            if (!name.matches("(night|live|resume)-(no|yes)[.]png")) {
                throw new IllegalArgumentException("Captura inesperada: " + name);
            }
            boolean dark = name.endsWith("-yes.png");
            BufferedImage shot = ImageIO.read(file);
            int width = shot.getWidth();
            // AVD sem recorte central. O relógio está à direita no Android 8 e à esquerda no 17.
            double background = luminance(shot.getRGB(width / 2, height / 2));
            int left = api >= 28 ? 0 : width * 86 / 100;
            int right = api >= 28 ? width / 4 : width;
            double[] levels = new double[(right - left) * height];
            int n = 0;
            for (int y = 0; y < height; y++) {
                for (int x = left; x < right; x++) levels[n++] = luminance(shot.getRGB(x, y));
            }
            // O percentil evita aceitar um pixel isolado ou a borda suavizada de uma letra.
            Arrays.sort(levels);
            double ink = levels[dark ? n - 1 - n / 100 : n / 100];
            double contrast = dark ? (ink + 0.05) / (background + 0.05)
                    : (background + 0.05) / (ink + 0.05);
            boolean correctTheme = dark ? background < 0.1 : background > 0.7;
            boolean ok = correctTheme && contrast >= 4.5;
            System.out.printf(Locale.ROOT, "Barra de status API %d %s %.2f:1 %s%n",
                    api, name, contrast, ok ? "OK" : "FALHA");
            passed &= ok;
        }
        if (!passed) throw new AssertionError("Tema incorreto ou contraste do relógio inferior a 4,5:1.");
    }
}
