package my.dinie.x50tv;

/** Penghubung antara app di telefon (MainActivity) dan skrin kereta (WebRenderer). */
public final class CarBridge {
    private static WebRenderer renderer;
    private static String pendingUrl;

    private CarBridge() {}

    static synchronized void attach(WebRenderer r) {
        renderer = r;
        if (pendingUrl != null) {
            r.open(pendingUrl);
            pendingUrl = null;
        }
    }

    static synchronized void detach(WebRenderer r) {
        if (renderer == r) renderer = null;
    }

    /** @return true kalau terus dihantar ke kereta, false kalau disimpan untuk nanti. */
    static synchronized boolean open(String url) {
        if (renderer != null) {
            renderer.open(url);
            return true;
        }
        pendingUrl = url;
        return false;
    }

    static synchronized boolean isConnected() {
        return renderer != null;
    }
}
