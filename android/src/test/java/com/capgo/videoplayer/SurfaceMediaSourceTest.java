package com.capgo.videoplayer;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.Map;
import okhttp3.HttpUrl;
import okhttp3.Request;
import org.junit.Test;

public class SurfaceMediaSourceTest {

    @Test
    public void onlyInheritHeadersForSameHttpOrigin() {
        HttpUrl origin = HttpUrl.parse("https://media.example/video");
        assertTrue(SurfaceMediaSource.sameOrigin(origin, HttpUrl.parse("https://MEDIA.example:443/next")));
        for (String url : new String[] { "https://cdn.example", "http://media.example", "https://media.example:8443", "file:///video" }) {
            assertFalse(SurfaceMediaSource.sameOrigin(origin, HttpUrl.parse(url)));
        }
        assertFalse(SurfaceMediaSource.sameOrigin(null, null));
    }

    @Test
    public void malformedHeadersFailAsIoErrors() {
        HttpUrl origin = HttpUrl.parse("https://media.example/video");
        Request request = new Request.Builder().url(origin).build();
        for (Map<String, String> headers : java.util.List.of(Map.of("Bad\nName", "value"), Map.of("X-Test", "line\r\nbreak"))) {
            IOException error = assertThrows(IOException.class, () -> SurfaceMediaSource.withHeaders(request, origin, headers));
            assertTrue(error.getCause() instanceof IllegalArgumentException);
        }
    }

    @Test
    public void scopesHeadersOnEveryHop() throws IOException {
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
