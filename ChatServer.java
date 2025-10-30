package application;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;
/*
 * ChatServer.java
 *
 * A simple multi-client chat server using Java sockets.
 *
 * Usage:
 *   java ChatServer [port]
 * If no port is provided, default is 12345.
 *
 * Key points:
 * - Accepts multiple clients using ServerSocket.
 * - Uses a thread (ClientHandler) per client.
 * - Maintains connected clients in a thread-safe ConcurrentHashMap.
 * - Broadcasts messages to all connected clients.
 * - Removes clients and notifies others on disconnect.
 */


/* Main server class */
public class ChatServer {

    // Map of username -> ClientHandler. Thread-safe.
    private final ConcurrentMap<String, ClientHandler> clients = new ConcurrentHashMap<>();

    private ServerSocket serverSocket;
    
    //private volatile boolean running = true; // control flag

    public static void main(String[] args) {
        int port = 12345; // default port
        if (args.length >= 1) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port number, using default 12345.");
            }
        }

        ChatServer server = new ChatServer();
        server.start(port);
    }

    /* Start server and accept client connections */
    public void start(int port) {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("Chat server started on port " + port + ". Waiting for clients...");
            
            //Start a separate thread to listen for the "exit" command
            //new Thread(() -> listenForShutdownCommand()).start();

            while (true) {
                Socket socket = serverSocket.accept(); // blocking
                System.out.println("New connection from " + socket.getRemoteSocketAddress());

                // Create and start a handler thread for this client
                ClientHandler handler = new ClientHandler(this, socket);
                Thread t = new Thread(handler);
                t.start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
        	System.out.println("ssss...");
            shutdown();
        }
    }
    
    /* New method — waits for admin to type "exit" in the console*/
    /*private void listenForShutdownCommand() {
        try (BufferedReader console = new BufferedReader(new InputStreamReader(System.in))) {
            String command;
            while ((command = console.readLine()) != null) {
                if (command.equalsIgnoreCase("exit")) {
                    System.out.println("Shutdown command received...");
                    running = false;
                    shutdown();
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading console input: " + e.getMessage());
        }
    }*/

    /* Broadcast a message to all connected clients */
    public void broadcast(String message) {
        // iterate over snapshot of handlers
        for (ClientHandler handler : clients.values()) {
            handler.sendMessage(message);
        }
    }

    /* Register a client with a username */
    public boolean registerClient(String username, ClientHandler handler) {
        // Ensure username uniqueness: putIfAbsent returns null if inserted successfully
        ClientHandler existing = clients.putIfAbsent(username, handler);
        return existing == null;
    }

    /* Remove a client */
    public void removeClient(String username) {
        if (username != null) {
            clients.remove(username);
            broadcast("[Server]: " + username + " has left the chat.");
            System.out.println("Client '" + username + "' removed.");
        }
    }

    /* Clean shutdown */
    public void shutdown() {
        System.out.println("Shutting down server...");
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            // Close all client connections
            for (ClientHandler handler : clients.values()) {
                handler.closeConnection();
            }
        } catch (IOException e) {
            System.err.println("Error during shutdown: " + e.getMessage());
        }
    }

    /**
     * ClientHandler - handles an individual client's communication.
     * Each handler runs on its own thread.
     */
    static class ClientHandler implements Runnable {
        private final ChatServer server;
        private final Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String username; // assigned by the client (must be unique)

        public ClientHandler(ChatServer server, Socket socket) {
            this.server = server;
            this.socket = socket;
        }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // 1) Ask for and register username
                out.println("Welcome! Please enter a username:");
                String requested;
                while (true) {
                    requested = in.readLine();
                    if (requested == null) {
                        // client closed connection before providing username
                        closeConnection();
                        return;
                    }
                    requested = requested.trim();
                    if (requested.isEmpty()) {
                        out.println("Username cannot be empty. Try again:");
                        continue;
                    }
                    // Attempt to register
                    boolean registered = server.registerClient(requested, this);
                    if (registered) {
                        username = requested;
                        out.println("USERNAME_ACCEPTED");
                        break;
                    } else {
                        out.println("Username already taken. Try another:");
                    }
                }

                // Notify others
                server.broadcast("[Server]: " + username + " has joined the chat.");
                System.out.println(username + " has joined.");

                // 2) Read messages from client and broadcast
                String clientMessage;
                while ((clientMessage = in.readLine()) != null) {
                    clientMessage = clientMessage.trim();
                    if (clientMessage.equalsIgnoreCase("/quit") || clientMessage.equalsIgnoreCase("exit")) {
                        // Client wishes to disconnect
                        break;
                    }
                    if (!clientMessage.isEmpty()) {
                        String messageToSend = "[" + username + "]: " + clientMessage;
                        server.broadcast(messageToSend);
                        System.out.println("Broadcasted: " + messageToSend);
                    }
                }
            } catch (IOException e) {
                System.err.println("Connection error with client " + username + ": " + e.getMessage());
            } finally {
                closeConnection();
            }
        }

        /* Send a message to this client */
        public void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        /* Cleanly close this client's connection and remove from server */
        public void closeConnection() {
            try {
                if (username != null) {
                    server.removeClient(username);
                }
                if (in != null) {
                    in.close();
                }
                if (out != null) {
                    out.close();
                }
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                System.err.println("Error closing connection for " + username + ": " + e.getMessage());
            }
        }
    }
}
