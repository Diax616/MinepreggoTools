package dev.dixmk.minepreggo.textures.logic;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Reading and writing of PNG files. */
final class PngFiles {

	private PngFiles() {
	}

	/** Size taken from the header, without decoding the pixels. */
	static Dimension readSize(Path file) throws IOException {
		return read(file, reader -> new Dimension(reader.getWidth(0), reader.getHeight(0)));
	}

	static BufferedImage readImage(Path file) throws IOException {
		return read(file, reader -> reader.read(0));
	}

	static void write(BufferedImage image, Path file) throws IOException {
		// Encoded in memory first, so a failure on disk is reported as a plain IOException.
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ImageIO.write(image, "png", bytes);
		Files.write(file, bytes.toByteArray());
	}

	private interface ReaderAction<T> {
		T apply(ImageReader reader) throws IOException;
	}

	private static <T> T read(Path file, ReaderAction<T> action) throws IOException {
		try (ImageInputStream stream = ImageIO.createImageInputStream(file.toFile())) {
			if (stream == null) {
				throw new IOException("the file cannot be opened");
			}
			Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
			if (!readers.hasNext()) {
				throw new IOException("the content is not a PNG image");
			}
			ImageReader reader = readers.next();
			try {
				if (!"png".equalsIgnoreCase(reader.getFormatName())) {
					throw new IOException("the content is " + reader.getFormatName() + ", not PNG");
				}
				reader.setInput(stream);
				return action.apply(reader);
			} catch (RuntimeException e) {
				// The decoder throws unchecked exceptions on some damaged files.
				throw new IOException("the PNG is damaged", e);
			} finally {
				reader.dispose();
			}
		}
	}
}
