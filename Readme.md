# 💬 Online Chat Application (Java)

## 🧠 Overview
This project is a simple **multi-client chat application** built using **Java socket programming**.  
It allows multiple users to connect to a central server, send messages, and receive broadcasts from other users in real-time through a text-based interface.

---

## ⚙️ Components

### 🖥️ Server: `ChatServer.java`
- Uses `ServerSocket` to accept multiple client connections.
- Handles each client in a separate thread.
- Broadcasts messages to all connected clients.
- Cleans up disconnected users automatically.

### 💻 Client: `ChatClient.java`
- Connects to the server using `Socket`.
- Lets users enter a username.
- Sends messages and listens for updates in real-time using threading.
- Displays chat messages in the format:  

---

## 🧱 Requirements
- Java 8 or higher
- Eclipse IDE or any Java compiler
- A terminal or multiple console views (for multiple clients)

---

## 🚀 How to Run

### 🖥️ Step 1: Run the Server
1. Open `ChatServer.java`.
2. Run it as a **Java Application**.
3. You should see:
Chat server started on port 12345. Waiting for clients...


### 💬 Step 2: Run the Clients
1. Open `ChatClient.java`.
2. Run as a **Java Application**.
3. When prompted, enter:
localhost 12345
4. Type your username and start chatting!

✅ You can run multiple instances of the client (in new consoles) to simulate multiple users.

---

## 🧩 Example Output
**Server Console:**

Chat server started on port 12345. Waiting for clients...

Adewale has joined.

Bolanle has joined.

[Adewale]: Hello everyone!

[Bolanle]: Hi Adewale!

**Client Console (Adewale):**

Connected to chat server at localhost:12345

Welcome! Please enter a username:

Ade

Username accepted. You can now chat! Type /quit or exit to leave.

[Bolanle]: Hi Adewale!

---

## 🧠 How It Works
- The server listens on a port (default `12345`) using `ServerSocket`.
- When a client connects, the server starts a new thread to handle that client.
- Each client sends messages via `PrintWriter` and receives them through `BufferedReader`.
- The server broadcasts every message it receives to all connected clients.
    
## Short Explanation
- **Server** uses `ServerSocket` to accept client connections.
- For each connection, the server creates a `ClientHandler` runnable that:
- Reads the client's chosen username.
- Registers the username in a thread-safe `ConcurrentHashMap`.
- Listens for messages from that client and forwards (broadcasts) them to all connected clients using the map of handlers.
- Cleans up and notifies others when the client disconnects.
- **Client** connects using `Socket`. It:
- Sends chosen username to server and waits for a confirmation message `USERNAME_ACCEPTED`.
- Starts a background listener thread to read and print messages from the server.
- The main thread reads user input and sends messages to the server.

---

## 🧹 Graceful Shutdown
- Press the red stop (⏹️) button in Eclipse to stop the server.
- The server automatically removes disconnected clients.
- Streams and sockets are properly closed to prevent resource leaks.

---

## 👨‍💻 Author
**Ibrahim Odusanya**

---

## License
This is sample/educational code - free to use and modify.
