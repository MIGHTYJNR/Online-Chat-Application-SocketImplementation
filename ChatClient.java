package application;

import java.io.*;
import java.net.*;
import java.util.Scanner;

/*
 * ChatClient.java
 *
 * A console-based chat client that connects to ChatServer.
 *
 * Usage:
 *   java ChatClient [server-host] [port]
 * If no host/port provided, defaults to localhost 12345.
 *
 * Key points:
 * - Connects to server via Socket.
 * - Sends chosen username to server and waits for confirmation.
 * - Has two threads:
 *     - main thread reads user input and sends to server.
 *     - Listener thread reads messages from server and prints them.
 * - Use "/quit" or "exit" as input to disconnect gracefully.
 */

public class ChatClient {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username;

    public static void main(String[] args) {
        String host = "localhost";
        int port = 12345;

        if (args.length >= 1) host = args[0];
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port number. Using default 12345.");
            }
        }

        ChatClient client = new ChatClient();
        client.start(host, port);
    }


    public void start(String host, int port) {
        try (Scanner scanner = new Scanner(System.in)) {
            socket = new Socket(host, port);
            System.out.println("Connected to chat server at " + host + ":" + port);

            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // 1) Receive welcome and prompt for username from server
            String serverMsg = in.readLine();
            if (serverMsg != null) {
                System.out.println(serverMsg); // "Welcome! Please enter a username:"
            }

            // Loop until username accepted
            while (true) {
                String inputUsername = scanner.nextLine().trim();
                out.println(inputUsername); // send requested username
                String response = in.readLine();
                if (response == null) {
                    System.out.println("Server closed connection unexpectedly.");
                    closeEverything();
                    return;
                }
                if ("USERNAME_ACCEPTED".equals(response)) {
                    username = inputUsername;
                    System.out.println("Username accepted. You can now chat! Type /quit or exit to leave.");
                    break;
                } else {
                    // Server will send a message explaining problem ("Username already taken..." or prompt)
                    System.out.println(response);
                }
            }

            // 2) Start a listener thread to receive messages from server
            Thread listenerThread = new Thread(new ServerListener());
            listenerThread.start();

            // 3) Main thread reads user input and sends messages
            while (true) {
                String message = scanner.nextLine();
                if (message == null) break;
                message = message.trim();
                if (message.equalsIgnoreCase("/quit") || message.equalsIgnoreCase("exit")) {
                    out.println(message); // inform server, which will close
                    break;
                }
                if (!message.isEmpty()) {
                    out.println(message);
                }
            }

            // After loop, close resources
            closeEverything();
            // Wait for listener thread to exit
            try {
                listenerThread.join(1000);
            } catch (InterruptedException e) {
                // ignore
            }
            System.out.println("Disconnected from server.");

        } catch (IOException e) {
            System.err.println("Could not connect to server: " + e.getMessage());
        }
    }

    /* Listener for server messages */
    private class ServerListener implements Runnable {
        public void run() {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println(line);
                }
            } catch (IOException e) {
                // When socket is closed, readLine() will throw or return null; treat as disconnect
            } finally {
                // If server closed, ensure main thread knows
                closeEverything();
            }
        }
    }

    private synchronized void closeEverything() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            // ignore
        }
    }
}

