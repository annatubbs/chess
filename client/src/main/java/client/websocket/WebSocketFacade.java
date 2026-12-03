package client.websocket;

import chess.ChessGame;
import client.ResponseException;
import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;

public class WebSocketFacade extends Endpoint {
    Session session;

    public WebSocketFacade(String serverURL, NotificationHandler notificationHandler) {
        try {
            serverURL = serverURL.replace("http", "ws");
            URI socketURI = new URI(serverURL + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            // set message handler
            this.session.addMessageHandler(new MessageHandler.Whole<String>() {
                @Override
                public void onMessage(String message) {
                    ServerMessage notification = new Gson().fromJson(message, ServerMessage.class);
                    notificationHandler.notify(notification);
                }
            });
        } catch (Exception e) {
            throw new ResponseException("Error: " + e.getMessage(), 500);
        }
    }

    // Endpoint requires this method
    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }

    public void joinGame(String authToken, int gameID, String username, ChessGame.TeamColor playerColor)
            throws ResponseException {
        try {
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID,
                    username, playerColor);
            this.session.getBasicRemote().sendText(new Gson().toJson(command)); // >WebSocketHandler.handleMessage()
        } catch (Exception e) {
            throw new ResponseException(e.getMessage(), 500);
        }
    }

    public void resign(String authToken, int gameID, String username, ChessGame.TeamColor resignTeam) {
        try {
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID,
                    username, resignTeam);
            this.session.getBasicRemote().sendText(new Gson().toJson(command)); // >WebSocketHandler.handleMessage()
        } catch (Exception e) {
            throw new ResponseException(e.getMessage(), 500);
        }
    }


}
