import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Utility to resize game icon to all required sizes for Desktop and Android.
 *
 * Usage: java IconResizer <source_image_path>
 *
 * This will create all required icon sizes and place them in the correct locations.
 */
public class IconResizer {

    // Desktop icon sizes
    private static final int[] DESKTOP_SIZES = {16, 32, 48, 64, 128, 256};

    // Android mipmap sizes (DPI -> size in pixels)
    private static final int[][] ANDROID_SIZES = {
        {36, 0},  // ldpi
        {48, 1},  // mdpi
        {72, 2},  // hdpi
        {96, 3},  // xhdpi
        {144, 4}, // xxhdpi
        {192, 5}  // xxxhdpi
    };

    private static final String[] ANDROID_FOLDERS = {
        "mipmap-ldpi",
        "mipmap-mdpi",
        "mipmap-hdpi",
        "mipmap-xhdpi",
        "mipmap-xxhdpi",
        "mipmap-xxxhdpi"
    };

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java IconResizer <source_image_path>");
            System.out.println("Example: java IconResizer C:\\path\\to\\icon.png");
            return;
        }

        String sourcePath = args[0];
        File sourceFile = new File(sourcePath);

        if (!sourceFile.exists()) {
            System.err.println("Error: Source file not found: " + sourcePath);
            return;
        }

        try {
            BufferedImage sourceImage = ImageIO.read(sourceFile);
            if (sourceImage == null) {
                System.err.println("Error: Could not read image file");
                return;
            }

            System.out.println("Loaded source image: " + sourceImage.getWidth() + "x" + sourceImage.getHeight());

            // Get project root (relative to where this script is)
            String projectRoot = sourceFile.getParentFile().getAbsolutePath();
            if (projectRoot.endsWith("Custom-pixel-dungeon-2-master")) {
                // Already in project root
            } else {
                projectRoot = projectRoot + File.separator + "Custom-pixel-dungeon-2-master";
            }

            // Create desktop icons
            createDesktopIcons(sourceImage, projectRoot);

            // Create Android icons
            createAndroidIcons(sourceImage, projectRoot);

            System.out.println("\nIcon replacement complete!");
            System.out.println("Please rebuild the project: ./gradlew.bat clean && ./gradlew.bat desktop:debug");

        } catch (IOException e) {
            System.err.println("Error processing image: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void createDesktopIcons(BufferedImage source, String projectRoot) throws IOException {
        String desktopIconsDir = projectRoot + File.separator + "desktop" + File.separator +
                                  "src" + File.separator + "main" + File.separator +
                                  "assets" + File.separator + "icons";

        File dir = new File(desktopIconsDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        System.out.println("\n=== Creating Desktop Icons ===");

        // Create base icon (256x256)
        BufferedImage icon256 = resizeImage(source, 256, 256);
        saveImage(icon256, desktopIconsDir + File.separator + "icon.png");
        System.out.println("Created: icon.png (256x256)");

        // Create sized icons
        for (int size : DESKTOP_SIZES) {
            BufferedImage resized = resizeImage(source, size, size);
            String filename = "icon_" + size + ".png";
            saveImage(resized, desktopIconsDir + File.separator + filename);
            System.out.println("Created: " + filename + " (" + size + "x" + size + ")");
        }

        // Create windows.ico from 256x256 icon
        saveAsIco(icon256, desktopIconsDir + File.separator + "windows.ico");
        System.out.println("Created: windows.ico (256x256)");
    }

    private static void createAndroidIcons(BufferedImage source, String projectRoot) throws IOException {
        String[] buildTypes = {"main", "debug"};

        System.out.println("\n=== Creating Android Icons ===");

        for (String buildType : buildTypes) {
            String androidResDir = projectRoot + File.separator + "android" + File.separator +
                                   "src" + File.separator + buildType + File.separator + "res";

            for (int i = 0; i < ANDROID_FOLDERS.length; i++) {
                String folderName = ANDROID_FOLDERS[i];
                int size = ANDROID_SIZES[i][0];

                String folderPath = androidResDir + File.separator + folderName;
                File folder = new File(folderPath);
                if (!folder.exists()) {
                    folder.mkdirs();
                }

                // Create ic_launcher.png
                BufferedImage resized = resizeImage(source, size, size);
                saveImage(resized, folderPath + File.separator + "ic_launcher.png");

                // For adaptive icons, create foreground (slightly smaller to account for padding)
                // and background (solid color or the image itself)
                if (!folderName.equals("mipmap-ldpi")) {
                    // Foreground - the image with some padding (108dp canvas, 72dp safe zone)
                    int foregroundSize = (int)(size * 1.5); // 108/72 ratio
                    BufferedImage foreground = new BufferedImage(foregroundSize, foregroundSize, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g2d = foreground.createGraphics();
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    int offset = (foregroundSize - size) / 2;
                    g2d.drawImage(resizeImage(source, size, size), offset, offset, null);
                    g2d.dispose();
                    saveImage(foreground, folderPath + File.separator + "ic_launcher_foreground.png");

                    // Background - solid dark blue/purple (matching the cosmic theme)
                    BufferedImage background = new BufferedImage(foregroundSize, foregroundSize, BufferedImage.TYPE_INT_ARGB);
                    g2d = background.createGraphics();
                    g2d.setColor(new java.awt.Color(0x0A, 0x0A, 0x2E)); // Dark cosmic blue
                    g2d.fillRect(0, 0, foregroundSize, foregroundSize);
                    g2d.dispose();
                    saveImage(background, folderPath + File.separator + "ic_launcher_background.png");

                    // Monochrome - grayscale version
                    BufferedImage mono = new BufferedImage(foregroundSize, foregroundSize, BufferedImage.TYPE_INT_ARGB);
                    g2d = mono.createGraphics();
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2d.drawImage(resizeImage(toGrayscale(source), size, size), offset, offset, null);
                    g2d.dispose();
                    saveImage(mono, folderPath + File.separator + "ic_launcher_monochrome.png");
                }

                System.out.println("Created: " + buildType + "/" + folderName + "/ic_launcher*.png (" + size + "x" + size + ")");
            }
        }
    }

    private static BufferedImage resizeImage(BufferedImage original, int width, int height) {
        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = resized.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(original, 0, 0, width, height, null);
        g2d.dispose();
        return resized;
    }

    private static BufferedImage toGrayscale(BufferedImage original) {
        BufferedImage gray = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                int rgb = original.getRGB(x, y);
                int alpha = (rgb >> 24) & 0xFF;
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                int avg = (red + green + blue) / 3;
                int grayRgb = (alpha << 24) | (avg << 16) | (avg << 8) | avg;
                gray.setRGB(x, y, grayRgb);
            }
        }
        return gray;
    }

    private static void saveImage(BufferedImage image, String path) throws IOException {
        File file = new File(path);
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
    }

    /**
     * Saves a BufferedImage as a Windows ICO file.
     * For simplicity, this wraps a single PNG image into the ICO container.
     */
    private static void saveAsIco(BufferedImage image, String path) throws IOException {
        byte[] pngData;
        try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            pngData = baos.toByteArray();
        }

        File file = new File(path);
        file.getParentFile().mkdirs();
        
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(file)) {
            // ICO Header (6 bytes)
            fos.write(new byte[]{0, 0}); // Reserved
            fos.write(new byte[]{1, 0}); // Type (1 = Icon)
            fos.write(new byte[]{1, 0}); // Count (1 image)

            // ICO Directory Entry (16 bytes)
            int width = image.getWidth();
            int height = image.getHeight();
            fos.write((byte) (width >= 256 ? 0 : width));
            fos.write((byte) (height >= 256 ? 0 : height));
            fos.write(0); // Color palette
            fos.write(0); // Reserved
            fos.write(new byte[]{1, 0}); // Color planes
            fos.write(new byte[]{32, 0}); // Bits per pixel

            // Size of image data
            int size = pngData.length;
            fos.write((byte) (size & 0xFF));
            fos.write((byte) ((size >> 8) & 0xFF));
            fos.write((byte) ((size >> 16) & 0xFF));
            fos.write((byte) ((size >> 24) & 0xFF));

            // Offset of image data (Header + Directory Entry = 22)
            int offset = 22;
            fos.write((byte) (offset & 0xFF));
            fos.write((byte) ((offset >> 8) & 0xFF));
            fos.write((byte) ((offset >> 16) & 0xFF));
            fos.write((byte) ((offset >> 24) & 0xFF));

            // Image data
            fos.write(pngData);
        }
    }
}
