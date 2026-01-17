package singleThreaded;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

// We are building a single threaded server that listens for incoming client connections on a specified port.
// We are building a simple server application that listens for incoming client connections on a specified port (8080).
public class Server {

    public void run() {
        int port = 8010;

        // Create a server socket to listen for incoming connections.
        // Below ServerSocket object listens on the specified port (8080) for incoming client connections.
        try {
            ServerSocket serverSocket = new ServerSocket(port); // Listening on port 8080
            serverSocket.setSoTimeout(20000);                   // Set a timeout of 10 seconds

            // We have set a timeout of 10 seconds on the server socket using setSoTimeout method.
            // This means that if no client connects within 10 seconds, the accept() method will throw a SocketTimeoutException,
            // allowing the server to handle the situation gracefully instead of blocking indefinitely.
            // We have added it because it is a good practice to prevent the server from hanging indefinitely while waiting for client connections.
            // If we don't set a timeout, the server could potentially block forever on the accept() call if no clients attempt to connect.

            while (true) {
                // Continuously listen for client connections. singleThreaded.Client connections are accepted in an infinite loop.
                System.out.println("singleThreaded.Server is listening on port " + port + "...");

                Socket acceptedConnection = serverSocket.accept(); // Wait for a client to connect

                // socket.accept() method blocks the server until a client connects.
                // Once a client connects, it returns a Socket object representing the connection to the client.
                // Only after a client connects, the server prints "singleThreaded.Client connected!" to indicate a successful connection.
                System.out.println("Connected to a client: " + acceptedConnection.getRemoteSocketAddress()); // retrieves the address of the connected client.

                // PrintWriter to send data to the client. PrinterWriter is used to send data to the connected client.
                // acceptedConnection.getOutputStream() method retrieves the output stream of the socket,
                // which is then wrapped in a PrintWriter for convenient text output.
                // For example, to send a welcome message or any other data to the client.

                // true parameter enables auto-flushing: data is sent immediately without buffering.
                PrintWriter toClient = new PrintWriter(acceptedConnection.getOutputStream(), true);

                // BufferedReader to read data from the client.
                BufferedReader fromClient = new BufferedReader(new InputStreamReader(acceptedConnection.getInputStream()));

                toClient.println("Welcome to the server!"); // PrintWriter converts string to bytes and sends it over the network.

                //until it reads a line of text sent by the client.will it block on fromClient.readLine()?
                // Yes, the server will block on fromClient.readLine() until it receives a line of text from the client.
                //so will comment it while testing on jmeter as it may cause jmeter to hang if no data is sent.
//                String clientMessage = fromClient.readLine(); // Read a message from the client
//                System.out.println("Message from client: " + clientMessage);

                // Closing resources
                toClient.close();
                fromClient.close();
                acceptedConnection.close(); // Close the connection with the client
                System.out.println("Connection with client closed.");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void main(String[] args) {
        // Entry point for the application
        Server server = new Server();
        try {
            server.run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

/**
 * DETAILED COMMUNICATION NOTES
 * * ### 1. The Listening Phase (singleThreaded.Server Setup)
 * * **Socket Creation:** The server initializes a `ServerSocket`. This tells the OS: "Reserve port 8080 for me."
 * * **Passive Wait:** The server calls `accept()`. This is a **blocking call**, meaning the program pauses
 * until a client "knocks" on the door.
 *
 *
 *
 * ### 2. The Connection Phase (The Handshake)
 * * **singleThreaded.Client Initiation:** The client creates a `Socket` using the server's IP (localhost) and Port (8080).
 * * **Establishment:** Once the client connects, the `ServerSocket` "wakes up" and creates a specific
 * `Socket` object (`acceptedConnection`).
 * * **Virtual Circuit:** A dedicated two-way pipe is now established. The server goes back to its loop
 * to wait for others, while this specific socket handles the current conversation.
 *
 *
 *
 * ### 3. The Data Exchange Phase (Streams)
 * It is helpful to think of this as two separate one-way streets.
 *
 * * **singleThreaded.Client to singleThreaded.Server (Request):**
 * - The singleThreaded.Client uses `toSocket.println()`. This pushes text into its **Output Stream**.
 * - The singleThreaded.Server must call `fromClient.readLine()`. This pulls that text from its **Input Stream**.
 *
 * * **singleThreaded.Server to singleThreaded.Client (Response):**
 * - The singleThreaded.Server uses `toClient.println()`. This pushes a response into its **Output Stream**.
 * - The singleThreaded.Client calls `fromSocket.readLine()`. This pulls the response from its **Input Stream**.
 *
 *
 *
 * ### 4. The Termination Phase (Closing)
 * * **Flushing Data:** `PrintWriter(..., true)` ensures the last bit of data is pushed out immediately.
 * * **Resource Cleanup:** Both sides call `.close()`.
 * - Closing the **Streams** ensures no memory leaks.
 * - Closing the **Socket** tells the OS that the port is free to be used by someone else.
 *
 *
 * ### The "Pipe" Analogy
 * Imagine the connection as two transparent pipes between two rooms.
 * * If the singleThreaded.Client puts a ball (data) into Pipe A, it will sit at the end of the pipe in the singleThreaded.Server's room.
 * * The singleThreaded.Server won't know the ball is there until it physically reaches in and grabs it (`readLine`).
 * * If the singleThreaded.Server closes the door (`close`) before grabbing the ball, the data is lost.
 */

// Summary Table of the Communication Flow

//| Step | Entity          | Action                            | Code Component                 |
//| ----  | ----------    | ---------------------| ------------------------------ |
//| **1**| **singleThreaded.Server** | Starts listening           | `new ServerSocket(8080)`       |
//| **2**| **singleThreaded.Client** | Requests connection | `new Socket("localhost", 8080)`|
//| **3**| **singleThreaded.Server**| Accepts connection   | `serverSocket.accept()`        |
//| **4**| **singleThreaded.Client** | Sends message          | `toSocket.println("...")`      |
//| **5**| **singleThreaded.Server**| Reads message          | `fromClient.readLine()`        |
//| **6**| **singleThreaded.Server**| Sends response          | `toClient.println("...")`      |
//| **7**| **singleThreaded.Client** | Reads response          | `fromSocket.readLine()`        |
//| **8**| **Both**   | Hangs up                      | `socket.close()`               |