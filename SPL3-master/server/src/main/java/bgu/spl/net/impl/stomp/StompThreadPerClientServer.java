package bgu.spl.net.impl.stomp;

import bgu.spl.net.api.MessageEncoderDecoder;
import bgu.spl.net.api.MessagingProtocol;
import bgu.spl.net.impl.ConnectionsImpl;
import bgu.spl.net.srv.BlockingConnectionHandler;
import bgu.spl.net.srv.Server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class StompThreadPerClientServer<T> implements Server<T> {

    private final int port;
    private final Supplier<StompProtocolImpl> protocolFactory;
    private final Supplier<StompMessageEncoderDecoder> encoderDecoderFactory;
    private final ConnectionsImpl<T> connections; // Shared connections across clients
    private final AtomicInteger connectionIdCounter; // For generating unique connection IDs
    private ServerSocket serverSocket;

    public StompThreadPerClientServer(
            int port,
            Supplier<StompProtocolImpl> protocolFactory,
            Supplier<StompMessageEncoderDecoder> encoderDecoderFactory) {
        this.port = port;
        this.protocolFactory = protocolFactory;
        this.encoderDecoderFactory = encoderDecoderFactory;
        this.connections = new ConnectionsImpl<>();
        this.connectionIdCounter = new AtomicInteger(0);
    }

    @Override
    public void serve() {
        try (ServerSocket serverSock = new ServerSocket(port)) {
            System.out.println("Stomp Thread-Per-Client Server started on port " + port);

            this.serverSocket = serverSock;

            while (!Thread.currentThread().isInterrupted()) {
                Socket clientSock = serverSock.accept();
                int connectionId = connectionIdCounter.incrementAndGet();

                StompBlockingConnectionHandler<T> handler = new StompBlockingConnectionHandler<>(
                        clientSock,
                        encoderDecoderFactory.get(),
                        protocolFactory.get(),
                        connectionId,
                        connections
                );

                connections.addConnection(connectionId, handler);

                new Thread(handler).start(); // Start a new thread for this client
            }
        } catch (IOException e) {
            System.err.println("Error starting server: " + e.getMessage());
        } finally {
            closeServer();
        }
    }

    @Override
    public void close() throws IOException {
        closeServer();
    }

    private void closeServer() {
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
                System.out.println("Stomp Thread-Per-Client Server closed.");
            } catch (IOException e) {
                System.err.println("Error closing server: " + e.getMessage());
            }
        }
    }
}
