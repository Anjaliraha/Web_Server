package multiThreaded;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Multi-threaded Server:
 * This class demonstrates how to handle multiple clients concurrently.
 * In a single-threaded server, the server is "stuck" with one client until the connection closes.
 * Here, the main thread acts as a "manager" that delegates conversation to "worker" threads.
 */
public class Server {

    /**
     * getConsumer() defines the communication logic for a single client.
     * * WHY USE CONSUMER?
     * A Consumer<Socket> is a functional interface that represents an operation
     * that accepts a single input (the Socket) and returns no result. This is perfect
     * for networking because the thread just needs the Socket to start the conversation.
     * * WHY RETURN IT?
     * By returning a Consumer<Socket>, we can easily create multiple instances
     * of the same communication logic for different client connections. Each time a new client connects,
     * we can invoke this consumer with the specific Socket for that client.
     * * ALTERNATIVES:
     * Instead of a Consumer, we could create a separate class that 'implements Runnable'
     * or 'extends Thread'. We use Consumer here because it allows us to use Lambda
     * expressions, making the code more modern, readable, and concise.
     */
    public Consumer<Socket> getConsumer() {
        //Alternative way without lambda expression:
        // return new Consumer<Socket>() {
        //     @Override
        //     public void accept(Socket clientSocket) {
        //         // Communication logic here
        //     }
        // };

        // Lambda expression: clientSocket represents the specific connection returned by accept()
        return clientSocket -> {
            try {
                // Step 1: Initialize Streams
                // PrintWriter: To send data (Output) - autoFlush=true sends data immediately.
                PrintWriter toClient = new PrintWriter(clientSocket.getOutputStream(), true);

                // BufferedReader: To receive data (Input).
                // We wrap the InputStream in an InputStreamReader to convert bytes to characters.
                BufferedReader fromClient = new BufferedReader(new java.io.InputStreamReader(clientSocket.getInputStream()));

                // Step 2: The Handshake/Conversation
                // We send a greeting to the client immediately upon connection.
                toClient.println("Hello from the multi-threaded server!");

                // Step 3: Listen for the Client's message.
                // readLine() is a blocking call within THIS specific worker thread.
                // It waits until the client sends a line of text.
                // This does NOT block the main server thread or other client threads.
                // Once the client sends data, we read and print it to the console.but if no data is sent will it hang?
                // Yes, if the client does not send any data, this readLine() call will block indefinitely
                // within this specific worker thread. However, it will not affect the main server thread
                // or other client threads, which can continue to operate normally.

                //while testing with jmeter comment it as it may cause jmeter to hang if no data is sent.
                //so will comment it while testing on jmeter.
//                String message = fromClient.readLine();
//                System.out.println("Message received from client: " + message);

                // Step 4: Graceful Shutdown of the individual connection
                // It is vital to close the streams and socket to free up the OS port and memory.
                // Closing these in the worker thread ensures we don't leak resources for each client.
                toClient.close();
                fromClient.close();
                clientSocket.close();

            } catch (IOException e) {
                // If one client connection fails, we catch the error here so it doesn't
                // crash the entire server (the main thread). Each thread has its own stack.
                System.err.println("Error handling client: " + e.getMessage());
            }
        };
    }

    public static void main(String[] args) {
        int port = 8010; // The door number the server is watching
        Server server = new Server();

        try {
            // Step 1: Create the ServerSocket.
            // This is the "Primary Listener" that stays open for the duration of the server's life.
            ServerSocket serverSocket = new ServerSocket(port);

            // Step 2: Prevent the server from hanging forever if no one connects.
            serverSocket.setSoTimeout(100000);

            System.out.println("multiThreaded.Server is listening on port " + port + "...");

            // The Infinite Loop: This allows the server to stay alive to accept new clients
            // even after previous clients have disconnected.
            while (true) {

                // Step 3: The Blocking Call.
                // The main thread pauses here until a client initiates a connection.
                Socket socket = serverSocket.accept();

                // Once a connection is made, the main thread resumes execution.
                System.out.println("Connected to a client: " + socket.getRemoteSocketAddress());

                /*
                 * THE MULTI-THREADING STRATEGY:
                 * 1. Create a Thread: We create a new independent unit of execution.
                 * 2. The Runnable: The lambda () -> server.getConsumer().accept(socket)
                 * defines the 'task'. It tells the thread: "Take this specific socket and
                 * execute the consumer logic defined in getConsumer()."
                 * 3. .start(): This is the most important call. It tells the JVM/OS to
                 * actually allocate resources and run the thread in the background.
                 * * Why separate threads?
                 * If 5 clients connect, 5 worker threads are created. If Client #1 has a slow
                 * internet connection, it only slows down Thread #1. Threads #2 through #5
                 * continue to run at full speed.
                 */
                Thread clientHandler = new Thread(() -> server.getConsumer().accept(socket));

                // Step 4: Delegation.
                // By calling start(), the main thread "hands off" the client to the worker thread.
                clientHandler.start();

                /*
                 * THE RESULT:
                 * Because start() is asynchronous, the main thread DOES NOT wait for the
                 * worker thread to finish. It immediately loops back to serverSocket.accept().
                 * It is now ready for a NEW client in milliseconds.
                 */
            }
        } catch (IOException e) {
            // Handle issues with the ServerSocket (e.g., Port 8010 already in use by another app).
            System.err.println("Server Exception: " + e.getMessage());
        }
    }
}

/**
 * ============================================================================
 * COMPLETE SYSTEM FLOW
 * ============================================================================
 * The interaction follows a "Manager-Worker" pattern. The main threads manage
 * the lifecycle, while worker threads perform the actual network I/O.
 * *
 *
 * PHASE A: SERVER STARTUP
 * -----------------------
 * 1. The Server Main Thread initializes a ServerSocket on port 8010.
 * 2. It enters a 'while(true)' loop and blocks at 'serverSocket.accept()'.
 * 3. The server sits in a passive state, waiting for a TCP connection request.
 *
 * PHASE B: CLIENT SPAWNING
 * ------------------------
 * 1. The Client Main Thread starts and enters a loop to simulate 100 users.
 * 2. It calls 'getRunnable()' to retrieve the connection blueprint.
 * 3. 'thread.start()' is called, creating 100 active background client threads.
 * 4. The Client main thread finishes, while the background threads start connecting.
 *
 * PHASE C: THE CONNECTION HANDSHAKE
 * ---------------------------------
 * 1. A Client worker thread executes 'new Socket(address, port)'.
 * 2. The Server Main Thread receives this "knock" and 'accept()' returns a Socket.
 * 3. CRUCIAL STEP: The Server main thread wraps this socket in a new Thread
 * using 'getConsumer().accept(socket)' and calls '.start()'.
 * 4. The Server Main Thread instantly loops back to wait for the next "knock."
 *
 * PHASE D: DATA EXCHANGE
 * ----------------------
 * 1. SERVER WORKER: Sends greeting via 'toClient.println()'.
 * 2. CLIENT WORKER: Sends message via 'toSocket.println()'.
 * 3. Both threads use 'readLine()' to receive data (blocking their own threads only).
 * 4. Upon completion, both threads close their streams and terminate.
 * *
 */