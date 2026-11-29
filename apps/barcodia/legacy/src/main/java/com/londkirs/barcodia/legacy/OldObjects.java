package com.londkirs.barcodia.legacy;

public final class OldObjects {
    private OldObjects() {}
    public static boolean equals(Object a, Object b) { return a == b || (a != null && a.equals(b)); }
    public static int hashCode(Object value) { return value == null ? 0 : value.hashCode(); }
}
