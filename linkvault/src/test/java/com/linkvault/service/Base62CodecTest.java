package com.linkvault.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Base62CodecTest {
    @Test
    void encodesValuesAsSevenCharacterBase62Strings() {
        assertEquals("0000000", Base62Codec.encodeFixedWidth(0));
        assertEquals("000000z", Base62Codec.encodeFixedWidth(35));
        assertEquals("000000Z", Base62Codec.encodeFixedWidth(61));
        assertEquals("0000010", Base62Codec.encodeFixedWidth(62));
        assertEquals("ZZZZZZZ", Base62Codec.encodeFixedWidth(3_521_614_606_207L));
    }

    @Test
    void rejectsNegativeAndOutOfRangeIds() {
        assertThrows(IllegalArgumentException.class, () -> Base62Codec.encodeFixedWidth(-1));
        assertThrows(IllegalArgumentException.class, () -> Base62Codec.encodeFixedWidth(3_521_614_606_208L));
    }
}
