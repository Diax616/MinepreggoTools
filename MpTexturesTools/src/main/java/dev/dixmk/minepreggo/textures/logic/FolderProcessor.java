package dev.dixmk.minepreggo.textures.logic;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import dev.dixmk.minepreggo.textures.logic.SplitReport.Issue;
import dev.dixmk.minepreggo.textures.logic.SplitReport.Severity;

/**
 * Splits every PNG texture of a folder (subfolders are not visited). A failure on one file is
 * reported and does not stop the rest. Results of a previous run are overwritten.
 */
public final class FolderProcessor {
	private final Path input;
	private final Path output;
	private final Set<TextureFormat> formats;
	private final List<Issue> issues = new ArrayList<>();
	private int processed;

	private FolderProcessor(Path input, Path output, Set<TextureFormat> formats) {
		this.input = input;
		this.output = output;
		this.formats = formats;
	}

	/** Splits the textures of every supported format. */
	public static SplitReport process(Path input, Path output) {
		return process(input, output, EnumSet.allOf(TextureFormat.class));
	}

	/** Splits only the textures of one format; those of another one are reported as skipped. */
	public static SplitReport process(Path input, Path output, TextureFormat format) {
		return process(input, output, EnumSet.of(format));
	}

	private static SplitReport process(Path input, Path output, Set<TextureFormat> formats) {
		FolderProcessor processor = new FolderProcessor(input, output, formats);
		processor.run();
		return new SplitReport(processor.processed, processor.issues);
	}

	/** A texture with a supported size. */
	private record Texture(Path file, TextureFormat format) {
		String name() {
			return file.getFileName().toString();
		}

		List<String> outputNames() {
			String extra = TextureNaming.extraName(name());
			return TextureNaming.isTopUsed(name()) ? List.of(TextureNaming.topName(name()), extra) : List.of(extra);
		}
	}

	private void run() {
		if (!Files.isDirectory(input)) {
			error(null, "the input folder does not exist: " + input);
			return;
		}
		if (isInputFolder(output)) {
			error(null, "the output folder cannot be the input folder, the originals would be overwritten");
			return;
		}

		List<Path> files;
		try (Stream<Path> entries = Files.list(input)) {
			files = entries
					.filter(Files::isRegularFile)
					.filter(file -> TextureNaming.isPng(file.getFileName().toString()))
					.sorted()
					.toList();
		} catch (IOException e) {
			error(null, "the input folder cannot be read: " + describe(e));
			return;
		}
		if (files.isEmpty()) {
			error(null, "there are no PNG files in " + input);
			return;
		}

		List<Texture> textures = withoutCollisions(supported(files));
		if (textures.isEmpty()) {
			return;
		}
		try {
			Files.createDirectories(output);
		} catch (IOException e) {
			error(null, "the output folder cannot be created: " + describe(e));
			return;
		}
		textures.forEach(this::split);
	}

	private boolean isInputFolder(Path folder) {
		try {
			return Files.exists(folder) && Files.isSameFile(input, folder);
		} catch (IOException e) {
			return input.toAbsolutePath().normalize().equals(folder.toAbsolutePath().normalize());
		}
	}

	private List<Texture> supported(List<Path> files) {
		List<Texture> textures = new ArrayList<>();
		for (Path file : files) {
			String name = file.getFileName().toString();
			try {
				Dimension size = PngFiles.readSize(file);
				Optional<TextureFormat> format = TextureFormat.of(size.width, size.height);
				if (format.isEmpty()) {
					error(name, "size " + size.width + "x" + size.height + ", expected 64x192 or 128x384");
				} else if (!formats.contains(format.get())) {
					issues.add(new Issue(Severity.SKIPPED, name, "size " + size.width + "x" + size.height
							+ " is " + format.get().name().toLowerCase(Locale.ROOT) + ", which was not requested"));
				} else {
					textures.add(new Texture(file, format.get()));
				}
			} catch (IOException e) {
				error(name, "cannot be read as PNG: " + describe(e));
			}
		}
		return textures;
	}

	/** Rejects every texture that shares an output name with another one, ignoring case as Windows does. */
	private List<Texture> withoutCollisions(List<Texture> textures) {
		Map<String, List<Texture>> producers = new LinkedHashMap<>();
		for (Texture texture : textures) {
			for (String name : texture.outputNames()) {
				producers.computeIfAbsent(name.toLowerCase(Locale.ROOT), key -> new ArrayList<>()).add(texture);
			}
		}

		List<Texture> accepted = new ArrayList<>();
		for (Texture texture : textures) {
			List<String> conflicts = texture.outputNames().stream()
					.filter(name -> producers.get(name.toLowerCase(Locale.ROOT)).size() > 1)
					.toList();
			if (conflicts.isEmpty()) {
				accepted.add(texture);
			} else {
				error(texture.name(), "not split, another texture would also generate " + String.join(" and ", conflicts));
			}
		}
		return accepted;
	}

	private void split(Texture texture) {
		BufferedImage image;
		try {
			image = PngFiles.readImage(texture.file());
		} catch (IOException e) {
			error(texture.name(), "cannot be read as PNG: " + describe(e));
			return;
		}

		TextureFormat format = texture.format();
		int top = format.splitHeight();
		String topName = TextureNaming.topName(texture.name());
		String extraName = TextureNaming.extraName(texture.name());

		boolean topUsed = TextureNaming.isTopUsed(texture.name());
		if (!topUsed) {
			issues.add(new Issue(Severity.SKIPPED, texture.name(),
					topName + " not generated, the mod only uses the top part of dressed.png and naked.png"));
		}

		// Subimages share the pixels of the original: nothing is rescaled or converted.
		boolean topSaved = topUsed && save(texture, image.getSubimage(0, 0, format.width(), top), topName);
		boolean extraSaved = save(texture, image.getSubimage(0, top, format.width(), format.height() - top), extraName);

		if ((topSaved || !topUsed) && extraSaved) {
			processed++;
		}
		if ((topSaved || extraSaved) && !TextureNaming.isExpected(texture.name())) {
			List<String> generated = new ArrayList<>();
			if (topSaved) {
				generated.add(topName);
			}
			if (extraSaved) {
				generated.add(extraName);
			}
			issues.add(new Issue(Severity.WARNING, texture.name(),
					"name does not match the expected pattern (generated " + String.join(" and ", generated) + ")"));
		}
	}

	private boolean save(Texture texture, BufferedImage part, String name) {
		try {
			PngFiles.write(part, output.resolve(name));
			return true;
		} catch (IOException e) {
			error(texture.name(), name + " was not saved: " + describe(e));
			return false;
		}
	}

	private void error(String file, String message) {
		issues.add(new Issue(Severity.ERROR, file, message));
	}

	private static String describe(IOException e) {
		// The message of these exceptions is only the path, which does not explain anything.
		if (e instanceof AccessDeniedException) {
			return "access denied";
		}
		if (e instanceof FileAlreadyExistsException) {
			return "a file with that name is in the way";
		}
		return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
	}
}
