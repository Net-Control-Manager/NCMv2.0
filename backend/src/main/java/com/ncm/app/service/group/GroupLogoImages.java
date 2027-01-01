package com.ncm.app.service.group;

import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.util.JpegSegments;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Component;

/**
 * Makes the logo of a Group from an uploaded file (spec A3.2 AC7). Treats the file as hostile: it
 * may be something else, or a small file that unpacks to a huge picture. The logo is drawn anew, so
 * nothing of the file but the visible picture is stored.
 */
@Component
class GroupLogoImages {

  static final int MAX_BYTES = 5 * 1024 * 1024;
  static final int MAX_LOGO_SIZE = 100;
  private static final long MAX_PIXELS = 25_000_000;

  /** A very long row needs much memory, even in a picture with few pixels. */
  private static final int MAX_SIDE = 25_000;

  /** Several times the size of a logo, because reducing the rest smoothly looks better. */
  private static final int MAX_DECODED_SIDE = 800;

  /** Even a tiny picture takes time for each scan. */
  private static final int MAX_SCANS = 50;

  /**
   * Decoding takes as long as a scan has pixels, times the scans. A photo needs about ten scans, so
   * even one with the most pixels is allowed. The worst file takes about two seconds.
   */
  private static final long MAX_SCANNED_PIXELS = 12 * MAX_PIXELS;

  private static final byte[] PNG_START = HexFormat.of().parseHex("89504e470d0a1a0a");
  private static final byte[] JPEG_START = HexFormat.of().parseHex("ffd8ff");

  /** Returns a PNG of at most 100 by 100 pixels. Reads no more of the file than is allowed. */
  byte[] toLogo(InputStream upload) {
    return toPng(reduce(decode(readFile(upload))));
  }

  private static byte[] readFile(InputStream upload) {
    try {
      byte[] file = upload.readNBytes(MAX_BYTES + 1);
      if (file.length > MAX_BYTES) {
        throw new BusinessRuleException("LOGO_TOO_LARGE", "The logo can have at most 5 MB.");
      }
      return file;
    } catch (IOException exception) {
      throw unreadable();
    }
  }

  private static BufferedImage decode(byte[] file) {
    if (startsWith(file, PNG_START)) {
      return decode(file, "png", 1);
    }
    int scans = startsWith(file, JPEG_START) ? JpegSegments.countScans(file) : 0;
    if (scans == 0 || scans > MAX_SCANS) {
      throw unreadable();
    }
    return turn(decode(file, "jpeg", scans), JpegSegments.quarterTurns(file));
  }

  private static boolean startsWith(byte[] file, byte[] start) {
    return file.length > start.length
        && Arrays.equals(file, 0, start.length, start, 0, start.length);
  }

  /** Java's decoders throw many kinds of exceptions for a broken file. */
  private static BufferedImage decode(byte[] file, String format, int scans) {
    ImageReader reader = ImageIO.getImageReadersByFormatName(format).next();
    try {
      reader.setInput(new MemoryCacheImageInputStream(new ByteArrayInputStream(file)), true, true);
      return reader.read(0, requireAllowedSize(reader, scans));
    } catch (BusinessRuleException refused) {
      throw refused;
    } catch (IOException | RuntimeException exception) {
      throw unreadable();
    } finally {
      reader.dispose();
    }
  }

  /** The size stands at the start of the file, so nothing is decoded before this check. */
  private static ImageReadParam requireAllowedSize(ImageReader reader, int scans)
      throws IOException {
    int width = reader.getWidth(0);
    int height = reader.getHeight(0);
    int side = Math.max(width, height);
    if ((long) width * height > MAX_PIXELS || side > MAX_SIDE) {
      throw new BusinessRuleException(
          "LOGO_TOO_MANY_PIXELS", "The logo can have at most 25 megapixels.");
    }
    if ((long) width * height * scans > MAX_SCANNED_PIXELS) {
      throw unreadable();
    }
    int step = Math.ceilDiv(side, MAX_DECODED_SIDE);
    ImageReadParam param = reader.getDefaultReadParam();
    param.setSourceSubsampling(step, step, 0, 0);
    return param;
  }

  private static BufferedImage turn(BufferedImage picture, int quarterTurns) {
    if (quarterTurns == 0) {
      return picture;
    }
    boolean isOnItsSide = quarterTurns % 2 == 1;
    int width = isOnItsSide ? picture.getHeight() : picture.getWidth();
    int height = isOnItsSide ? picture.getWidth() : picture.getHeight();
    AffineTransform turn = AffineTransform.getTranslateInstance(width / 2.0, height / 2.0);
    turn.quadrantRotate(quarterTurns);
    turn.translate(-picture.getWidth() / 2.0, -picture.getHeight() / 2.0);
    return draw(width, height, graphics -> graphics.drawImage(picture, turn, null));
  }

  /** Halves the picture until it nearly fits. In one step, lines would get lost. */
  private static BufferedImage reduce(BufferedImage picture) {
    double factor =
        Math.min(1, (double) MAX_LOGO_SIZE / Math.max(picture.getWidth(), picture.getHeight()));
    int width = Math.max(1, (int) Math.round(picture.getWidth() * factor));
    int height = Math.max(1, (int) Math.round(picture.getHeight() * factor));
    BufferedImage reduced = picture;
    while (reduced.getWidth() > 2 * width || reduced.getHeight() > 2 * height) {
      reduced =
          resize(
              reduced,
              Math.max(width, reduced.getWidth() / 2),
              Math.max(height, reduced.getHeight() / 2));
    }
    return resize(reduced, width, height);
  }

  private static BufferedImage resize(BufferedImage picture, int width, int height) {
    return draw(width, height, graphics -> graphics.drawImage(picture, 0, 0, width, height, null));
  }

  private static BufferedImage draw(int width, int height, Consumer<Graphics2D> drawing) {
    BufferedImage drawn = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = drawn.createGraphics();
    graphics.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    drawing.accept(graphics);
    graphics.dispose();
    return drawn;
  }

  /** In memory, because Java would otherwise use a temporary file. */
  private static byte[] toPng(BufferedImage logo) {
    ByteArrayOutputStream png = new ByteArrayOutputStream();
    try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(png)) {
      ImageIO.write(logo, "png", output);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
    return png.toByteArray();
  }

  private static BusinessRuleException unreadable() {
    return new BusinessRuleException(
        "LOGO_UNREADABLE", "This file can't be used as a logo. Choose a PNG or JPG picture.");
  }
}
