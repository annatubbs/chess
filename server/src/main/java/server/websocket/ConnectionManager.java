package server.websocket;

import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// connections (active gamePlay/Watch) { gameID: {username: session}}

public class ConnectionManager {
    // final: can edit, can't replace
    public final ConcurrentHashMap<Integer, HashMap<String, Session>> games = new ConcurrentHashMap<>();

    public void addPlayer(int gameID, String username, Session session) {
        if (games.containsKey(gameID)) {
            HashMap<String, Session> connections = games.get(gameID);
            connections.put(username, session);
            games.replace(gameID, connections);
        } else {
            games.put(gameID, new HashMap<>(Map.of(username, session)));
        }
    }

    public void removePlayer(int gameID, String username) {
        HashMap<String, Session> connections = games.get(gameID);
        connections.remove(username);
        games.replace(gameID, connections);
    }

    public void broadcastToOne(int gameID, Session targetSession, ServerMessage serverMessage) throws IOException {
        String msg = serverMessage.toString();
        Map<String, Session> connections = games.get(gameID);

        for (Session s : connections.values()) {
            if (s.isOpen()) {
                if (s.equals(targetSession)) {
                    s.getRemote().sendString(msg); // >WebSocketFacade.onMessage()
                }
            }
        }
    }

    public void broadcastToAll(int gameID, Session excludeSession, ServerMessage serverMessage) throws IOException {
        String msg = serverMessage.toString();
        Map<String, Session> connections = games.get(gameID);

        for (Session s : connections.values()) {
            if (s.isOpen()) {
                if (!s.equals(excludeSession)) {
                    s.getRemote().sendString(msg); // >WebSocketFacade.onMessage()
                }
            }
        }
    }

    public void broadcastErrorMsg(Session session, ServerMessage serverMessage) throws IOException {
        if (session.isOpen()) {
            session.getRemote().sendString(serverMessage.toString());
        }
    }
}
