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
import chess.ChessGame.TeamColor;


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
                case CONNECT:
                    joinGame(command.getAuthToken(), command.getGameID(), command.getUsername(),
                            command.getPlayerColor(), ctx.session);
                    break;
                case MAKE_MOVE:
                    move(command.getAuthToken(), command.getGameID(), command.getUsername(),
                            command.getPlayerColor(), "made a move", ctx.session);
                    break;
                case CHECK:
                    TeamColor attackedTeam = command.getPlayerColor();
                    move(command.getAuthToken(), command.getGameID(), command.getUsername(),
                            attackedTeam.opposite(), "made a move, " + attackedTeam + " in check", ctx.session);
                    break;
                case CHECKMATE:
                    TeamColor losingTeam = command.getPlayerColor();
                    move(command.getAuthToken(), command.getGameID(), command.getUsername(),
                            losingTeam.opposite(), "put " + losingTeam + " in checkmate", ctx.session);
                    endGame(command.getAuthToken(), command.getGameID(), command.getUsername(), losingTeam);
                    break;
                case LEAVE:
                    leave(command.getAuthToken(), command.getGameID(), command.getUsername(), ctx.session);
                    break;
                case RESIGN:
                    resign(command.getAuthToken(), command.getGameID(), command.getUsername(),
                            command.getPlayerColor(), ctx.session);
                    endGame(command.getAuthToken(), command.getGameID(), command.getUsername(),
                            command.getPlayerColor());
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }

    public void joinGame(String authToken, int gameID, String username, TeamColor playerColor,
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

    public void move(String authToken, int gameID, String username, TeamColor playerColor, String action,
                     Session session) throws Exception {
        String moveMessage = playerColor.toString() + ", " + username + " " + action + ".";
        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, moveMessage));

        String playerTurnMessage = playerColor.opposite().toString() + " move";
        games.broadcast(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME,
                playerTurnMessage));
    }

    public void resign(String authToken, int gameID, String username, TeamColor resigningTeam,
                       Session session) throws Exception {
        games.removePlayer(gameID, username);
        String message = resigningTeam.toString() + ", " + username + " resigned.";
        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message));
    }

    public void leave(String authToken, int gameID, String username, Session session) throws Exception {
        games.removePlayer(gameID, username);
        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                username + " left the game. "));
    }

    public void endGame(String authToken, int gameID, String username, TeamColor losingTeam) throws Exception {
        String message = losingTeam.opposite().toString() + " wins!";
        games.broadcast(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                message));
    }

}
