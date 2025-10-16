package bgu.spl.net.frames;

public class MessageFrame extends Frame {
    public MessageFrame(String destination, String subscriptionId, String messageId, String bodyContent) {
        super("MESSAGE");
        addHeader("subscription", subscriptionId);
        addHeader("message-id", messageId);
        addHeader("destination", destination);
        setBody(bodyContent);
    }
}
