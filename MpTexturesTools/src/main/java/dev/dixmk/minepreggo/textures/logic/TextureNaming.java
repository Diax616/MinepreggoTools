package dev.dixmk.minepreggo.textures.logic;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Names of the files involved in a split. The top part keeps the original name and the other one
 * gets {@code _extra} before the {@code _pN} suffix, or at the end when there is no suffix.
 * The mod only uses the top part of {@code dressed} and {@code naked}, so {@code dressed_pN} and
 * {@code naked_pN} have none.
 */
public final class TextureNaming {
	private static final String EXTENSION = ".png";
	private static final Pattern SUFFIX = Pattern.compile("(.*?)(_p\\d+)?", Pattern.DOTALL);
	private static final Pattern EXPECTED = Pattern.compile("(dressed|naked)(_p\\d+)?");
	private static final Pattern UNUSED_TOP = Pattern.compile("(dressed|naked)_p\\d+");

	private TextureNaming() {
	}

	public static boolean isPng(String fileName) {
		return fileName.toLowerCase(Locale.ROOT).endsWith(EXTENSION);
	}

	/** Whether a PNG file is named as expected: {@code dressed} or {@code naked}, optionally followed by {@code _pN}. */
	public static boolean isExpected(String fileName) {
		return EXPECTED.matcher(baseName(fileName)).matches();
	}

	/** Whether the mod uses the top part of this texture; when it does not, it is not generated. */
	public static boolean isTopUsed(String fileName) {
		return !UNUSED_TOP.matcher(baseName(fileName)).matches();
	}

	public static String topName(String fileName) {
		return baseName(fileName) + EXTENSION;
	}

	public static String extraName(String fileName) {
		Matcher matcher = SUFFIX.matcher(baseName(fileName));
		matcher.matches(); // always true: both groups accept any text
		String suffix = matcher.group(2) == null ? "" : matcher.group(2);
		return matcher.group(1) + "_extra" + suffix + EXTENSION;
	}

	private static String baseName(String fileName) {
		return fileName.substring(0, fileName.length() - EXTENSION.length());
	}
}
