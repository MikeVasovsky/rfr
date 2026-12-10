package io.student.rangiffler.jupiter.probe.screenshot;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.extension.ScreenshotDiffExtension;
import io.student.rangiffler.visual.ScreenshotDiff;
import io.student.rangiffler.visual.ScreenshotMismatchError;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Мишень: падение с {@link ScreenshotMismatchError} и полезной нагрузкой для Allure.
 */
@ProbeTarget
@ExtendWith({ProbeAllureSupport.class, ScreenshotDiffExtension.class})
public class ScreenshotMismatchAttachesCase {

  public static final String NAME = "probe-shot";
  public static final byte[] EXPECTED = solid(0xFF0000);
  public static final byte[] ACTUAL = solid(0x00FF00);
  public static final byte[] DIFF = solid(0x0000FF);

  @Test
  void failsWithScreenshotDiff() {
    throw new ScreenshotMismatchError(
        "probe mismatch",
        new ScreenshotDiff(NAME, EXPECTED, ACTUAL, DIFF));
  }

  private static byte[] solid(int rgb) {
    BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
    for (int y = 0; y < 2; y++) {
      for (int x = 0; x < 2; x++) {
        image.setRGB(x, y, rgb);
      }
    }
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      if (!ImageIO.write(image, "png", out)) {
        throw new IllegalStateException("PNG writer is not available");
      }
      return out.toByteArray();
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }
}
