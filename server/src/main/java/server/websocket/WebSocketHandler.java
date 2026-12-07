package server.websocket;

import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataobject.GameData;
import dataobject.GameData.WinningTeam;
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
    private DataAccess dataAccess;

    public WebSocketHandler(DataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) throws Exception {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        try {
            switch (command.getCommandType()) {
                case CONNECT:
                    joinGame(command.getAuthToken(), command.getGameID(), ctx.session);
                    break;
                case MAKE_MOVE:
                    makeMove(command.getAuthToken(), command.getGameID(), ctx.session);
                    break;
                case CHECK:
//                    messageAllClients(command.getAuthToken(), command.getGameID(), attackedTeam, " in check.");
//                    turn(command.getAuthToken(), command.getGameID(), attackedTeam.opposite());
                    break;
                case CHECKMATE:
//                    messageAllClients(command.getAuthToken(), command.getGameID(), losingTeam, " in checkmate.");
//                    endGame(command.getAuthToken(), command.getGameID(), losingTeam);
                    break;
                case STALEMATE:
                    messageAllClients(command.getAuthToken(), command.getGameID(),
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
                    endGame(command.getAuthToken(), command.getGameID());
                    break;
            }
        } catch (Exception e) {
            games.broadcastToAll(command.getGameID(), ctx.session,
                    new ServerMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage()));
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }

    public void joinGame(String authToken, int gameID, Session session) throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        games.addPlayer(gameID, username, session);

        // make notification:
        TeamColor playerColor = getCurrPlayerColor(username, gameID);
        String message = username + " joined as ";
        if (playerColor == null) {
            message += "observer";
        } else {
            message += playerColor.toString();
        }
        message += ".";

        games.broadcastToAll(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message)); // problem here!!!
        ChessGame game = dataAccess.getGameDataAccess().getGame(gameID);
        games.broadcastToOne(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, game));
    }

    private void makeMove(String authToken, int gameID, Session session)
            throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        String message = username + " made a move.";
        games.broadcastToAll(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message));

        ChessGame game = dataAccess.getGameDataAccess().getGame(gameID);
        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME,
                game));
    }

    public void remove(String authToken, int gameID) throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        games.removePlayer(gameID, username);
    }

    public void messageOtherClients(String authToken, int gameID, String action, Session session)
            throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        String message = username + action;
        games.broadcastToAll(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, message));
    }

    public void messageAllClients(String authToken, int gameID, String action)
            throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        TeamColor playerColor = getCurrPlayerColor(username, gameID);

        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                playerColor.toString() + action));
    }

    public void endGame(String authToken, int gameID) throws Exception {
        WinningTeam winningTeam = getWinner(gameID);

        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                winningTeam.toString() + " wins!"));
    }

    private TeamColor getCurrPlayerColor(String username, int gameID) throws Exception {
        GameData gameData = dataAccess.getGameDataAccess().getGameData(gameID);

        if (gameData.getWhiteUsername().equals(username)) {
            return TeamColor.WHITE;
        } else if (gameData.getBlackUsername().equals(username)) {
            return TeamColor.BLACK;
        } else {
            return null;
        }
    }

    private WinningTeam getWinner(int gameID) throws Exception {
        GameData gameData = dataAccess.getGameDataAccess().getGameData(gameID);
        return gameData.getWinner();
    }
}
