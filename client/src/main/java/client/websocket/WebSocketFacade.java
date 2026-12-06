package client.websocket;

import chess.ChessGame;
import client.ResponseException;
import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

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

    public void joinGame(String authToken, int gameID, String username, ChessGame.TeamColor playerColor) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID,
                username, playerColor));
    }

    public void madeMove(String authToken, int gameID, String username, ChessGame.TeamColor playerColor) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.MAKE_MOVE, authToken, gameID,
                username, playerColor));
    }

    public void inCheck(String authToken, int gameID, String username, ChessGame.TeamColor attackedTeam) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.CHECK, authToken, gameID, username,
                attackedTeam));
    }

    public void inCheckMate(String authToken, int gameID, String username, ChessGame.TeamColor losingTeam) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.CHECKMATE, authToken, gameID, username,
                losingTeam));

    }

    public void stalemate(String authToken, int gameID, String username, ChessGame.TeamColor playerColor) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.STALEMATE, authToken, gameID, username,
                playerColor));
    }

    public void pause(String authToken, int gameID, String username) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.PAUSE, authToken, gameID, username));
    }

    public void leave(String authToken, int gameID, String username) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID, username));

    }

    public void resign(String authToken, int gameID, String username, ChessGame.TeamColor resignTeam) {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID, username, resignTeam));
    }

    private void sendCommand(UserGameCommand command) {
        try {
            this.session.getBasicRemote().sendText(new Gson().toJson(command)); // >WebSocketHandler.handleMessage()
        } catch (Exception e) {
            throw new ResponseException(e.getMessage(), 500);
        }
    }
}
