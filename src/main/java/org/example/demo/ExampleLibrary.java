package org.example.demo;

import org.example.ffi.NativeName;

public interface ExampleLibrary {
    double calculate(int a, double b, float c);

    long identity64(long value);

    float half(float value);

    @NativeName("store_value")
    void storeValue(int value);

    @NativeName("read_value")
    int readValue();

    @NativeName("ascii_length")
    long length(String text);
}
