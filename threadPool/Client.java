package threadPool;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thread-Pool Client:
 * This class uses a fixed thread pool to manage multiple outgoing connections.
 * It is more efficient than creating manual threads because it reuses existing
 * threads to handle a large queue of connection tasks.
 */
public class Client {

    /**
     * getRunnable() encapsulates the networking logic for a single connection.
     * We return a Runnable so the ExecutorService can manage the execution.
     */
    public Runnable getRunnable() {
        return () -> {
            int port = 8010; // Must match the Server's listening port
            try {
                // Step 1: Resolve the server's IP address
                InetAddress address = InetAddress.getByName("localhost");

                // Step 2: Establish connection using try-with-resources.
                // This ensures the Socket and BufferedReader are closed automatically
                // even if an exception occurs during reading.
                try (Socket socket = new Socket(address, port);
                     PrintWriter toSocket = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader fromSocket = new BufferedReader(
                             new InputStreamReader(socket.getInputStream()))) {

                    // Step 3: Read the message sent by the server
                    // The server's worker thread pushes a line of text, which readLine() captures.
                    String response = fromSocket.readLine();

                    // Step 4: Display the response along with the worker thread's name
                    System.out.println("Thread [" + Thread.currentThread().getName() +
                            "] received: " + response);
                }
            } catch (Exception e) {
                // If the server is not running or port is closed, this catches the error
                System.err.println("Client Error: " + e.getMessage());
            }
        };
    }

    public static void main(String[] args) {
        Client client = new Client();

        // Configuration for the simulation
        int clientSimulatedLoad = 100; // Total number of connection requests to make
        int threadPoolSize = 10;       // Max number of parallel connections at any given time

        // Step 1: Initialize the Thread Pool
        // Instead of starting 100 physical threads, we start 10 workers to manage the load.
        ExecutorService executor = Executors.newFixedThreadPool(threadPoolSize);

        System.out.println("Simulating " + clientSimulatedLoad +
                " clients using a pool of " + threadPoolSize + " threads...");

        // Step 2: Submit connection tasks to the pool
        // The main thread "produces" 100 tasks and drops them into the executor's queue.
        for (int i = 0; i < clientSimulatedLoad; i++) {
            executor.execute(client.getRunnable());
        }

        // Step 3: Graceful Shutdown
        // shutdown() tells the executor to finish the 100 tasks in the queue,
        // but refuse any new tasks. The program will exit once the queue is empty.
        executor.shutdown();
    }
}

/**
 * ============================================================================
 * CLIENT-SIDE THREAD POOL SYSTEM FLOW
 * ============================================================================
 * The client operates using an "Executor Architecture" to simulate high load
 * without exhausting system resources.
 *
 * PHASE 1: INITIALIZATION (Staffing the Pool)
 * -------------------------------------------
 * - The main thread creates a 'FixedThreadPool' with 10 worker threads.
 * - These threads are created and placed in a 'Waiting' state, ready for tasks.
 *
 * PHASE 2: TASK SUBMISSION (The Queue)
 * ------------------------------------
 * - The 'for-loop' runs 100 times. Each 'executor.execute()' call wraps the
 * connection logic into a task and places it in an internal BlockingQueue.
 * - The main thread finishes this loop almost instantly because it doesn't
 * wait for the connections to actually happen.
 *
 * [Image of Java ExecutorService thread pool task queue architecture]
 *
 * PHASE 3: PARALLEL EXECUTION
 * ---------------------------
 * - The 10 worker threads see tasks in the queue.
 * - Each thread takes one task, connects to the server, and processes the I/O.
 * - If the Server's thread pool is also busy, the Client workers will wait (block)
 * at 'new Socket()' or 'readLine()' until the Server responds.
 *
 * PHASE 4: RECYCLING & THROUGHPUT
 * -------------------------------
 * - Once Worker-1 finishes reading the "Hello" message, it closes its socket.
 * - Instead of dying, Worker-1 goes back to the BlockingQueue to pick up
 * task #11, #12, and so on.
 * - This cycle continues until all 100 connection tasks are completed.
 *
 * [Image of thread pool worker thread lifecycle]
 *
 * PHASE 5: TERMINATION
 * --------------------
 * - After task #100 is finished, 'executor.shutdown()' ensures all workers
 * stop once the queue is empty.
 * - Resources are released, and the Client application closes.
 */