package threadPool;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thread-Pool Server:
 * Uses a fixed number of worker threads to handle incoming client connections.
 * This prevents the server from crashing due to "Thread Exhaustion" when thousands
 * of clients connect at once.
 */
public class Server {

    // The ExecutorService manages a pool of threads and a task queue.
    private final ExecutorService executorService;

    public Server(int poolSize) {
        // Step 1: Initialize a Fixed Thread Pool.
        // If poolSize is 10, exactly 10 threads will be created and kept alive.
        this.executorService = Executors.newFixedThreadPool(poolSize);
    }

    /**
     * Logic to handle an individual client.
     * This runs inside one of the worker threads from the pool.
     */
    public void getClientHandler(Socket clientSocket) {
        // try-with-resources: Automatically closes the PrintWriter and Socket
        // output stream when the block is finished.
        try(PrintWriter toClient = new PrintWriter(clientSocket.getOutputStream(), true);) {

            // Send a message to the client including their remote IP address.
            toClient.println("Hello from the thread-pool server! "+ clientSocket.getRemoteSocketAddress());

            // Note: The socket stays open only as long as this method runs.
            // Once the 'try' block ends, the connection is closed.
        } catch (Exception e) {
            // If communication fails, we wrap the error and throw it.
            throw new RuntimeException(e);
        }
    }


    public static void main(String[] args) {
        int port = 8010;   // The port the server listens on
        int poolSize = 10; // Only 10 clients can be processed simultaneously
        Server server = new Server(poolSize);

        try {
            // Step 2: Create the ServerSocket.
            ServerSocket serverSocket = new ServerSocket(port);

            // Step 3: Set a 70-second idle timeout for the ServerSocket.
            serverSocket.setSoTimeout(70000);

            System.out.println("threadPool.Server is listening on port " + port + "...");

            // The Infinite Loop: Keep accepting connections.
            while (true) {
                // Step 4: The main thread pauses here until a client connects.
                Socket socket = serverSocket.accept();

                /*
                 * THE THREAD POOL LOGIC:
                 * Instead of 'new Thread().start()', we submit a task to the pool.
                 * - If a thread is free, it picks up this task immediately.
                 * - If all 10 threads are busy, the task sits in an internal
                 * linked queue until a thread becomes available.
                 */
                server.executorService.execute(() -> server.getClientHandler(socket));
            }
        } catch (RuntimeException | IOException e) {
            // Catches timeout exceptions or port-binding errors.
            throw new RuntimeException(e);
        } finally {
            // Step 5: Graceful Shutdown.
            // When the server stops, we tell the thread pool to finish current tasks
            // but not accept any new ones.
            server.executorService.shutdown();
        }
    }
}


/**
 * ============================================================================
 * SYSTEM FLOW: PRODUCER-CONSUMER MODEL
 * ============================================================================
 * The server operates on a Producer-Consumer relationship where the Main Thread
 * "produces" connection tasks and the ExecutorService "consumes" them.
 *
 * PHASE 1: PREPARATION (The "Staffing")
 * ------------------------------------
 * - The server initializes and allocates exactly 10 worker threads in the background.
 * - These threads stay idle, waiting for tasks to be assigned.
 * - The Main Thread opens port 8010 and enters the accept() state (blocking).
 *
 * PHASE 2: CONNECTION (The "Arrival")
 * -----------------------------------
 * - A client initiates a connection.
 * - The Main Thread wakes up and receives the Socket object.
 * - Instead of processing the client itself, the Main Thread wraps the socket
 * in a Lambda task and hands it over to the ExecutorService.
 *
 *
 *
 * PHASE 3: QUEUEING VS EXECUTION
 * ------------------------------
 * - IF A WORKER IS FREE: One of the 10 threads immediately picks up the task
 * and executes the getClientHandler(socket) logic.
 * - IF ALL WORKERS ARE BUSY: The task is placed into an internal Waiting Queue
 * (FIFO - First In, First Out).
 * - As soon as any worker completes a previous task, it automatically polls
 * the queue and picks up the next waiting client.
 *
 * PHASE 4: DATA EXCHANGE
 * ----------------------
 * - The assigned worker thread sends the "Hello..." string through the PrintWriter.
 * - Because of the 'try-with-resources' block, the output stream is flushed
 * and closed immediately after the message is sent, signaling the end of
 * communication to the client.
 *
 * PHASE 5: RECYCLING (The "Reuse")
 * --------------------------------
 * - After getClientHandler finishes, the worker thread does NOT die.
 * - It returns to the pool in a "Waiting" state, ready to handle a new client.
 * - This reuse mechanism saves the heavy performance overhead of repeatedly
 * creating and destroying threads.
 *
 *
 */