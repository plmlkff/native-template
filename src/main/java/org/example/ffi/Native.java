package org.example.ffi;

import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.HashMap;

public final class Native {
    private Native() {
    }

    public static <T> T load(String library, Class<T> type) {
        if (!type.isInterface()) {
            throw new IllegalArgumentException("Ожидался интерфейс, получен " + type.getTypeName());
        }

        var symbols = open(library);
        var functions = new HashMap<Method, NativeFunction>();
        for (var method : type.getMethods()) {
            if (Modifier.isAbstract(method.getModifiers())) {
                functions.put(method, NativeFunction.bind(method, symbols, library));
            }
        }

        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> type.getName() + " (" + library + ")";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                };
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            return functions.get(method).invoke(args);
        };
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static SymbolLookup open(String library) {
        if (library == null || library.isBlank()) {
            throw new IllegalArgumentException("Укажите имя библиотеки или путь к ней");
        }
        try {
            return SymbolLookup.libraryLookup(library, Arena.ofAuto());
        } catch (IllegalArgumentException | UnsatisfiedLinkError e) {
            throw new IllegalArgumentException("Не удалось загрузить библиотеку " + library, e);
        }
    }
}
