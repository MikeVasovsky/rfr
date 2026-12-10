package io.student.rangiffler.visual;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import com.github.romankh3.image.comparison.model.ImageComparisonState;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;
import javax.imageio.ImageIO;

/**
 * Сравнение фактического PNG с эталоном из {@link BaselineStore} через image-comparison.
 */
public final class ScreenshotAssertions {

  private final BaselineStore baselines;

  public ScreenshotAssertions(BaselineStore baselines) {
    this.baselines = baselines;
  }

  public static ScreenshotAssertions current() {
    return new ScreenshotAssertions(BaselineStore.current());
  }

  public void assertMatches(String name, byte[] actual) {
    Optional<byte[]> expected = baselines.read(name);
    if (expected.isEmpty()) {
      throw new MissingBaselineException(
          "Baseline screenshot \"" + name + "\" is missing in " + baselines);
    }
    BufferedImage expectedImage = image(expected.get(), "expected", name);
    BufferedImage actualImage = image(actual, "actual", name);
    ImageComparisonResult result = comparison(expectedImage, actualImage).compareImages();
    if (result.getImageComparisonState() != ImageComparisonState.MATCH) {
      ScreenshotDiff diff = new ScreenshotDiff(
          name,
          png(result.getExpected()),
          png(result.getActual()),
          png(result.getResult()));
      throw new ScreenshotMismatchError(
          "Screenshot \"" + name + "\" does not match baseline in " + baselines
              + ": " + result.getImageComparisonState()
              + " (differencePercent=" + result.getDifferencePercent() + ")",
          diff);
    }
  }

  private static ImageComparison comparison(BufferedImage expected, BufferedImage actual) {
    return new ImageComparison(expected, actual)
        .setPixelToleranceLevel(0.1)
        .setAllowingPercentOfDifferentPixels(0.0);
  }

  private static BufferedImage image(byte[] png, String role, String name) {
    try {
      BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
      if (image == null) {
        throw new IllegalArgumentException(
            "Screenshot " + role + " \"" + name + "\" is not a readable image");
      }
      return image;
    } catch (IOException failure) {
      throw new UncheckedIOException(
          "Screenshot " + role + " \"" + name + "\" was not decoded", failure);
    }
  }

  private static byte[] png(BufferedImage image) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      if (!ImageIO.write(image, "png", out)) {
        throw new IllegalStateException("PNG writer is not available");
      }
      return out.toByteArray();
    } catch (IOException failure) {
      throw new UncheckedIOException("Screenshot image was not encoded as PNG", failure);
    }
  }
}
