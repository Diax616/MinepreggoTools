package dev.dixmk.minepreggo.textures.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import dev.dixmk.minepreggo.textures.logic.SplitReport.Severity;

class FolderProcessorTest {
	@TempDir Path input;
	private Path output;

	@BeforeEach
	void setUp() {
		output = input.resolve("output");
	}

	@ParameterizedTest
	@EnumSource(TextureFormat.class)
	void splitsWithoutChangingAnyPixel(TextureFormat format) throws IOException {
		BufferedImage original = noise(format.width(), format.height());
		write("dressed.png", original);

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(1, report.processed());
		assertTrue(report.issues().isEmpty(), report.format());
		int top = format.width();
		assertSamePixels(original, 0, top, output.resolve("dressed.png"));
		assertSamePixels(original, top, format.height() - top, output.resolve("dressed_extra.png"));
	}

	@Test
	void keepsIndexedImagesIndexed() throws IOException {
		byte[] levels = {0, 80, (byte) 160, (byte) 255};
		IndexColorModel palette = new IndexColorModel(2, 4, levels, levels, levels, 0);
		BufferedImage original = new BufferedImage(64, 192, BufferedImage.TYPE_BYTE_BINARY, palette);
		Random random = new Random(1);
		for (int y = 0; y < 192; y++) {
			for (int x = 0; x < 64; x++) {
				original.getRaster().setSample(x, y, 0, random.nextInt(4));
			}
		}
		write("naked.png", original);

		FolderProcessor.process(input, output);

		assertSamePixels(original, 0, 64, output.resolve("naked.png"));
		assertSamePixels(original, 64, 128, output.resolve("naked_extra.png"));
		assertTrue(ImageIO.read(output.resolve("naked_extra.png").toFile()).getColorModel() instanceof IndexColorModel);
	}

	@Test
	void skipsAndReportsTheTopPartOfStages() throws IOException {
		BufferedImage stage = noise(64, 192);
		write("naked.png", noise(64, 192));
		write("dressed.png", noise(64, 192));
		write("naked_p0.png", stage);
		write("naked_p10.png", noise(64, 192));
		write("dressed_p0.png", noise(64, 192));
		write("dressed_p3.png", noise(64, 192));

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(6, report.processed());
		assertEquals(4, report.count(Severity.SKIPPED));
		assertEquals(0, report.count(Severity.WARNING));
		assertEquals(0, report.count(Severity.ERROR));
		assertTrue(report.format().contains("[SKIPPED] naked_p0.png: naked_p0.png not generated"), report.format());
		assertTrue(report.format().contains("[SKIPPED] dressed_p0.png: dressed_p0.png not generated"), report.format());
		assertEquals(List.of("dressed.png", "dressed_extra.png", "dressed_extra_p0.png", "dressed_extra_p3.png",
				"naked.png", "naked_extra.png", "naked_extra_p0.png", "naked_extra_p10.png"), generated());
		assertSamePixels(stage, 64, 128, output.resolve("naked_extra_p0.png"));
	}

	@ParameterizedTest
	@EnumSource(TextureFormat.class)
	void splitsOnlyTheRequestedFormat(TextureFormat requested) throws IOException {
		write("dressed.png", noise(64, 192));
		write("naked.png", noise(128, 384));

		SplitReport report = FolderProcessor.process(input, output, requested);

		String name = requested == TextureFormat.VANILLA ? "dressed" : "naked";
		assertEquals(1, report.processed());
		assertEquals(1, report.count(Severity.SKIPPED), report.format());
		assertEquals(0, report.count(Severity.ERROR));
		assertEquals(List.of(name + ".png", name + "_extra.png"), generated());
	}

	@Test
	void warnsAboutUnexpectedNamesButSplitsThem() throws IOException {
		write("skin.png", noise(64, 192));

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(1, report.processed());
		assertEquals(1, report.count(Severity.WARNING));
		assertEquals(0, report.count(Severity.ERROR));
		assertEquals(List.of("skin.png", "skin_extra.png"), generated());
	}

