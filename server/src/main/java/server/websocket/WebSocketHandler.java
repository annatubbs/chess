package server.websocket;

import com.google.gson.Gson;
import dataaccess.AuthDataAccess;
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
    private AuthDataAccess authDataAccess;

    public WebSocketHandler(AuthDataAccess authDataAccess) {
        this.authDataAccess = authDataAccess;
    }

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
                    joinGame(command.getAuthToken(), command.getGameID(), command.getPlayerColor(), ctx.session);
                    break;
                case MAKE_MOVE:
                    messageOtherClients(command.getAuthToken(), command.getGameID()," moved.", ctx.session);
                    turn(command.getAuthToken(), command.getGameID(), command.getPlayerColor());
                    break;
                case CHECK:
                    TeamColor attackedTeam = command.getPlayerColor();
                    messageAllClients(command.getAuthToken(), command.getGameID(), attackedTeam, " in check.");
                    turn(command.getAuthToken(), command.getGameID(), attackedTeam.opposite());
                    break;
                case CHECKMATE:
                    TeamColor losingTeam = command.getPlayerColor();
                    messageAllClients(command.getAuthToken(), command.getGameID(), losingTeam, " in checkmate.");
                    endGame(command.getAuthToken(), command.getGameID(), losingTeam);
                    break;
                case STALEMATE:
                    messageAllClients(command.getAuthToken(), command.getGameID(), command.getPlayerColor(),
                            " in stalemate. Draw game.");
                    break;
                case PAUSE:
                    messageOtherClients(command.getAuthToken(), command.getGameID(), " left gameplay for now.",
                                        ctx.session);
                    remove(command.getAuthToken(), command.getGameID());
                    break;
                case LEAVE:
                    messageOtherClients(command.getAuthToken(), command.getGameID(), " left the game.",
                            ctx.session);
                    remove(command.getAuthToken(), command.getGameID());
                    break;
                case RESIGN:
                    messageOtherClients(command.getAuthToken(), command.getGameID(), " resigned.", ctx.session);
                    endGame(command.getAuthToken(), command.getGameID(), command.getPlayerColor());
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

    public void joinGame(String authToken, int gameID, TeamColor playerColor,
                         Session session) throws Exception {
        String username = authDataAccess.getAuth(authToken).getUsername();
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

    public void remove(String authToken, int gameID) throws Exception {
        String username = authDataAccess.getAuth(authToken).getUsername();
        games.removePlayer(gameID, username);
    }

    public void messageOtherClients(String authToken, int gameID, String action, Session session)
            throws Exception {
        String username = authDataAccess.getAuth(authToken).getUsername();
        String message = username + action;
        games.broadcast(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message));
    }

    public void messageAllClients(String authToken, int gameID, TeamColor playerColor, String action)
            throws Exception {
        games.broadcast(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                playerColor.toString() + action));
    }

    public void turn(String authToken, int gameID, TeamColor playerColor) throws Exception {
        games.broadcast(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME,
                playerColor.opposite().toString() + " move."));
    }

    public void endGame(String authToken, int gameID, TeamColor losingTeam) throws Exception {
        games.broadcast(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                losingTeam.opposite().toString() + " wins!"));
    }

}
