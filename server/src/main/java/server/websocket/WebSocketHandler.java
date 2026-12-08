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
import requestandresultobjects.EndGameRequest;
import requestandresultobjects.MakeMoveRequest;
import requestandresultobjects.PlayerGameRequest;
import server.Server;
import services.Service;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
import chess.ChessGame.TeamColor;

import java.io.IOException;


public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager games = new ConnectionManager();
    private DataAccess dataAccess;
    private Service service;

    public WebSocketHandler(DataAccess dataAccess, Service service) {
        this.dataAccess = dataAccess;
        this.service = service;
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
                    makeMove(command.getAuthToken(), command.getGameID(), command.getMove(), ctx.session);
                    break;
                case CHECK:
                    attacked(command.getAuthToken(), command.getGameID(), " in check.");
                    break;
                case CHECKMATE:
                    attacked(command.getAuthToken(), command.getGameID(), " in checkmate. Game over.");
//                    endGame(command.getAuthToken(), command.getGameID());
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
                    leave(command.getAuthToken(), command.getGameID());
                    break;
                case RESIGN:
                    resign(command.getAuthToken(), command.getGameID(), ctx.session);
//                    messageAllClients(command.getAuthToken(), command.getGameID(), " resigned. Draw game.");
//                    endGame(command.getAuthToken(), command.getGameID());
                    break;
                case ERROR:
                    errorMessage(command.getMessage(), ctx.session);
                    break;
            }
        } catch (Exception e) {
            games.broadcastErrorMsg(ctx.session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Error: Server error."));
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

    private void makeMove(String authToken, int gameID, ChessMove move, Session session)
            throws Exception {
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        TeamColor playerColor = getCurrPlayerColor(username, gameID);
        ChessGame game = dataAccess.getGameDataAccess().getGame(gameID);
        GameData gameData = dataAccess.getGameDataAccess().getGameData(gameID);

        // for the autograder vv //////////////////////////////////////////////////////////////////////////////////////
        if (move != null && !game.isValidPieceMove(move)) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Invalid move."));
            return;
        } else if (playerColor == null) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Observers cannot make moves."));
            return;
        } else if (playerColor != game.getTeamTurn()) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "It is not your turn."));
            return;
        } else if (move != null && playerColor != game.getBoard().getPiece(move.getStartPosition()).getTeamColor()) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Please move your team's piece."));
            return;
        } else if (game.isInCheckmate(TeamColor.WHITE) || game.isInCheckmate(TeamColor.BLACK) ||
                game.isInStalemate(TeamColor.WHITE) || game.isInStalemate((TeamColor.BLACK)) ||
                gameData.getWinner() != null) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Game is over."));
            return;
        }

        GameState gameState = game.getGameState();
        if (move != null) {
            game = service.getGameService().makeMove(new MakeMoveRequest(authToken,
                    new MakeMoveRequest.MakeMoveHelperInfo(gameID, move)));

            game.setGameState();
            gameState = game.getGameState();
            if (gameState == GameState.WHITE_IN_CHECK || gameState == GameState.BLACK_IN_CHECK) {
                attacked(authToken, gameID, " is in check.");
            } else if (gameState == GameState.WHITE_IN_CHECKMATE || gameState == GameState.BLACK_IN_CHECKMATE) {
                attacked(authToken, gameID, " is in checkmate. Game over.");
            } else if (gameState == GameState.STALEMATE) {
                endGame(authToken, gameID);
            }
        }

        // for the autograder ^^ //////////////////////////////////////////////////////////////////////////////////////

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

    // autogader functon:
    private void resign(String authToken, int gameID, Session session) throws Exception {
        GameData gameData = dataAccess.getGameDataAccess().getGameData(gameID);
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        TeamColor playerColor = getCurrPlayerColor(username, gameID);

        if (playerColor == null) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Observers cannot resign."));
            return;
        } else if (gameData.getWinner() != null) {
            games.broadcastErrorMsg(session, new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                    "Game is over."));
            return;
        }

        service.getGameService().leaveGame(new PlayerGameRequest(authToken,
                new PlayerGameRequest.PlayerGameHelperInfo(playerColor.toString(), gameID)));

        messageAllClients(authToken, gameID, " resigned. Draw game.");

        service.getGameService().endGame(new EndGameRequest(authToken,
                new EndGameRequest.EndGameHelperInfo(gameID, playerColor.opposite().toString())));
    }

    private void leave(String authToken, int gameID) throws Exception {
        GameData gameData = dataAccess.getGameDataAccess().getGameData(gameID);
        String username = dataAccess.getAuthDataAccess().getAuth(authToken).getUsername();
        TeamColor playerColor = getCurrPlayerColor(username, gameID);

        service.getGameService().leaveGame(new PlayerGameRequest(authToken,
                new PlayerGameRequest.PlayerGameHelperInfo(playerColor.toString(), gameID)));
    }
    
    /// /////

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
