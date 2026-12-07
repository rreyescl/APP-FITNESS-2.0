package com.appfitness.catalog;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * URL de tutorial permitida: solo HTTPS, solo youtube.com, www.youtube.com o youtu.be, sin usuario ni puerto, y con la
 * forma de un video (/watch?v=…, /shorts/… o youtu.be/…). La base de datos aplica la misma regla.
 */
public final class TutorialUrls {
    private static final Set<String> HOSTS = Set.of("youtube.com", "www.youtube.com", "youtu.be");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{6,20}");
    private static final Pattern QUERY = Pattern.compile("[A-Za-z0-9_=&.-]*");

    private TutorialUrls() {}

    public static boolean isAllowed(String url) {
        if (url == null || url.length() > 200 || !url.equals(url.strip())) return false;
        URI u;
        try {
            u = new URI(url);
        } catch (URISyntaxException e) {
            return false;
        }
        if (!"https".equals(u.getScheme()) || u.getRawUserInfo() != null || u.getPort() != -1 || u.getRawFragment() != null) return false;
        String host = u.getHost();
        if (host == null || !HOSTS.contains(host)) return false;
        String path = u.getRawPath() == null ? "" : u.getRawPath();
        String query = u.getRawQuery();
        if (query != null && !QUERY.matcher(query).matches()) return false;
        if (host.equals("youtu.be")) return path.length() > 1 && ID.matcher(path.substring(1)).matches();
        if (path.startsWith("/shorts/")) return ID.matcher(path.substring("/shorts/".length())).matches();
        if (path.equals("/watch") && query != null) {
            for (String kv : query.split("&")) {
                if (kv.startsWith("v=") && ID.matcher(kv.substring(2)).matches()) return true;
            }
        }
        return false;
    }
}
