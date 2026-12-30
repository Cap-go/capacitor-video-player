package com.capgo.videoplayer;

import static org.junit.Assert.*;

import java.util.Map;
import okhttp3.HttpUrl;
import okhttp3.Request;
import org.junit.Test;

public class SurfaceMediaSourceTest {

    @Test
    public void scopesHeadersOnEveryHop() {
        HttpUrl origin = HttpUrl.parse("https://media.example/video");
        Map<String, String> headers = Map.of("Cookie", "session=test", "Authorization", "Bearer test");
        Request first = SurfaceMediaSource.withHeaders(new Request.Builder().url(origin).build(), origin, headers);
        assertEquals("Bearer test", first.header("Authorization"));
        for (String url : new String[] { "https://cdn.example", "http://media.example", "https://media.example:8443" }) {
            Request redirected = SurfaceMediaSource.withHeaders(first.newBuilder().url(url).build(), origin, headers);
            assertNull(redirected.header("Authorization"));
            assertNull(redirected.header("Cookie"));
        }
    }
}
