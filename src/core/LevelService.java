package core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class LevelService {
  public static final int PAGE_SIZE = 8;

  public static final class Summary {
    private final int id;
    private final String name;
    private final String author;

    public Summary(int id, String name, String author) {
      this.id = id;
      this.name = name;
      this.author = author;
    }

    public int id() {
      return id;
    }

    public String name() {
      return name;
    }

    public String author() {
      return author;
    }
  }

  private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private final String base;

  public LevelService() {
    this(System.getProperty("lazerlox.api",
        System.getenv().getOrDefault("LAZERLOX_API", "http://130.131.97.156/api")));
  }

  public LevelService(String base) {
    this.base = base.replaceAll("/+$", "");
  }

  public CompletableFuture<List<Summary>> list(int page) {
    if (page < 0)
      throw new IllegalArgumentException("Invalid page.");

    String path = "/levels.php?offset=" + ((long) page * PAGE_SIZE) + "&limit=" + PAGE_SIZE;
    HttpRequest request = request(path).GET().build();
    return send(request, 200).thenApply(body -> {
      List<Summary> result = new ArrayList<>();
      for (String line : body.lines().toList()) {
        if (line.isBlank())
          continue;

        String[] parts = line.split("\\t", -1);
        if (parts.length != 3 || parts[1].isBlank() || parts[2].isBlank())
          throw new IllegalArgumentException("Invalid server list.");

        int id = Integer.parseInt(parts[0]);
        if (id < 1)
          throw new IllegalArgumentException("Invalid level ID.");

        result.add(new Summary(id, parts[1], parts[2]));
      }
      if (result.size() > PAGE_SIZE)
        throw new IllegalArgumentException("Invalid server page size.");

      return List.copyOf(result);
    });
  }

  public CompletableFuture<LevelData> download(int id) {
    if (id < 1)
      throw new IllegalArgumentException("Invalid level ID.");

    HttpRequest request = request("/level.php?id=" + id).GET().build();
    return send(request, 200).thenApply(LevelData::parseNetwork);
  }

  public CompletableFuture<Integer> upload(LevelData data) {
    data.requirePlayable();
    HttpRequest request = request("/upload.php")
        .header("Content-Type", "text/plain; charset=utf-8")
        .POST(HttpRequest.BodyPublishers.ofString(data.encode(), StandardCharsets.UTF_8)).build();
    return send(request, 201).thenApply(body -> {
      int id = Integer.parseInt(body.strip());
      if (id < 1)
        throw new IllegalArgumentException("Invalid uploaded ID.");
      return id;
    });
  }

  private HttpRequest.Builder request(String path) {
    return HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(10));
  }

  private CompletableFuture<String> send(HttpRequest request, int expected) {
    return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        .thenApply(response -> {
          if (response.statusCode() != expected) {
            String message = response.body().strip().replaceAll("[\\r\\n]+", " ");
            throw new IllegalStateException("Server HTTP " + response.statusCode() + ": "
                + message.substring(0, Math.min(160, message.length())));
          }
          return response.body();
        });
  }
}
