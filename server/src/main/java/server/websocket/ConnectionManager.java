package server.websocket;

import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// connections (active gamePlay/Watch) { gameID: {usename: }}

public class ConnectionManager {
    // final: can edit, can't replace
    public final ConcurrentHashMap<Integer, Map<String, Session>> games = new ConcurrentHashMap<>();

    public void addPlayer(int gameID, String username, Session session) {
        if (games.containsKey(gameID)) {
            Map<String, Session> connections = games.get(gameID);
            connections.put(username, session);
            games.replace(gameID, connections);
        } else {
            games.put(gameID, Map.of(username, session));
        }
//        games.computeIfAbsent(gameID, key -> new HashMap<>()).put(username, session);
    }

    public void broadcast(int gameID, Session excludeSession, ServerMessage serverMessage) throws IOException {
        String msg = serverMessage.toString();
        Map<String, Session> connections = games.get(gameID);

        for (Session s : connections.values()) {
            if (s.isOpen()) {
                if (s.equals(excludeSession)) { //******************CHANGE THIS
                    s.getRemote().sendString(msg); // >WebSocketFacade.onMessage()
                }
            }
        }
    }
}
