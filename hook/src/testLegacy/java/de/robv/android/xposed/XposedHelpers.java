package de.robv.android.xposed;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/** 假 XposedHelpers：基于普通反射的最小实现（按名称与实参兼容性匹配方法） */
public final class XposedHelpers {
    public static final class ClassNotFoundError extends Error {
        public ClassNotFoundError(Throwable c) { super(c); }
    }

    public static Class<?> findClass(String name, ClassLoader cl) {
        try { return Class.forName(name, false, cl == null ? XposedHelpers.class.getClassLoader() : cl); }
        catch (ClassNotFoundException e) { throw new ClassNotFoundError(e); }
    }

    private static Class<?> box(Class<?> c) {
        if (!c.isPrimitive()) return c;
        if (c == int.class) return Integer.class; if (c == long.class) return Long.class;
        if (c == double.class) return Double.class; if (c == float.class) return Float.class;
        if (c == boolean.class) return Boolean.class; if (c == short.class) return Short.class;
        if (c == byte.class) return Byte.class; if (c == char.class) return Character.class;
        return Void.class;
    }
    private static boolean fits(Class<?>[] types, Object[] args) {
        if (types.length != args.length) return false;
        for (int i = 0; i < types.length; i++) {
            if (args[i] == null) { if (types[i].isPrimitive()) return false; continue; }
            if (!box(types[i]).isInstance(args[i])) return false;
        }
        return true;
    }
    private static Method findMethod(Class<?> c, String name, Object[] args, boolean wantStatic) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods())
                if (m.getName().equals(name) && Modifier.isStatic(m.getModifiers()) == wantStatic && fits(m.getParameterTypes(), args)) {
                    m.setAccessible(true); return m;
                }
        throw new NoSuchMethodError(c.getName() + "#" + name);
    }
    private static Object call(Method m, Object thiz, Object[] args) {
        try { return m.invoke(thiz, args); }
        catch (InvocationTargetException e) { throw new RuntimeException(e.getCause()); }
        catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }
    public static Object callMethod(Object obj, String name, Object... args) {
        return call(findMethod(obj.getClass(), name, args, false), obj, args);
    }
    public static Object callStaticMethod(Class<?> c, String name, Object... args) {
        return call(findMethod(c, name, args, true), null, args);
    }
    public static Object newInstance(Class<?> c, Object... args) {
        for (Constructor<?> k : c.getDeclaredConstructors())
            if (fits(k.getParameterTypes(), args)) {
                try { k.setAccessible(true); return k.newInstance(args); }
                catch (InvocationTargetException e) { throw new RuntimeException(e.getCause()); }
                catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            }
        throw new NoSuchMethodError(c.getName() + "#<init>");
    }
    private static Field field(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            try { Field f = k.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) {}
        throw new NoSuchFieldError(name);
    }
    public static Object getObjectField(Object o, String n) { try { return field(o.getClass(), n).get(o); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }
    public static void setObjectField(Object o, String n, Object v) { try { field(o.getClass(), n).set(o, v); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }
    public static double getDoubleField(Object o, String n) { try { return field(o.getClass(), n).getDouble(o); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }
    public static void setDoubleField(Object o, String n, double v) { try { field(o.getClass(), n).setDouble(o, v); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }
    public static Object getStaticObjectField(Class<?> c, String n) { try { return field(c, n).get(null); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }

    /** 与真实 API 一致：最后一个参数为回调，其余为参数类型（Class 或类名） */
    public static XC_MethodHook.Unhook findAndHookMethod(Class<?> c, String name, Object... typesAndCallback) {
        XC_MethodHook cb = (XC_MethodHook) typesAndCallback[typesAndCallback.length - 1];
        List<Class<?>> types = new ArrayList<>();
        for (int i = 0; i < typesAndCallback.length - 1; i++) {
            Object t = typesAndCallback[i];
            types.add(t instanceof Class ? (Class<?>) t : findClass((String) t, c.getClassLoader()));
        }
        try {
            Method m = c.getDeclaredMethod(name, types.toArray(new Class<?>[0]));
            return XposedBridge.hookMethod(m, cb);
        } catch (NoSuchMethodException e) { throw new NoSuchMethodError(c.getName() + "#" + name + types); }
    }
    public static XC_MethodHook.Unhook findAndHookMethod(String cls, ClassLoader cl, String name, Object... typesAndCallback) {
        return findAndHookMethod(findClass(cls, cl), name, typesAndCallback);
    }
}
