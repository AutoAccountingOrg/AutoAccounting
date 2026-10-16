package de.robv.android.xposed;

public abstract class XC_MethodReplacement extends XC_MethodHook {
    @Override protected final void beforeHookedMethod(MethodHookParam param) throws Throwable {
        try { param.setResult(replaceHookedMethod(param)); } catch (Throwable t) { param.setThrowable(t); }
    }
    protected abstract Object replaceHookedMethod(MethodHookParam param) throws Throwable;
    public static XC_MethodReplacement returnConstant(final Object result) {
        return new XC_MethodReplacement() { @Override protected Object replaceHookedMethod(MethodHookParam p) { return result; } };
    }
}
