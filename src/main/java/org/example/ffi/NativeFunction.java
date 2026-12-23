package org.example.ffi;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

record NativeFunction(MethodHandle handle, List<Integer> stringParameters) {
    private static final Map<Class<?>, ValueLayout> LAYOUTS = Map.of(
            int.class, ValueLayout.JAVA_INT,
            long.class, ValueLayout.JAVA_LONG,
            float.class, ValueLayout.JAVA_FLOAT,
            double.class, ValueLayout.JAVA_DOUBLE
    );

    static NativeFunction bind(Method method, SymbolLookup symbols, String library) {
        var types = method.getParameterTypes();
        var parameters = new MemoryLayout[types.length];
        var strings = new ArrayList<Integer>();
        for (int i = 0; i < types.length; i++) {
            if (types[i] == String.class) {
                parameters[i] = ValueLayout.ADDRESS;
                strings.add(i);
            } else {
                parameters[i] = layout(types[i], method);
            }
        }

        var result = method.getReturnType();
        var descriptor = result == void.class
                ? FunctionDescriptor.ofVoid(parameters)
                : FunctionDescriptor.of(layout(result, method), parameters);

        var annotation = method.getAnnotation(NativeName.class);
        String name = annotation == null ? method.getName() : annotation.value();
        var address = symbols.find(name).orElseThrow(() ->
                new IllegalArgumentException("В библиотеке " + library + " нет функции " + name));
        var handle = Linker.nativeLinker().downcallHandle(address, descriptor);
        return new NativeFunction(handle, strings);
    }

    private static ValueLayout layout(Class<?> type, Method method) {
        var layout = LAYOUTS.get(type);
        if (layout == null) {
            throw new IllegalArgumentException("Неподдерживаемый тип " + type.getTypeName() + " в " + method);
        }
        return layout;
    }

    Object invoke(Object[] args) throws Throwable {
        if (stringParameters.isEmpty()) {
            return handle.invokeWithArguments(args);
        }
        try (var arena = Arena.ofConfined()) {
            for (int index : stringParameters) {
                String text = (String) args[index];
                if (text == null || text.chars().anyMatch(c -> c == 0 || c > 127)) {
                    throw new IllegalArgumentException("Аргумент " + (index + 1)
                            + " должен быть ASCII-строкой без нулевых символов");
                }
                args[index] = arena.allocateFrom(text);
            }
            return handle.invokeWithArguments(args);
        }
    }
}
