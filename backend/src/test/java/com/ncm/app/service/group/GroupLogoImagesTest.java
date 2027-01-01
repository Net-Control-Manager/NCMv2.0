package com.ncm.app.service.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;

import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.util.JpegSegments;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Random;
import java.util.zip.CRC32;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Spec A3.2 AC7. */
class GroupLogoImagesTest {

  private static final String PNG_START = "89504E470D0A1A0A";

  private final GroupLogoImages groupLogoImages = new GroupLogoImages();

  @ParameterizedTest
  @CsvSource({
    "png, 400, 200, 100, 50",
    "jpg, 400, 200, 100, 50",
    "jpg, 3000, 4000, 75, 100",
    "png, 60, 40, 60, 40",
    "png, 100, 100, 100, 100",
    "png, 1, 2000, 1, 100",
    "jpg, 1, 1, 1, 1",
  })
  void AC7_aPictureIsReducedToAtMost100PixelsAndKeepsItsShape(
      String format, int width, int height, int logoWidth, int logoHeight) throws IOException {
    BufferedImage logo = toLogo(file(picture(width, height), format));

    assertThat(logo.getWidth()).isEqualTo(logoWidth);
    assertThat(logo.getHeight()).isEqualTo(logoHeight);
  }

  @Test
  void AC7_theLogoShowsThePicture() throws IOException {
    for (String format : new String[] {"png", "jpg"}) {
      BufferedImage logo = toLogo(file(picture(1000, 1000), format));

      assertColor(logo, 20, 20, Color.RED);
      assertColor(logo, 80, 20, Color.BLUE);
      assertColor(logo, 20, 80, Color.GREEN);
    }
  }

  @Test
  void AC7_transparentPartsStayTransparent() throws IOException {
    BufferedImage empty = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);

