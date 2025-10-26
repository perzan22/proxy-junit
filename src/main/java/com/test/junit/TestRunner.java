package com.test.junit;

import com.test.junit.anotation.*;
import com.test.junit.assertion.AssertionsRuntimeException;
import com.test.junit.timeout.TimeoutRuntimeException;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TestRunner {

    private final List<Class<?>> testClasses = new ArrayList<>();

    public void register(Class<?> testClass) {
        testClasses.add(testClass);
    }

    public void register(Class<?>... testClasses) {
        this.testClasses.addAll(Arrays.asList(testClasses));
    }

    public void run() {
        testClasses.forEach(TestRunner::processTest);
    }

    private static void processTest(Class<?> test) {

        Object instance = createInstance(test);
        Method[] methods = test.getMethods();
        List<Method> testMethods = findMethodByAnnotation(methods, Test.class);
        List<Method> beforeEachMethods = findMethodByAnnotation(methods, BeforeMethod.class);
        List<Method> beforeAllMethods = findMethodByAnnotation(methods, BeforeAll.class);
        List<Method> afterEachMethods = findMethodByAnnotation(methods, AfterMethod.class);
        List<Method> afterAllMethods = findMethodByAnnotation(methods, AfterAll.class);

        invokeMethods(instance, beforeAllMethods);
        invokeTestMethods(instance, beforeEachMethods, testMethods, afterEachMethods);
        invokeMethods(instance, afterAllMethods);
    }

    private static Object createInstance(Class<?> test) {
        try {
            Constructor<?> constructor = test.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static List<Method> findMethodByAnnotation(Method[] methods, Class<? extends Annotation> annotation) {
        return Arrays.stream(methods)
                .filter(method -> method.isAnnotationPresent(annotation))
                .toList();
    }

    private static void invokeMethods(Object instance, List<Method> methods) {
        methods.forEach(method -> {
            try {
                method.invoke(instance);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void invokeTestMethods(Object instance, List<Method> beforeEachMethods,
                                          List<Method> methods, List<Method> afterEachMethods) {
        methods.forEach(method -> {
            try {
                method.setAccessible(true);
                long startTestTime = System.currentTimeMillis();
                invokeMethods(instance, beforeEachMethods);
                method.invoke(instance);
                invokeMethods(instance, afterEachMethods);
                long endTestTime = System.currentTimeMillis();
                if (method.isAnnotationPresent(Description.class)) {
                    handleDescription(method);
                }
                if (method.isAnnotationPresent(Timeout.class)) {
                    checkIfTimeoutExceeded(method, endTestTime, startTestTime);
                }
                handleSunnyDayScenario(method);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof AssertionsRuntimeException) {
                    AssertionsRuntimeException ae = (AssertionsRuntimeException) e.getCause();
                    handleAssertionException(method, ae);
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            } catch (TimeoutRuntimeException e) {
                handleTimeoutMessage(method, e);
            }
        });
    }

    private static void checkIfTimeoutExceeded(Method method, long endTestTime, long startTestTime) {
        Timeout timeout = method.getAnnotation(Timeout.class);
        TimeUnit timeUnit = timeout.timeUnit();
        long testDuration = getTestDuration(endTestTime, startTestTime, timeUnit);
        if (testDuration > timeout.time()) {
            throw new TimeoutRuntimeException(timeout.time(), testDuration, timeUnit);
        }
    }

    private static long getTestDuration(long endTestTime, long startTestTime, TimeUnit timeUnit) {
        long testDuration = endTestTime - startTestTime;
        if (timeUnit.equals(TimeUnit.SECONDS)) {
            testDuration = testDuration / 1000;
        } else if (timeUnit.equals(TimeUnit.MINUTES)) {
            testDuration = testDuration / (1000 * 60);
        }
        return testDuration;
    }

    private static void handleTimeoutMessage(Method method, TimeoutRuntimeException tre) {
        System.out.println(ConsoleColors.RED);
        System.out.printf("[Test method %s] is failed. Test exceeded time limit of %d %s%n",
                method.getName(), tre.getExpectedTime(), tre.getTimeUnit().name().toLowerCase());
        System.out.println(ConsoleColors.RESET);
    }

    private static void handleAssertionException(Method method, AssertionsRuntimeException e) {
        System.out.println(ConsoleColors.RED);
        System.out.printf("[Test method %s] is failed. Expected = [%s]; actual = [%s]%n", method.getName(), e.getExpected(), e.getActual());
        System.out.println(ConsoleColors.RESET);
    }

    private static void handleSunnyDayScenario(Method method) {
        System.out.println(ConsoleColors.GREEN);
        System.out.printf("[Test method %s] is successful%n", method.getName());
        System.out.println(ConsoleColors.RESET);
    }

    private static void handleDescription(Method method) {
        Description description = method.getAnnotation(Description.class);
        System.out.print(ConsoleColors.YELLOW);
        System.out.printf("Description: %s", description.message());
        System.out.print(ConsoleColors.RESET);
    }
}
