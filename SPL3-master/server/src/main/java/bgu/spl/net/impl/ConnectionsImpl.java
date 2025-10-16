package bgu.spl.net.impl;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import bgu.spl.net.srv.ConnectionHandler;
import bgu.spl.net.srv.Connections;

public class ConnectionsImpl<T> implements Connections<T> {
    private ConcurrentHashMap<Integer, ConnectionHandler<T>> activeConnections;
    private ConcurrentHashMap<String, CopyOnWriteArrayList<Integer>> topicSubscribers;
    public ConcurrentHashMap<String, Integer> UsernameToConnectionId; // Username to Connection ID
    private ConcurrentHashMap<String, CopyOnWriteArrayList<SubscriptionEntry>> channelSubscriptions;


    public ConnectionsImpl() {
        activeConnections = new ConcurrentHashMap<>();
        topicSubscribers = new ConcurrentHashMap<>();
        UsernameToConnectionId = new ConcurrentHashMap<>();
        channelSubscriptions = new ConcurrentHashMap<>();
    }

    @Override
    public boolean send(int connectionId, T msg) {
        ConnectionHandler<T> handler = activeConnections.get(connectionId);
        if (handler != null) {
            handler.send(msg);
            return true;
        }
        return false;
    }

    @Override
    public void send(String channel, T msg) {
        CopyOnWriteArrayList<Integer> subscribers = topicSubscribers.get(channel);
        if (subscribers != null) {
            for (Integer connectionId : subscribers) {
                send(connectionId, msg);
            }
        }
    }

    @Override
    public void disconnect(int connectionId) {
        activeConnections.remove(connectionId);

        for (CopyOnWriteArrayList<Integer> subscribers : topicSubscribers.values()) {
            if(subscribers.contains(connectionId))
                subscribers.remove(Integer.valueOf(connectionId));
        }
    }

    public void addConnection(int connectionId, ConnectionHandler<T> handler) {
        activeConnections.put(connectionId, handler);
    }

    public void subscribe(String channel, int connectionId, String subId) {
        String cleanChannel = channel.startsWith("/") ? channel.substring(1) : channel;

        channelSubscriptions.computeIfAbsent(cleanChannel, k -> new CopyOnWriteArrayList<>()).add(new SubscriptionEntry(connectionId, subId));
        
        topicSubscribers.computeIfAbsent(channel, k -> new CopyOnWriteArrayList<>()).add(connectionId);
    }


    public boolean unsubscribe(String subId, int connectionId) {
        String foundChannel = null;
        SubscriptionEntry foundEntry = null;

        for (String chan : channelSubscriptions.keySet()) {
            for (SubscriptionEntry entry : channelSubscriptions.get(chan)) {
                if (entry.getConnectionId() == connectionId 
                    && entry.getSubscriptionId().equals(subId)) {
                    
                    foundChannel = chan;
                    foundEntry = entry;
                }
            }
        }

    if(foundChannel==null ||foundEntry==null)
        return false;
    CopyOnWriteArrayList<SubscriptionEntry> subEntries = channelSubscriptions.get(foundChannel);
    subEntries.remove(foundEntry); 
    CopyOnWriteArrayList<Integer> subscribers = topicSubscribers.get( foundChannel);
    if (subscribers != null) {
        subscribers.remove(Integer.valueOf(connectionId));
    }
    return true;
    }

    public Integer getConnectionId(String username) {
        return UsernameToConnectionId.get(username);
    }

    public void logout(String username) {
        UsernameToConnectionId.remove(username);
    }

    public SubscriptionEntry findSubscriptionEntry(String channel, int connectionId) {
        String cleanChannel = channel.startsWith("/") ? channel.substring(1) : channel;
        List<SubscriptionEntry> list = channelSubscriptions.get(cleanChannel);
        if (list == null) return null;

        for (SubscriptionEntry entry : list) {
            if (entry.getConnectionId() == connectionId) {
                return entry;
            }
        }
        return null;
    }


    public static class SubscriptionEntry {

        private final int connectionId;  
        private final String subscriptionId;  
    
        /**
         * Constructor
         *
         * @param connectionId the connection ID associated with this subscription
         * @param subscriptionId the subscription ID provided by the client (from the SUBSCRIBE frame)
         */
        public SubscriptionEntry(int connectionId, String subscriptionId) {
            this.connectionId = connectionId;
            this.subscriptionId = subscriptionId;
        }

        public int getConnectionId() {
            return connectionId;
        }
    

        public String getSubscriptionId() {
            return subscriptionId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SubscriptionEntry)) return false;
            SubscriptionEntry other = (SubscriptionEntry) o;
            return this.connectionId == other.connectionId
                    && this.subscriptionId.equals(other.subscriptionId);
        }
    
        @Override
        public int hashCode() {
            int result = Integer.hashCode(connectionId);
            result = 31 * result + subscriptionId.hashCode();
            return result;
        }
    

        @Override
        public String toString() {
            return "SubscriptionEntry{" +
                   "connectionId=" + connectionId +
                   ", subscriptionId='" + subscriptionId + '\'' +
                   '}';
        }
    }
    
}
