package com.yallahnsafro.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Sends requests to other websites (Duffel and LiteAPI) and returns their answer as text.
 * Uses the HTTP client that is built into Java, so no extra library is needed.
 */
public class HttpHelper {

    private static final Duration TIMEOUT = Duration.ofSeconds(20);
    private static final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    /** GET request. Throws an exception with a readable message if something goes wrong. */
    public static String get(String url, Map<String, String> headers) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT).GET();
        for (String name : headers.keySet()) {
            request.header(name, headers.get(name));
        }
        return send(request.build());
    }

    /** POST request with a JSON body. */
    public static String postJson(String url, Map<String, String> headers, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        for (String name : headers.keySet()) {
            request.header(name, headers.get(name));
        }
        return send(request.build());
    }

    private static String send(HttpRequest request) throws Exception {
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        String body = readBody(response);

        if (response.statusCode() < 200 || response.statusCode() > 299) {
            // Keep the error short: the first 300 characters are enough to understand it.
            if (body.length() > 300) {
                body = body.substring(0, 300) + "…";
            }
            throw new Exception("HTTP " + response.statusCode() + " from " + request.uri().getHost() + ": " + body);
        }
        return body;
    }

    /** Duffel sends its answers compressed (gzip). This un-compresses them when needed. */
    private static String readBody(HttpResponse<byte[]> response) throws IOException {
        byte[] bytes = response.body();
        String encoding = response.headers().firstValue("Content-Encoding").orElse("");
        if (encoding.toLowerCase().contains("gzip")) {
            InputStream unzipped = new GZIPInputStream(new ByteArrayInputStream(bytes));
            bytes = unzipped.readAllBytes();
            unzipped.close();
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
