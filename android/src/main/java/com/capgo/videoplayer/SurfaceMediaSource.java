package com.capgo.videoplayer;

import android.content.Context;
import com.google.android.exoplayer2.ext.okhttp.OkHttpDataSource;
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory;
import com.google.android.exoplayer2.upstream.DefaultDataSource;
import java.io.IOException;
import java.util.Map;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;

final class SurfaceMediaSource {

    private static final OkHttpClient client = new OkHttpClient();

    private SurfaceMediaSource() {}

    static DefaultMediaSourceFactory create(Context context, String url, Map<String, String> headers) {
        HttpUrl origin = HttpUrl.parse(url);
        // Network interceptors run for every redirect and segment. Remove even
        // headers copied from a preceding hop before sending off-origin requests.
        OkHttpClient scoped = client
            .newBuilder()
            .addNetworkInterceptor((chain) -> chain.proceed(withHeaders(chain.request(), origin, headers)))
            .build();
        return new DefaultMediaSourceFactory(new DefaultDataSource.Factory(context, new OkHttpDataSource.Factory(scoped)));
    }

    static boolean sameOrigin(HttpUrl origin, HttpUrl target) {
        return (
            origin != null &&
            target != null &&
            origin.scheme().equals(target.scheme()) &&
            origin.host().equals(target.host()) &&
            origin.port() == target.port()
        );
    }

    static Request withHeaders(Request request, HttpUrl origin, Map<String, String> headers) throws IOException {
        boolean allowed = sameOrigin(origin, request.url());
        Request.Builder builder = request.newBuilder();
        try {
            for (Map.Entry<String, String> header : headers.entrySet()) {
                if (allowed) builder.header(header.getKey(), header.getValue());
                else builder.removeHeader(header.getKey());
            }
        } catch (IllegalArgumentException invalidHeader) {
            throw new IOException("Invalid video request header", invalidHeader);
        }
        return builder.build();
    }
}
