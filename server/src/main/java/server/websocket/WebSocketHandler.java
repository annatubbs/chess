package server.websocket;

import chess.ChessGame;
import com.google.gson.Gson;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsCloseHandler;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsMessageHandler;
import io.javalin.websocket.WsMessageContext;
import org.eclipse.jetty.websocket.api.Session;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;


public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager games = new ConnectionManager();

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        try {
            UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
            switch (command.getCommandType()) {
                case CONNECT -> joinGame(command.getAuthToken(), command.getGameID(), command.getUsername(),
                        command.getPlayerColor(), ctx.session);
//                case MAKE_MOVE -> exit(action.visitorName(), ctx.session);
                case LEAVE -> leave(command.getAuthToken(), command.getGameID(), command.getUsername(), ctx.session);
                case RESIGN -> resign(command.getAuthToken(), command.getGameID(), command.getUsername(),
                        command.getPlayerColor(), ctx.session);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }

    public void joinGame(String authToken, int gameID, String username, ChessGame.TeamColor playerColor,
                         Session session) throws Exception {
        games.addPlayer(gameID, username, session);

        // make notification:
        String message = username + " joined as ";
        if (playerColor == null) {
            message += "observer";
        } else {
            message += playerColor.toString();
        }
        message += ".";

        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message));
    }

    public void resign(String authToken, int gameID, String username, ChessGame.TeamColor resigningTeam,
                       Session session) throws Exception {
        games.removePlayer(gameID, username, session);
        String message = username + " resigned. " + resigningTeam.opposite().toString() + " wins!";
        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message));
    }

    public void leave(String authToken, int gameID, String username, Session session) throws Exception {
        games.removePlayer(gameID, username, session);
        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                username + " left the game. "));
    }

}
