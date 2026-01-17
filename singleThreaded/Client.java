package singleThreaded;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.net.UnknownHostException;

public class Client {

    public void run() throws UnknownHostException, IOException {
        int port = 8010;
        InetAddress address = InetAddress.getByName("localhost");
        Socket socket = new Socket(address, port);
        PrintWriter toSocket = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader fromSocket = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        toSocket.println("Hello from singleThreaded.Client!");
        String response = fromSocket.readLine();
        System.out.println("Response from socket is: " + response);
        toSocket.close();
        fromSocket.close();
        socket.close();

    }

    public static void main(String[] args) {
        Client client = new Client();
        try {
            client.run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

/**
 *
 * Time,   singleThreaded.Client Activity,    Direction,                      singleThreaded.Server Activity
 * T1      Starts new Socket()                                  ⟶                             serverSocket.accept() (Waiting...)
 * T2      toSocket.println(...)                                  ⟶                              fromClient.readLine() (Receiving)
 * T3      fromSocket.readLine() (Waiting)          ⟵                               toClient.println(...) (Sending)
 * T4      socket.close()                                            ×                                acceptedConnection.close()
 */