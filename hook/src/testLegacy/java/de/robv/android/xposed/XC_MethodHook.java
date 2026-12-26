package de.robv.android.xposed;

import java.lang.reflect.Member;

/** 测试用 Xposed 运行时替身：与真实 API 同名同签名，由 XposedBridge 的假实现驱动 */
public abstract class XC_MethodHook {
    public XC_MethodHook() {}
    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {}
    protected void afterHookedMethod(MethodHookParam param) throws Throwable {}

    public static final class MethodHookParam {
        public Member method;
        public Object thisObject;
        public Object[] args;
        private Object result;
        private Throwable throwable;
        boolean returnEarly;
        public Object getResult() { return result; }
        public void setResult(Object r) { result = r; throwable = null; returnEarly = true; }
        public Throwable getThrowable() { return throwable; }
        public boolean hasThrowable() { return throwable != null; }
        public void setThrowable(Throwable t) { throwable = t; result = null; returnEarly = true; }
        public Object getResultOrThrowable() throws Throwable { if (throwable != null) throw throwable; return result; }
    }

    public class Unhook {
        private final Member hookMethod;
        Unhook(Member m) { hookMethod = m; }
        public Member getHookedMethod() { return hookMethod; }
        public XC_MethodHook getCallback() { return XC_MethodHook.this; }
        public void unhook() { XposedBridge.unhookMethod(hookMethod, XC_MethodHook.this); }
    }
}
