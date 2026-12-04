package com.bdmendes.smockito.internal;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;

/**
 * <p>Passes JVM instrumentation to Mockito when it is on the startup classpath.</p>
 *
 * <p>With sbt 2's default classloader layering, the forked test worker loads the test
 * classpath in a separate classloader after the JVM invokes {@code premain}. The agent
 * uses only JDK types so it can start before the Scala library is visible.</p>
 */
public final class MockitoAgent {
    private MockitoAgent() {}

    static Method method() throws ReflectiveOperationException {
        Class<?> clz = Class.forName("org.mockito.internal.PremainAttach");
        return clz.getMethod("premain", String.class, Instrumentation.class);
    }

    public static void premain(String args, Instrumentation instrumentation)
            throws ReflectiveOperationException {
        Method premain;
        try {
            premain = method();
        } catch (Throwable e) {
            System.out.println("Smockito could not start Mockito agent: " + e.getMessage());
            return;
        }
        premain.invoke(null, args, instrumentation);
    }
}
