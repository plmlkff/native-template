package org.example.ffi;

import org.example.demo.ExampleLibrary;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeTest {
    private final String example = System.getProperty("example.library");

    @Test
    void callsMultipleLibrariesByMethodNameAndNativeName() {
        boolean mac = System.getProperty("os.name").startsWith("Mac");
        var math = Native.load(mac ? "/usr/lib/libm.dylib" : "libm.so.6", MathLibrary.class);
        var libc = Native.load(mac ? "/usr/lib/libc.dylib" : "libc.so.6", StandardLibrary.class);
        var library = Native.load(example, ExampleLibrary.class);

        assertEquals(4.0, math.sqrt(16));
        assertEquals(42, libc.absoluteValue(-42));
        assertEquals(3.0f, library.half(6.0f));
        assertEquals(9.0, math.sqrt(81));
        assertEquals(7, libc.absoluteValue(-7));
    }

    @Test
    void passesPrimitiveValuesAndCallsVoidAndNoArgumentFunctions() {
        var library = Native.load(example, ExampleLibrary.class);

        assertEquals(16.0, library.calculate(2, 3.5, 4.0f));
        assertEquals(5_000_000_000L, library.identity64(5_000_000_000L));
        assertEquals(-1.25f, library.half(-2.5f));
        library.storeValue(-42);
        assertEquals(-42, library.readValue());
    }

    @Test
    void acceptsOnlyAsciiStringsWithoutNullCharacters() {
        var library = Native.load(example, ExampleLibrary.class);

        assertEquals(5L, library.length("Hello"));
        assertEquals(0L, library.length(""));
        assertThrows(IllegalArgumentException.class, () -> library.length("a\0b"));
        assertThrows(IllegalArgumentException.class, () -> library.length("Привет"));
    }

    @Test
    void reportsMissingLibrary() {
        String missing = example + ".missing";
        var error = assertThrows(IllegalArgumentException.class,
                () -> Native.load(missing, ExampleLibrary.class));
        assertTrue(error.getMessage().contains(missing));
    }

    @Test
    void reportsMissingFunction() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> Native.load(example, MissingFunction.class));
        assertTrue(error.getMessage().contains("missingFunction"));
    }

    @Test
    void rejectsUnsupportedParameterAndReturnTypes() {
        var parameter = assertThrows(IllegalArgumentException.class,
                () -> Native.load(example, InvalidParameter.class));
        var result = assertThrows(IllegalArgumentException.class,
                () -> Native.load(example, InvalidResult.class));
        assertTrue(parameter.getMessage().contains("boolean"));
        assertTrue(result.getMessage().contains("String"));
    }

    interface MathLibrary {
        double sqrt(double value);
    }

    interface StandardLibrary {
        @NativeName("abs")
        int absoluteValue(int value);
    }

    interface MissingFunction {
        int missingFunction();
    }

    interface InvalidParameter {
        @NativeName("store_value")
        void storeValue(boolean value);
    }

    interface InvalidResult {
        @NativeName("read_value")
        String readValue();
    }
}
