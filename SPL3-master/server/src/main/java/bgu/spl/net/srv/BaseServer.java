package bgu.spl.net.srv;

import bgu.spl.net.api.MessageEncoderDecoder;
import bgu.spl.net.api.MessagingProtocol;
import bgu.spl.net.impl.ConnectionsImpl;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public abstract class BaseServer<T> implements Server<T> {

    private final int port;
    private final Supplier<MessagingProtocol<T>> protocolFactory;
    private final Supplier<MessageEncoderDecoder<T>> encdecFactory;
    private ServerSocket sock;
    private final ConnectionsImpl<T> connections; // Shared Connections instance
    private final AtomicInteger connectionIdCounter; // For unique connection IDs

    public BaseServer(
            int port,
            Supplier<MessagingProtocol<T>> protocolFactory,
            Supplier<MessageEncoderDecoder<T>> encdecFactory) {

        this.port = port;
        this.protocolFactory = protocolFactory;
        this.encdecFactory = encdecFactory;
        this.sock = null;
        this.connections = new ConnectionsImpl<>(); // Initialize shared connections
        this.connectionIdCounter = new AtomicInteger(0); // Start connection IDs at 0
    }

    @Override
    public void serve() {
        try (ServerSocket serverSock = new ServerSocket(port)) {
            System.out.println("Server started");

            this.sock = serverSock; // Assign to field for proper shutdown

            while (!Thread.currentThread().isInterrupted()) {
                Socket clientSock = serverSock.accept();

                int connectionId = connectionIdCounter.incrementAndGet(); // Generate unique ID

                BlockingConnectionHandler<T> handler = new BlockingConnectionHandler<>(
                        clientSock,
                        encdecFactory.get(),
                        protocolFactory.get(),
                        connectionId,
                        connections // Pass shared Connections instance
                );

                // Add the connection to the connections map
                connections.addConnection(connectionId, handler);

                execute(handler); // Pass the handler to the execution model
            }
        } catch (IOException ex) {
            ex.printStackTrace();
        }

        System.out.println("server closed!!!");
    }

    @Override
    public void close() throws IOException {
        if (sock != null) {
            sock.close();
        }
    }

    protected abstract void execute(BlockingConnectionHandler<T> handler);
}
