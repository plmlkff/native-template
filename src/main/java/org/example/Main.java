package org.example;

import org.example.demo.ExampleLibrary;
import org.example.ffi.Native;

public final class Main {
    public static void main(String[] args) {
        var example = Native.load(System.getProperty("example.library"), ExampleLibrary.class);

        System.out.println("calculate(2, 3.5, 4.0f) = " + example.calculate(2, 3.5, 4.0f));
        System.out.println("identity64(5_000_000_000L) = " + example.identity64(5_000_000_000L));
        System.out.println("half(-2.5f) = " + example.half(-2.5f));
        example.storeValue(42);
        System.out.println("readValue() = " + example.readValue());
        System.out.println("length(\"Hello\") = " + example.length("Hello"));
    }
}
