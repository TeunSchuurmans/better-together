package io.github.teunschuurmans.bettertogether.gametest;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A fake live queue server ({@code /v1/ws}) for mod-only game tests: a tiny WebSocket server (RFC
 * 6455 handshake and text frames, no extensions) that checks the bearer token, answers {@code
 * hello} with {@code welcome}, records what the mod sends and lets the test push messages such as
 * {@code offers}. The JDK's HttpServer can't upgrade a connection, hence this. The real server's
 * queue is tested in its own repo.
 */
final class FakeQueueServer implements AutoCloseable {
  private static final String GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

  private final ServerSocket server;
  private final String token;
  private final List<String> received = new CopyOnWriteArrayList<>();
  private final List<Socket> clients = new CopyOnWriteArrayList<>();

  FakeQueueServer(String token) {
    this.token = token;
    try {
      server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    } catch (IOException e) {
      throw new UncheckedIOException("Could not start the fake queue server", e);
    }
    Thread accept = new Thread(this::acceptLoop, "Fake queue server");
    accept.setDaemon(true);
    accept.start();
  }

  /** The base URL; the mod adds {@code /v1/ws} and swaps http for ws. */
  String url() {
    return "http://" + server.getInetAddress().getHostAddress() + ":" + server.getLocalPort();
  }

  /** Every text message the mod sent, in order. */
  List<String> received() {
    return List.copyOf(received);
  }

  /** Sends a text message to every connected mod. */
  void sendToAll(String json) {
    for (Socket client : clients) {
      try {
        writeFrame(client.getOutputStream(), 0x1, json.getBytes(StandardCharsets.UTF_8));
      } catch (IOException e) {
        clients.remove(client);
      }
    }
  }

  private void acceptLoop() {
    while (!server.isClosed()) {
      try {
        Socket client = server.accept();
        Thread thread = new Thread(() -> serve(client), "Fake queue client");
        thread.setDaemon(true);
        thread.start();
      } catch (IOException e) {
        return;
      }
    }
  }

  private void serve(Socket client) {
    try (client) {
      InputStream in = client.getInputStream();
      OutputStream out = client.getOutputStream();
      String key = null;
      String authorization = null;
      String line = readLine(in);
      if (line == null || !line.startsWith("GET /v1/ws ")) {
        respond(out, "404 Not Found");
        return;
      }
      while ((line = readLine(in)) != null && !line.isEmpty()) {
        int colon = line.indexOf(':');
        if (colon < 0) {
          continue;
        }
        String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        String value = line.substring(colon + 1).trim();
        if (name.equals("sec-websocket-key")) {
          key = value;
        } else if (name.equals("authorization")) {
          authorization = value;
        }
      }
      if (key == null || !("Bearer " + token).equals(authorization)) {
        respond(out, "401 Unauthorized");
        return;
      }
      out.write(
          ("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                  + "Sec-WebSocket-Accept: "
                  + accept(key)
                  + "\r\n\r\n")
              .getBytes(StandardCharsets.US_ASCII));
      out.flush();
      clients.add(client);
      readFrames(new DataInputStream(in), out);
    } catch (IOException e) {
      // The mod or the test closed the connection.
    } finally {
      clients.remove(client);
    }
  }

  private void readFrames(DataInputStream in, OutputStream out) throws IOException {
    ByteArrayOutputStream message = new ByteArrayOutputStream();
    while (true) {
      int first = in.readUnsignedByte();
      int second = in.readUnsignedByte();
      boolean fin = (first & 0x80) != 0;
      int opcode = first & 0x0F;
      long length = second & 0x7F;
      if (length == 126) {
        length = in.readUnsignedShort();
      } else if (length == 127) {
        length = in.readLong();
      }
      byte[] mask = new byte[4];
      if ((second & 0x80) != 0) {
        in.readFully(mask);
      }
      byte[] payload = new byte[(int) length];
      in.readFully(payload);
      for (int i = 0; i < payload.length; i++) {
        payload[i] ^= mask[i % 4];
      }
      switch (opcode) {
        case 0x0, 0x1 -> {
          message.write(payload);
          if (fin) {
            onText(message.toString(StandardCharsets.UTF_8), out);
            message.reset();
          }
        }
        case 0x8 -> {
          writeFrame(out, 0x8, payload);
          return;
        }
        case 0x9 -> writeFrame(out, 0xA, payload);
        default -> {}
      }
    }
  }

  private void onText(String text, OutputStream out) throws IOException {
    received.add(text);
    if (text.contains("\"type\":\"hello\"")) {
      writeFrame(
          out,
          0x1,
          "{\"type\":\"welcome\",\"protocolVersion\":1,\"paused\":false}"
              .getBytes(StandardCharsets.UTF_8));
    }
  }

  private static void writeFrame(OutputStream out, int opcode, byte[] payload) throws IOException {
    synchronized (out) {
      out.write(0x80 | opcode);
      if (payload.length < 126) {
        out.write(payload.length);
      } else if (payload.length <= 0xFFFF) {
        out.write(126);
        out.write(payload.length >>> 8);
        out.write(payload.length & 0xFF);
      } else {
        throw new IOException("Test messages over 64 KiB are not supported");
      }
      out.write(payload);
      out.flush();
    }
  }

  private static void respond(OutputStream out, String status) throws IOException {
    out.write(
        ("HTTP/1.1 " + status + "\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
    out.flush();
  }

  private static String readLine(InputStream in) throws IOException {
    StringBuilder line = new StringBuilder();
    int c;
    while ((c = in.read()) != -1) {
      if (c == '\n') {
        int end = line.length();
        return end > 0 && line.charAt(end - 1) == '\r'
            ? line.substring(0, end - 1)
            : line.toString();
      }
      line.append((char) c);
    }
    return line.isEmpty() ? null : line.toString();
  }

  private static String accept(String key) {
    try {
      byte[] hash =
          MessageDigest.getInstance("SHA-1")
              .digest((key + GUID).getBytes(StandardCharsets.US_ASCII));
      return Base64.getEncoder().encodeToString(hash);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  @Override
  public void close() {
    try {
      server.close();
      for (Socket client : clients) {
        client.close();
      }
    } catch (IOException e) {
      // Closing anyway.
    }
  }
}