	@Test
	void reportsEveryBadFileAndContinues() throws IOException {
		write("dressed.png", noise(64, 192));
		write("icon.png", noise(16, 16));
		write("short.png", noise(64, 64));
		Files.writeString(input.resolve("broken.png"), "not an image");
		ImageIO.write(new BufferedImage(64, 192, BufferedImage.TYPE_INT_RGB), "jpg", input.resolve("photo.png").toFile());
		write("whole.png", noise(64, 192));
		byte[] whole = Files.readAllBytes(input.resolve("whole.png"));
		Files.write(input.resolve("truncated.png"), Arrays.copyOf(whole, whole.length / 2));
		Files.delete(input.resolve("whole.png"));

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(1, report.processed());
		assertEquals(List.of("broken.png", "icon.png", "photo.png", "short.png", "truncated.png"),
				report.issues().stream().map(SplitReport.Issue::file).sorted().toList(), report.format());
		assertEquals(5, report.count(Severity.ERROR));
		assertEquals(List.of("dressed.png", "dressed_extra.png"), generated());
	}

	@Test
	void splitsNeitherOfTwoCollidingTextures() throws IOException {
		write("dressed.png", noise(64, 192));
		write("dressed_extra.png", noise(64, 192));
		write("naked.png", noise(64, 192));

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(1, report.processed());
		assertEquals(2, report.count(Severity.ERROR), report.format());
		assertEquals(List.of("naked.png", "naked_extra.png"), generated());
	}

	@Test
	void reportsThePartThatCouldNotBeSaved() throws IOException {
		write("dressed.png", noise(64, 192));
		Files.createDirectories(output.resolve("dressed_extra.png").resolve("occupied"));

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(0, report.processed());
		assertEquals(1, report.count(Severity.ERROR));
		assertTrue(report.format().contains("dressed_extra.png was not saved"), report.format());
		assertTrue(Files.isRegularFile(output.resolve("dressed.png")));
	}

	@Test
	void overwritesPreviousResults() throws IOException {
		write("dressed.png", noise(64, 192));
		Files.createDirectories(output);
		Files.writeString(output.resolve("dressed.png"), "old");

		assertEquals(1, FolderProcessor.process(input, output).processed());
		assertEquals(64, ImageIO.read(output.resolve("dressed.png").toFile()).getHeight());
	}

	@Test
	void ignoresOtherFilesAndSubfolders() throws IOException {
		write("dressed.png", noise(64, 192));
		Files.writeString(input.resolve("notes.txt"), "text");
		Files.createDirectories(input.resolve("sub.png"));

		SplitReport report = FolderProcessor.process(input, output);

		assertEquals(1, report.processed());
		assertTrue(report.issues().isEmpty(), report.format());
	}

	@Test
	void refusesToWriteIntoTheInputFolder() throws IOException {
		write("dressed.png", noise(64, 192));
		byte[] before = Files.readAllBytes(input.resolve("dressed.png"));

		SplitReport report = FolderProcessor.process(input, input.resolve("."));

		assertEquals(1, report.count(Severity.ERROR));
		assertArrayEquals(before, Files.readAllBytes(input.resolve("dressed.png")));
		assertFalse(Files.exists(input.resolve("dressed_extra.png")));
	}

	@Test
	void reportsMissingAndEmptyFolders() {
		assertEquals(1, FolderProcessor.process(input.resolve("missing"), output).count(Severity.ERROR));
		assertEquals(1, FolderProcessor.process(input, output).count(Severity.ERROR));
		assertFalse(Files.exists(output));
	}

	private void write(String name, BufferedImage image) throws IOException {
		ImageIO.write(image, "png", input.resolve(name).toFile());
	}

	/** Random colors, including fully transparent pixels that still carry a color. */
	private static BufferedImage noise(int width, int height) {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Random random = new Random(width * 31L + height);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int color = random.nextInt();
				image.setRGB(x, y, x % 5 == 0 ? color & 0x00FFFFFF : color);
			}
		}
		return image;
	}

	private static void assertSamePixels(BufferedImage original, int fromY, int height, Path file) throws IOException {
		BufferedImage part = ImageIO.read(file.toFile());
		int width = original.getWidth();
		assertEquals(width, part.getWidth());
		assertEquals(height, part.getHeight());
		assertArrayEquals(original.getRGB(0, fromY, width, height, null, 0, width),
				part.getRGB(0, 0, width, height, null, 0, width));
	}

	private List<String> generated() throws IOException {
		try (Stream<Path> files = Files.list(output)) {
			return files.map(file -> file.getFileName().toString()).sorted().toList();
		}
	}
}
