import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ChatClient {
    private static final int DEFAULT_PORT = 9001;

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner scanner = new Scanner(System.in)) {

            System.out.print("Enter your name: ");
            String name = scanner.nextLine().trim();
            out.println("NAME " + (name.isEmpty() ? "User" : name));

            Thread readerThread = new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        printServerMessage(line);
                    }
                    System.out.println("Disconnected from server.");
                } catch (IOException e) {
                    System.out.println("Connection closed: " + e.getMessage());
                }
            });
            readerThread.setDaemon(true);
            readerThread.start();

            System.out.println("Type a message and press Enter. Private message: /w username message");
            while (scanner.hasNextLine()) {
                String msg = scanner.nextLine();
                out.println(msg);
                if (msg.equalsIgnoreCase("/quit")) {
                    break;
                }
            }
        }
    }

    private static void printServerMessage(String line) {
        List<String> parts = splitEscaped(line, '|');
        if (parts.isEmpty()) {
            return;
        }

        String type = parts.get(0);
        if ("SYSTEM".equals(type) && parts.size() >= 2) {
            System.out.println("[System] " + unescape(parts.get(1)));
        } else if ("MESSAGE".equals(type) && parts.size() >= 4) {
            System.out.println("[" + parts.get(3) + "] " + unescape(parts.get(1)) + ": " + unescape(parts.get(2)));
        } else if ("PRIVATE".equals(type) && parts.size() >= 5) {
            System.out.println("[" + parts.get(4) + "] [Private] " + unescape(parts.get(1)) + " -> " + unescape(parts.get(2)) + ": " + unescape(parts.get(3)));
        } else if ("USERS".equals(type) && parts.size() >= 2) {
            System.out.println("Online: " + unescape(parts.get(1)));
        }
    }

    private static List<String> splitEscaped(String text, char delimiter) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean escaped = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                current.append('\\').append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == delimiter) {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        if (escaped) {
            current.append('\\');
        }
        parts.add(current.toString());
        return parts;
    }

    private static String unescape(String value) {
        StringBuilder result = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (escaped) {
                result.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else {
                result.append(c);
            }
        }
        if (escaped) {
            result.append('\\');
        }
        return result.toString();
    }
}