    assertThat(new Color(toLogo(file(empty, "png")).getRGB(50, 50), true).getAlpha()).isZero();
  }

  /** Phones store photos on their side, with a note that says so. */
  @ParameterizedTest
  @CsvSource({"6, 100, 200, 75, 25", "8, 100, 200, 25, 175", "3, 200, 100, 175, 75"})
  void AC7_aPhotoOfAPhoneStandsUpright(int orientation, int width, int height, int redX, int redY)
      throws IOException {
    byte[] photo = file(picture(200, 100), "jpg");

    BufferedImage logo = toLogo(insertAfterStart(photo, 2, exif(orientation)));

    assertThat(logo.getWidth()).isEqualTo(width / 2);
    assertThat(logo.getHeight()).isEqualTo(height / 2);
    assertColor(logo, redX / 2, redY / 2, Color.RED);
  }

  /** Colors that can hardly be compressed, in the largest size a logo can have. */
  @Test
  void AC7_everyLogoFitsIntoTheDatabase() throws IOException {
    BufferedImage noise = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
    noise.setRGB(0, 0, 100, 100, new Random(1).ints(10_000).toArray(), 0, 100);

    assertThat(groupLogoImages.toLogo(stream(file(noise, "png"))).length).isLessThan(65_536);
  }

  @Test
  void AC7_hiddenDataIsGoneFromTheStoredLogo() throws IOException {
    byte[] secret = "GPS 39.0997 -94.5786 <script>".getBytes(StandardCharsets.UTF_8);
    byte[] jpeg = insertAfterStart(file(picture(50, 50), "jpg"), 2, segment(0xE1, secret));
    byte[] png = join(file(picture(50, 50), "png"), secret);

    for (byte[] file : new byte[][] {jpeg, png}) {
      byte[] logo = groupLogoImages.toLogo(stream(file));

      assertThat(new String(logo, StandardCharsets.ISO_8859_1)).doesNotContain("GPS", "script");
      assertThat(HexFormat.of().withUpperCase().formatHex(logo)).startsWith(PNG_START);
    }
  }

  /** Also pictures in other formats, which Java could read too. */
  @ParameterizedTest
  @ValueSource(strings = {"gif", "bmp", "tiff"})
  void AC7_otherFormatsAreRefused(String format) throws IOException {
    BufferedImage picture = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);

    assertRefused("LOGO_UNREADABLE", file(picture, format));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "3C7376673E3C2F7376673E",
        "25504446",
        "52494646000000005745425056503820",
        PNG_START,
        "FFD8FF",
        "FFD8FFE000104A46494600",
        PNG_START + "FFFFFFFF49484452",
      })
  void AC7_whatIsNoWholePictureIsRefused(String hex) {
    assertRefused("LOGO_UNREADABLE", HexFormat.of().parseHex(hex));
  }

  @Test
  void AC7_aBrokenPngIsRefused() throws IOException {
    byte[] png = file(picture(300, 300), "png");

    assertRefused("LOGO_UNREADABLE", Arrays.copyOf(png, png.length / 2));
  }

  /** Reads one byte more than allowed, and never the rest. */
  @Test
  void AC7_moreThan5MegabytesAreRefusedWithoutReadingThem() throws IOException {
    EndlessStream endless = new EndlessStream();

    assertCode("LOGO_TOO_LARGE", () -> groupLogoImages.toLogo(endless));

    assertThat(endless.count).isLessThan(6 * 1024 * 1024);
    byte[] allowed = Arrays.copyOf(file(picture(50, 50), "jpg"), GroupLogoImages.MAX_BYTES);
    assertThat(toLogo(allowed).getWidth()).isEqualTo(50);
  }

  /** The files hold no picture at all. So this answer shows that nothing was decoded before. */
  @ParameterizedTest
  @CsvSource({"5001, 5000", "50000, 50000", "2147483647, 2147483647", "25001, 1", "1, 25001"})
  void AC7_moreThan25MegapixelsAreRefusedBeforeDecoding(int width, int height) throws IOException {
    assertRefused("LOGO_TOO_MANY_PIXELS", emptyPng(width, height));
  }

  /** Like the one above, but the size is allowed. So now the missing picture is the reason. */
  @Test
  void AC7_25MegapixelsAreAllowed() throws IOException {
    assertRefused("LOGO_UNREADABLE", emptyPng(5000, 5000));
  }

  /** Each scan goes over the whole picture, and thousands fit into a small file. */
  @Test
  void AC7_aJpegThatTakesVeryLongToDecodeIsRefused() throws IOException {
    byte[] photo = progressiveJpeg();

    assertThat(toLogo(withScans(photo, 50)).getWidth()).isEqualTo(50);
    assertRefused("LOGO_UNREADABLE", withScans(photo, 51));
  }

  /** The more pixels, the fewer scans. Photos have about ten, also the largest ones. */
  @Test
  void AC7_aLargeJpegCanHaveFewerScansThanASmallOne() throws IOException {
    byte[] photo = withSize(progressiveJpeg(), 5000, 5000);

    assertThat(toLogo(withScans(photo, 12)).getWidth()).isEqualTo(100);
    assertRefused("LOGO_UNREADABLE", withScans(photo, 13));
  }

  /** Some phones put a short video or a second picture behind the photo. It is never decoded. */
  @Test
  void AC7_whatFollowsAPhotoDoesNotCountAsScans() throws IOException {
    byte[] video = HexFormat.of().parseHex("FFDA0002".repeat(1000));

    assertThat(toLogo(join(file(picture(50, 50), "jpg"), video)).getWidth()).isEqualTo(50);
  }

  private BufferedImage toLogo(byte[] file) throws IOException {
    return ImageIO.read(stream(groupLogoImages.toLogo(stream(file))));
  }

  private void assertRefused(String code, byte[] file) {
    assertCode(code, () -> groupLogoImages.toLogo(stream(file)));
  }

  private static void assertCode(String code, ThrowingCallable upload) {
    assertThatThrownBy(upload)
        .asInstanceOf(type(BusinessRuleException.class))
        .extracting(BusinessRuleException::getCode)
        .isEqualTo(code);
  }

  private static void assertColor(BufferedImage logo, int x, int y, Color expected) {
    Color color = new Color(logo.getRGB(x, y));
    assertThat(color.getRed()).isCloseTo(expected.getRed(), within());
    assertThat(color.getGreen()).isCloseTo(expected.getGreen(), within());
    assertThat(color.getBlue()).isCloseTo(expected.getBlue(), within());
  }

  private static Offset<Integer> within() {
    return Offset.offset(10);
  }

  /** Red, blue, green and white quarters, from the top left. */
  private static BufferedImage picture(int width, int height) {
    BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    Graphics2D graphics = picture.createGraphics();
    graphics.setColor(Color.WHITE);
    graphics.fillRect(0, 0, width, height);
    graphics.setColor(Color.RED);
    graphics.fillRect(0, 0, width / 2, height / 2);
    graphics.setColor(Color.BLUE);
    graphics.fillRect(width / 2, 0, width, height / 2);
    graphics.setColor(Color.GREEN);
    graphics.fillRect(0, height / 2, width / 2, height);
    graphics.dispose();
    return picture;
  }

  private static byte[] file(BufferedImage picture, String format) throws IOException {
    ByteArrayOutputStream file = new ByteArrayOutputStream();
    assertThat(ImageIO.write(picture, format, file)).isTrue();
    return file.toByteArray();
  }

  /** Goes over the picture several times, as many photos on websites do. */
  private static byte[] progressiveJpeg() throws IOException {
    ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
    ImageWriteParam param = writer.getDefaultWriteParam();
    param.setProgressiveMode(ImageWriteParam.MODE_DEFAULT);
    ByteArrayOutputStream file = new ByteArrayOutputStream();
    try (ImageOutputStream output = ImageIO.createImageOutputStream(file)) {
      writer.setOutput(output);
      writer.write(null, new IIOImage(picture(50, 50), null, null), param);
    } finally {
      writer.dispose();
    }
    return file.toByteArray();
  }

  /** Repeats the last scan, which Java's decoder accepts. */
  private static byte[] withScans(byte[] jpeg, int scans) {
    int end = jpeg.length - 2;
    byte[] lastScan = Arrays.copyOfRange(jpeg, lastIndexOf(jpeg, 0xDA), end);
    byte[] longer = Arrays.copyOf(jpeg, end);
    for (int i = JpegSegments.countScans(jpeg); i < scans; i++) {
      longer = join(longer, lastScan);
    }
    return join(longer, Arrays.copyOfRange(jpeg, end, jpeg.length));
  }

  /** Only says that it is this large. Java fills in what is missing. */
  private static byte[] withSize(byte[] jpeg, int width, int height) {
    byte[] larger = jpeg.clone();
    int size = lastIndexOf(jpeg, 0xC2) + 5;
    ByteBuffer.wrap(larger).putShort(size, (short) height).putShort(size + 2, (short) width);
    return larger;
  }

  private static int lastIndexOf(byte[] jpeg, int marker) {
    int i = jpeg.length - 2;
    while (jpeg[i] != (byte) 0xFF || jpeg[i + 1] != (byte) marker) {
      i--;
    }
    return i;
  }

  /** A PNG that only says how large it is. */
  private static byte[] emptyPng(int width, int height) throws IOException {
    ByteArrayOutputStream header = new ByteArrayOutputStream();
    DataOutputStream size = new DataOutputStream(header);
    size.writeInt(width);
    size.writeInt(height);
    size.write(HexFormat.of().parseHex("0802000000"));
    ByteArrayOutputStream png = new ByteArrayOutputStream();
    png.write(HexFormat.of().parseHex(PNG_START));
    addChunk(png, "IHDR", header.toByteArray());
    addChunk(png, "IDAT", new byte[0]);
    addChunk(png, "IEND", new byte[0]);
    return png.toByteArray();
  }

  private static void addChunk(ByteArrayOutputStream png, String name, byte[] content)
      throws IOException {
    byte[] named = join(name.getBytes(StandardCharsets.US_ASCII), content);
    CRC32 checksum = new CRC32();
    checksum.update(named);
    DataOutputStream output = new DataOutputStream(png);
    output.writeInt(content.length);
    output.write(named);
    output.writeInt((int) checksum.getValue());
  }

  private static byte[] exif(int orientation) {
    String note = "4578696600004D4D002A0000000800010112000300000001%04X0000";
    return segment(0xE1, HexFormat.of().parseHex(note.formatted(orientation)));
  }

  private static byte[] segment(int kind, byte[] content) {
    int length = content.length + 2;
    return join(
        new byte[] {(byte) 0xFF, (byte) kind, (byte) (length >> 8), (byte) length}, content);
  }

  private static byte[] insertAfterStart(byte[] file, int start, byte[] addition) {
    return join(
        join(Arrays.copyOf(file, start), addition), Arrays.copyOfRange(file, start, file.length));
  }

  private static byte[] join(byte[] first, byte[] second) {
    byte[] joined = Arrays.copyOf(first, first.length + second.length);
    System.arraycopy(second, 0, joined, first.length, second.length);
    return joined;
  }

  private static InputStream stream(byte[] file) {
    return new ByteArrayInputStream(file);
  }

  private static class EndlessStream extends InputStream {

    private long count;

    @Override
    public int read() {
      count++;
      return 0;
    }
  }
}
