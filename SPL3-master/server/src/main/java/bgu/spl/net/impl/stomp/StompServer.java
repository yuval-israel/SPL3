package bgu.spl.net.impl.stomp;

import bgu.spl.net.api.MessageEncoderDecoder;
import bgu.spl.net.api.MessagingProtocol;

public class StompServer {

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: StompServer <port> <server type>");
            System.err.println("<server type>: tpc | reactor");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            System.err.println("Error: Port must be a valid integer.");
            return;
        }

        String serverType = args[1].toLowerCase();

        switch (serverType) {
            case "tpc":
                new StompThreadPerClientServer(
                        port,
                        () -> new StompProtocolImpl(),           // Correct factory for protocol
                        () -> new StompMessageEncoderDecoder()  // Correct factory for encoder/decoder
                ).serve();
                break;

            case "reactor":
                new StompReactorServer<>(
                        Runtime.getRuntime().availableProcessors(),
                        port,
                        () -> new StompProtocolImpl(),           // Correct factory for protocol
                        () -> new StompMessageEncoderDecoder()  // Correct factory for encoder/decoder
                ).serve();
                break;

            default:
                System.err.println("Error: Invalid server type. Use 'tpc' or 'reactor'.");
        }
    }
}
