package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.GameState;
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

import java.io.IOException;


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
                    attacked(command.getAuthToken(), command.getGameID(), " in check.");
                    break;
                case CHECKMATE:
                    attacked(command.getAuthToken(), command.getGameID(), " in checkmate.");
//                    endGame(command.getAuthToken(), command.getGameID(), losingTeam);
                    break;
                case STALEMATE:
//                    messageAllClients(command.getAuthToken(), command.getGameID(),
//                            " in stalemate. Draw game.");
                    break;
                case PAUSE:
                    messageOtherClients(command.getAuthToken(), command.getGameID(), " left gameplay for now.",
                            ctx.session);
                    remove(command.getAuthToken(), command.getGameID());
                    break;
                case LEAVE:
                    messageAllClients(command.getAuthToken(), command.getGameID(), " left the game.");
                    remove(command.getAuthToken(), command.getGameID());
                    break;
                case RESIGN:
                    messageAllClients(command.getAuthToken(), command.getGameID(), " resigned.");
                    endGame(command.getAuthToken(), command.getGameID());
                    break;
                case ERROR:
                    errorMessage(command.getMessage(), ctx.session);
                    break;
            }
        } catch (Exception e) {
            games.broadcastErrorMsg(ctx.session,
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

        games.broadcastToAll(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                message));
        ChessGame game = dataAccess.getGameDataAccess().getGame(gameID);
        games.broadcastToOne(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, game));
    }

    private void makeMove(String authToken, int gameID, Session session)
            throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        ChessGame game = dataAccess.getGameDataAccess().getGame(gameID);
        GameState gameState = game.getGameState();
        ChessMove lastMove = game.getLastMove();

        String message = username + " moved: ";
        if (lastMove == null) {
            throw new RuntimeException("Error: game move history empty when move was just made");
        } else {
            message += lastMove + ". ";
        }

        if (gameState == GameState.CONTINUING || gameState == GameState.WHITE_IN_CHECK ||
                gameState == GameState.BLACK_IN_CHECK) {
            message += getCurrPlayerColor(username, gameID).opposite() + " move.";
        }
        games.broadcastToAll(gameID, session, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                message));
        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME,
                game));
    }

    public void attacked(String authToken, int gameID, String action)
            throws Exception {
        GameData gameData = dataAccess.getGameDataAccess().getGameData(gameID);
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        TeamColor playerColor = getCurrPlayerColor(username, gameID);

        String attackedUsername;
        if (playerColor == TeamColor.WHITE) {
            attackedUsername = gameData.getBlackUsername();
        } else { // current player on black team
            attackedUsername = gameData.getWhiteUsername();
        }
        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                attackedUsername + action));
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

        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                username + action));
    }

    public void endGame(String authToken, int gameID) throws Exception {
        WinningTeam winningTeam = getWinner(gameID);

        games.broadcastToAll(gameID, null, new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                winningTeam.toString() + " wins!"));
    }

    public void errorMessage(String errorMessage, Session session) throws IOException {
        games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR, errorMessage));
    }

    // Private Methods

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
