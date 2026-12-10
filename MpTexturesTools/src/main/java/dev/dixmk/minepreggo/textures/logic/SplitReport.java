package dev.dixmk.minepreggo.textures.logic;

import java.util.List;

/**
 * Result of processing a folder.
 *
 * @param processed textures whose parts were all saved
 * @param issues    skipped parts, warnings and errors, in the order they were found
 */
public record SplitReport(int processed, List<Issue> issues) {

	public enum Severity {
		/** A texture or one of its parts was left out on purpose. */
		SKIPPED,
		/** The texture was split, but something should be checked. */
		WARNING,
		/** Something was not generated. */
		ERROR
	}

	/**
	 * @param file name of the affected file, or {@code null} when the issue is about the whole run
	 */
	public record Issue(Severity severity, String file, String message) {
		@Override
		public String toString() {
			return "[" + severity + "] " + (file == null ? "" : file + ": ") + message;
		}
	}

	public SplitReport {
		issues = List.copyOf(issues);
	}

	public long count(Severity severity) {
		return issues.stream().filter(issue -> issue.severity() == severity).count();
	}

	/** The summary line followed by one line per issue. */
	public String format() {
		StringBuilder text = new StringBuilder()
				.append("Processed: ").append(processed)
				.append("   Skipped: ").append(count(Severity.SKIPPED))
				.append("   Warnings: ").append(count(Severity.WARNING))
				.append("   Errors: ").append(count(Severity.ERROR));
		if (!issues.isEmpty()) {
			text.append('\n');
			issues.forEach(issue -> text.append('\n').append(issue));
		}
		return text.toString();
	}
}
