import javax.imageio.ImageIO;
import java.awt.Image;
import java.io.File;
import java.net.URL;

/**
 * Loads an image from the working directory, the classpath, or one of the
 * usual asset folders. Missing images no longer break the game: callers can
 * check isLoaded() and fall back to drawn shapes.
 */
public class Sprite {

    private Image image;
    private final String path;

    public Sprite(String imagePath) {
        this.path = imagePath;
        this.image = load(imagePath);
    }

    public static Image load(String imagePath) {
        Image img = tryFile(new File(imagePath));
        if (img != null) return img;

        try {
            URL url = Sprite.class.getClassLoader().getResource(imagePath);
            if (url != null) {
                img = ImageIO.read(url);
                if (img != null) return img;
            }
        } catch (Exception ignored) {
            // fall through to the file based fallbacks
        }

        String[] prefixes = {"src/", "assets/", "resources/", "../"};
        for (String prefix : prefixes) {
            img = tryFile(new File(prefix + imagePath));
            if (img != null) return img;
        }

        System.err.println("Warning: could not load image: " + imagePath);
        return null;
    }

    private static Image tryFile(File file) {
        if (!file.isFile()) return null;
        try {
            return ImageIO.read(file);
        } catch (Exception ignored) {
            return null;
        }
    }

    public boolean isLoaded() {
        return image != null;
    }

    public Image getImage() {
        return image;
    }

    public void setImage(String imagePath) {
        this.image = load(imagePath);
    }

    public String getPath() {
        return path;
    }
}
