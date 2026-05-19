import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public class ChatServer {
    private static final int DEFAULT_PORT = 9001;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<String, PrintWriter> clients = new LinkedHashMap<>();

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        ServerSocket listener;

        try {
            listener = new ServerSocket(port);
        } catch (BindException e) {
            System.out.println("Port " + port + " is already in use. Close the running server or start this one on another port.");
            System.out.println("Example: java ChatServer 9002");
            return;
        }

        System.out.println("Server is running on port " + port + "...");
        try {
            while (true) {
                new Handler(listener.accept()).start();
            }
        } finally {
            listener.close();
        }
    }

    private static class Handler extends Thread {
        private final Socket socket;
        private String username;
        private PrintWriter out;

        Handler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                username = registerUser(in.readLine());
                out.println("NAME|" + escape(username));
                broadcastSystem(username + " joined the chat.");
                broadcastUsers();

                String input;
                while ((input = in.readLine()) != null) {
                    input = input.trim();
                    if (input.isEmpty()) {
                        continue;
                    }

                    if (input.equalsIgnoreCase("/quit")) {
                        break;
                    }

                    if (input.startsWith("/w ")) {
                        sendPrivateMessage(input);
                    } else {
                        broadcast("MESSAGE|" + escape(username) + "|" + escape(input) + "|" + currentTime());
                    }
                }
            } catch (IOException e) {
                System.out.println(e.getMessage());
            } finally {
                removeUser();
                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println(e.getMessage());
                }
            }
        }

        private String registerUser(String firstLine) {
            String requestedName = "Guest";
            if (firstLine != null && firstLine.startsWith("NAME ")) {
                requestedName = firstLine.substring(5).trim();
            }

            requestedName = cleanUsername(requestedName);
            synchronized (clients) {
                String availableName = requestedName;
                int suffix = 2;
                while (clients.containsKey(availableName)) {
                    availableName = requestedName + suffix;
                    suffix++;
                }
                clients.put(availableName, out);
                return availableName;
            }
        }

        private void sendPrivateMessage(String input) {
            String[] parts = input.split("\\s+", 3);
            if (parts.length < 3) {
                out.println("SYSTEM|" + escape("Use /w username message to send a private message."));
                return;
            }

            String receiver = parts[1];
            String message = parts[2];
            PrintWriter receiverOut;

            synchronized (clients) {
                receiverOut = clients.get(receiver);
            }

            if (receiverOut == null) {
                out.println("SYSTEM|" + escape("User '" + receiver + "' is not online."));
                return;
            }

            String payload = "PRIVATE|" + escape(username) + "|" + escape(receiver) + "|" + escape(message) + "|" + currentTime();
            receiverOut.println(payload);
            out.println(payload);
        }

        private void removeUser() {
            if (username == null) {
                return;
            }

            synchronized (clients) {
                clients.remove(username);
            }
            broadcastSystem(username + " left the chat.");
            broadcastUsers();
        }
    }

    private static void broadcast(String message) {
        synchronized (clients) {
            for (PrintWriter writer : clients.values()) {
                writer.println(message);
            }
        }
    }

    private static void broadcastSystem(String message) {
        broadcast("SYSTEM|" + escape(message));
    }

    private static void broadcastUsers() {
        StringBuilder users = new StringBuilder();
        synchronized (clients) {
            for (String user : clients.keySet()) {
                if (users.length() > 0) {
                    users.append(",");
                }
                users.append(escape(user));
            }
        }
        broadcast("USERS|" + users);
    }

    private static String cleanUsername(String username) {
        String cleaned = username == null ? "" : username.trim().replaceAll("\\s+", "_");
        if (cleaned.isEmpty()) {
            return "Guest";
        }
        return cleaned.length() > 20 ? cleaned.substring(0, 20) : cleaned;
    }

    private static String currentTime() {
        return LocalTime.now().format(TIME_FORMAT);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("|", "\\|").replace(",", "\\,");
    }
}
