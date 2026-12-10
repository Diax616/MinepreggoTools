package dev.dixmk.minepreggo.textures.logic;

import java.util.Optional;

/** The texture resolutions that can be split. */
public enum TextureFormat {
	VANILLA(64, 192),
	HD(128, 384);

	private final int width;
	private final int height;

	TextureFormat(int width, int height) {
		this.width = width;
		this.height = height;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	/** Height of the top part; the extra part takes the rest. */
	public int splitHeight() {
		return height / 3;
	}

	public static Optional<TextureFormat> of(int width, int height) {
		for (TextureFormat format : values()) {
			if (format.width == width && format.height == height) {
				return Optional.of(format);
			}
		}
		return Optional.empty();
	}
}
