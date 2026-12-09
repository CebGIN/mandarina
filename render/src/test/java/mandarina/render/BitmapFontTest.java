package mandarina.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BitmapFontTest {

    @Test
    void advanceIncludesSpacing() {
        assertEquals(6, BitmapFont.advance(1));
        assertEquals(12, BitmapFont.advance(2));
    }

    @Test
    void textWidthIsEmptyForEmptyText() {
        assertEquals(0, BitmapFont.textWidth("", 1));
        assertEquals(0, BitmapFont.textWidth("", 3));
    }

    @Test
    void textWidthOmitsTrailingSpacing() {
        assertEquals(5, BitmapFont.textWidth("A", 1));
        assertEquals(11, BitmapFont.textWidth("AB", 1));
        assertEquals(17, BitmapFont.textWidth("ABC", 1));
        assertEquals(22, BitmapFont.textWidth("AB", 2));
    }

    @Test
    void textHeightScales() {
        assertEquals(7, BitmapFont.textHeight(1));
        assertEquals(14, BitmapFont.textHeight(2));
        assertEquals(3.5f, BitmapFont.textHeight(0.5f));
    }

    @Test
    void glyphsAreAvailableForPrintableCharacters() {
        assertNotNull(BitmapFont.glyph('A'));
        assertNotNull(BitmapFont.glyph('0'));
        assertNotNull(BitmapFont.glyph(':'));
        assertNull(BitmapFont.glyph('@'));
    }

    @Test
    void nonAsciiCharactersAreUnknown() {
        assertNull(BitmapFont.glyph('ñ'));
    }
}
