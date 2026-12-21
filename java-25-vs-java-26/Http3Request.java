// JDK 26+: HTTP/3 in the HTTP Client (JEP 517). HTTP/3 is opt-in.
// Run: java Http3Request.java [url]
//
// Where you set HTTP_3 matters:
//   on the client  -> the first request still went over HTTP/2; HTTP/3 was used once the
//                     server had advertised it (alt-svc header)
//   on the request -> HTTP/3 was used from the first request
// A server without HTTP/3 (e.g. https://openjdk.org/) stays on HTTP/2 either way.
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

void main(String[] args) throws Exception {
    var uri = URI.create(args.length > 0 ? args[0] : "https://www.cloudflare.com/");

    IO.println("HTTP_3 set on the client:");
    try (var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_3).build()) {
        var request = HttpRequest.newBuilder(uri).GET().build();
        send(client, request);
        send(client, request);
    }

    IO.println("HTTP_3 set on the request:");
    try (var client = HttpClient.newHttpClient()) {
        var request = HttpRequest.newBuilder(uri).version(HttpClient.Version.HTTP_3).GET().build();
        send(client, request);
        send(client, request);
    }
}

void send(HttpClient client, HttpRequest request) throws Exception {
    var response = client.send(request, HttpResponse.BodyHandlers.discarding());
    IO.println("  status " + response.statusCode() + ", protocol " + response.version()
            + ", alt-svc " + response.headers().firstValue("alt-svc").orElse("-"));
}
