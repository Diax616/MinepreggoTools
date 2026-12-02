package dev.dixmk.minepreggo.textures.app;

import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;

import dev.dixmk.minepreggo.textures.logic.FolderProcessor;
import dev.dixmk.minepreggo.textures.logic.SplitReport;
import dev.dixmk.minepreggo.textures.logic.TextureFormat;

/**
 * Entry point of the application.
 *
 * Without arguments it opens the GUI, which is only available on Windows;
 * with arguments it runs the command line, available on any system.
 */
public final class Laucher {
	private static final int EXIT_OK = 0;
	/** The run finished, but the report has errors. */
	private static final int EXIT_ERRORS = 1;
	/** The arguments are wrong, nothing was processed. */
	private static final int EXIT_USAGE = 2;

	private Laucher() {
	}

	public static void main(String[] args) {
		if (args.length > 0) {
			System.exit(runCli(args, System.out, System.err));
		}

		if (!isWindows()) {
			System.err.println("error: the GUI is only available on Windows, use the command line instead");
			printUsage(System.err);
			System.exit(EXIT_USAGE);
		}

		// JavaFX is only touched from here on: the fat jar carries its native libraries for one system.
		MainApp.main(args);
	}

	private static int runCli(String[] args, PrintStream out, PrintStream err) {
		if (args.length != 3) {
			err.println("error: expected 3 arguments, got " + args.length);
			printUsage(err);
			return EXIT_USAGE;
		}

		TextureFormat format;
		try {
			format = TextureFormat.valueOf(args[2].toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			err.println("error: unknown texture type '" + args[2] + "'");
			printUsage(err);
			return EXIT_USAGE;
		}

		Path input;
		Path output;
		try {
			input = Path.of(args[0]);
			output = Path.of(args[1]);
		} catch (InvalidPathException e) {
			err.println("error: invalid path: " + e.getMessage());
			return EXIT_USAGE;
		}

		SplitReport report = FolderProcessor.process(input, output, format);
		out.println(report.format());
		out.println();
		out.println("Output: " + output.toAbsolutePath().normalize());
		return report.count(SplitReport.Severity.ERROR) == 0 ? EXIT_OK : EXIT_ERRORS;
	}

	private static void printUsage(PrintStream stream) {
		stream.println("usage: java -jar MpTexturesHandler.jar <input folder> <output folder> <vanilla|hd>");
		stream.println("  vanilla  split the 64x192 textures");
		stream.println("  hd       split the 128x384 textures");
	}

	private static boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
	}
}
