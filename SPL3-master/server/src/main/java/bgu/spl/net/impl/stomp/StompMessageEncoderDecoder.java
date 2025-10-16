package bgu.spl.net.impl.stomp;

import bgu.spl.net.api.MessageEncoderDecoder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class StompMessageEncoderDecoder implements MessageEncoderDecoder<String> {
    private ArrayList<Byte> bytes = new ArrayList<>();

    @Override
    public String decodeNextByte(byte nextByte) {
        if (nextByte == '\0') { // End of frame
            byte[] byteArray = new byte[bytes.size()];
            for (int i = 0; i < bytes.size(); i++) {
                byteArray[i] = bytes.get(i);
            }
            bytes.clear();
            return new String(byteArray, StandardCharsets.UTF_8);
        } else {
            bytes.add(nextByte);
            return null; // Frame not complete
        }
    }

    @Override
    public byte[] encode(String message) {
        return message.getBytes(StandardCharsets.UTF_8);
    }
}