package bgu.spl.net.frames;

public class ConnectedFrame extends Frame {
    public ConnectedFrame() {
        super("CONNECTED");
        addHeader("version", "1.2");
    }
}