package multiThreaded;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;

/**
 * Multi-threaded Client:
 * This class is designed to simulate multiple concurrent users connecting to the server.
 * By using threads, we can launch many connection requests simultaneously rather than
 * waiting for one to finish before starting the next.
 */
public class Client {

    /**
     * getRunnable() defines the logic that each "Client Thread" will execute.
     * We return a Runnable object, which is a functional interface representing
     * a task that can be executed by a thread.
     */
    public Runnable getRunnable() {
        return new Runnable() {
            @Override
            public void run() {
                int port = 8010; // The target port must match the Server's listening port
                try {
                    // Step 1: Resolve the server address (localhost refers to this same machine)
                    InetAddress address = InetAddress.getByName("localhost");

                    // Step 2: Establish a connection to the server.
                    // This creates a Client Socket and initiates the TCP handshake.
                    Socket socket = new Socket(address, port);

                    // Step 3: Setup communication streams.
                    // toSocket: used to send data to the server.
                    // fromSocket: used to read the server's response.
                    PrintWriter toSocket = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader fromSocket = new BufferedReader(new java.io.InputStreamReader(socket.getInputStream()));

                    // Step 4: Send a message to the server.
                    // We include the Thread name to see which simulated client is talking.
                    toSocket.println("Hello from multiThreaded.Client! Thread: " + Thread.currentThread().getName());

                    // Step 5: Receive and print the server's reply.
                    // readLine() blocks until the server sends a line of text back.
                    String response = fromSocket.readLine();
                    System.out.println("Response from socket is: " + response + " Thread: " + Thread.currentThread().getName());

                    // Step 6: Close resources to prevent memory leaks and free up the port.
                    toSocket.close();
                    fromSocket.close();
                    socket.close();

                } catch (Exception e) {
                    // If the server isn't running or the connection fails, print the error.
                    e.printStackTrace();
                }
            }
        };
    }

    public static void main(String[] args) {
        Client client = new Client();

        /**
         * SPOWNING (Simulating) 100 CLIENTS:
         * We use a loop to create 100 separate threads.
         * * Why we are doing this:
         * 1. To test if our multi-threaded server can handle high traffic.
         * 2. To observe how the OS schedules 100 different tasks simultaneously.
         * * Logic:
         * Each iteration of the loop creates a 'Thread' object and passes it our Runnable task.
         * .start() is called, which tells the JVM to create a new call stack and begin
         * execution of the run() method in the background.
         */
        for (int i = 0; i < 100; i++) {
            try {
                // Each 'thread' object represents a unique, independent client.
                Thread thread = new Thread(client.getRunnable());

                // .start() is asynchronous; the loop continues immediately to the next iteration.
                thread.start();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        // At this point, 100 threads are likely fighting for CPU time to talk to the server!
    }
}

//Theory behind Multi-threaded Client:
// In a real-world scenario, servers often have to handle multiple clients connecting at the same time.
// A multi-threaded client simulates this by creating multiple threads, each acting as a separate client.
// Each thread establishes its own connection to the server, sends a message, and waits for a response.
// This approach allows us to test the server's ability to handle concurrent connections and ensures that
// the server can manage multiple clients without blocking or crashing.
