package dev.dixmk.minepreggo.textures.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TextureNamingTest {

	@ParameterizedTest
	@CsvSource({
			"dressed.png,        dressed.png,        dressed_extra.png,        true",
			"dressed_p0.png,     dressed_p0.png,     dressed_extra_p0.png,     true",
			"naked.png,          naked.png,          naked_extra.png,          true",
			"naked_p10.png,      naked_p10.png,      naked_extra_p10.png,      true",
			"dressed.PNG,        dressed.png,        dressed_extra.png,        true",
			"skin.png,           skin.png,           skin_extra.png,           false",
			"skin_p2.png,        skin_p2.png,        skin_extra_p2.png,        false",
			"mi textura v2.png,  mi textura v2.png,  mi textura v2_extra.png,  false",
			"dressed_p.png,      dressed_p.png,      dressed_p_extra.png,      false",
			"dressed_P0.png,     dressed_P0.png,     dressed_P0_extra.png,     false",
			"dressed_p0_old.png, dressed_p0_old.png, dressed_p0_old_extra.png, false",
	})
	void namesTheParts(String file, String top, String extra, boolean expected) {
		assertEquals(top, TextureNaming.topName(file));
		assertEquals(extra, TextureNaming.extraName(file));
		assertEquals(expected, TextureNaming.isExpected(file));
	}

	@ParameterizedTest
	@CsvSource({
			"dressed.png,        true",
			"naked.png,          true",
			"dressed_p0.png,     false",
			"dressed_p12.png,    false",
			"naked_p0.png,       false",
			"naked_p10.png,      false",
			"skin_p2.png,        true",
			"dressed_p.png,      true",
			"dressed_p0_old.png, true",
	})
	void topPartIsUsedOnlyWithoutStageSuffix(String file, boolean used) {
		assertEquals(used, TextureNaming.isTopUsed(file));
	}
}
