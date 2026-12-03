package client.server;

import chess.*;
import client.ResponseException;
import client.clientprograminfo.MoveState;
import com.google.gson.*;

import java.net.URI;
import java.net.http.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;

import chess.ChessGame.TeamColor;
import chess.ChessPiece.PieceType;
import server.ChessPieceGson;
import ui.UIBoardStringMaker;

import static client.clientprograminfo.MoveState.*;


public class ServerFacade {
    private final HttpClient client = HttpClient.newHttpClient();
    private final String serverUrl;


    public ServerFacade(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public Map<String, String> register(String[] params) throws Exception {
        Map<String, String> body = Map.of("username", params[0], "password", params[1], "email", params[2]);
        HttpRequest request = buildRequest("POST", "/user", body);
        HttpResponse<String> response = sendRequest(request);

        return handleResponse(response, Map.class);
    }

    public Map<String, String> login(String[] params) throws Exception {
        Map<String, String> body = Map.of("username", params[0], "password", params[1]);
        HttpRequest request = buildRequest("POST", "/session", body);
        HttpResponse<String> response = sendRequest(request);

        return handleResponse(response, Map.class);
    }

    public Map<String, String> logout(String authToken) throws Exception {
        HttpRequest request = buildRequestWithHeader("DELETE", "/session", authToken, null);
        HttpResponse<String> response = sendRequest(request);

        return handleResponse(response, Map.class);
    }

    public Map<String, String> create(String authToken, String[] params) throws Exception {
        Map<String, String> body = Map.of("gameName", params[0]);
        HttpRequest request = buildRequestWithHeader("POST", "/game", authToken, body);
        HttpResponse<String> response = sendRequest(request);
        return handleResponse(response, Map.class);
    }

    public ArrayList<Map<String, Object>> list(String authToken) throws Exception {
        HttpRequest request = buildRequestWithHeader("GET", "/game", authToken, null);
        HttpResponse<String> response = sendRequest(request);
        Map<String, ArrayList> responseMap = handleResponse(response, Map.class);

        return responseMap.get("games");
    }

    public String getGameBoard(String authToken, String gameID, TeamColor playerColor) throws Exception {
        ChessBoard board = getChessGame(authToken, gameID).getBoard();
        UIBoardStringMaker uiBoardStringMaker = new UIBoardStringMaker();
        return uiBoardStringMaker.getUIBoardString(board, playerColor);
    }

    public MoveState checkMove(String authToken, String gameID, TeamColor playerColor, int[][] indexes)
            throws Exception {
        // check if player turn. if not, return
        ChessGame game = getChessGame(authToken, gameID);
        ChessBoard board = game.getBoard();

        if (game.isInCheckmate(TeamColor.BLACK) || game.isInCheckmate(TeamColor.WHITE)) {
            return GAME_OVER;
        }

        if (game.getTeamTurn() != playerColor) {
            return WRONG_TURN;
        }

        // check that piece of player color
        ChessPiece piece = board.getPiece(new ChessPosition(indexes[0][0], indexes[0][1]));
        if (piece.getTeamColor() != playerColor) {
            return WRONG_TEAM;
        }

        // check if move valid
        ChessPosition startPos = new ChessPosition(indexes[0][0], indexes[0][1]);
        Collection<ChessMove> validMoves = getPieceMoves(board, startPos);
        if (validMoves == null) {
            return INVALID;
        }

        ChessPosition endPos = new ChessPosition(indexes[1][0], indexes[1][1]);
        boolean isValid = false;
        for (ChessMove move : validMoves) {
            if (endPos.equals(move.getEndPosition())) {
                isValid = true;
                break;
            }
        }
        if (!isValid) {
            return INVALID;
        }

        if (endPos.getRow() == 8 && piece.getPieceType() == PieceType.PAWN) {
            return VALID_PROMOTION;
        }
        return VALID;
    }

    public String makeNormalMove(String authToken, String gameID, TeamColor playerColor, int[][] indexes)
            throws Exception {
        ChessGame game = getChessGame(authToken, gameID);
        ChessBoard board = game.getBoard();

        ChessPosition startPos = new ChessPosition(indexes[0][0], indexes[0][1]);
        ChessPosition endPos = new ChessPosition(indexes[1][0], indexes[1][1]);

        board = board.movePiece(new ChessMove(startPos, endPos, null));

        return makeMove(authToken, gameID, playerColor, board);
    }

    public String makePromotionMove(String authToken, String gameID, TeamColor playerColor, int[][] indexes,
                                    PieceType promotionPiece)
            throws Exception {
        ChessGame game = getChessGame(authToken, gameID);
        ChessBoard board = game.getBoard();

        ChessPosition startPos = new ChessPosition(indexes[0][0], indexes[0][1]);
        ChessPosition endPos = new ChessPosition(indexes[1][0], indexes[1][1]);

        board = board.movePiece(new ChessMove(startPos, endPos, promotionPiece));

        return makeMove(authToken, gameID, playerColor, board);
    }

    public String makeMove(String authToken, String gameID, TeamColor playerColor, ChessBoard board) throws Exception {
        Map<String, Object> body = Map.of("gameID", gameID, "playerColor", playerColor, "chessBoard", board);
        HttpRequest request = buildRequestWithHeader("PUT", "/gamePlay", authToken, body);
        HttpResponse<String> response = sendRequest(request);
        handleResponse(response, null);

        return getGameBoard(authToken, gameID, playerColor);
    }

    public String getValidMoveBoard(String authToken, String gameID, TeamColor playerColor,
                                    int[] pieceIndex) throws Exception {
        ChessBoard board = getChessGame(authToken, gameID).getBoard();
        ChessPosition position = new ChessPosition(pieceIndex[0], pieceIndex[1]);
        Collection<ChessMove> validMoves = getPieceMoves(board, position);

        UIBoardStringMaker uiBoardStringMaker = new UIBoardStringMaker(validMoves);
        return uiBoardStringMaker.getUIBoardString(board, playerColor);
    }

    public Map<String, Object> play(String authToken, String[] params) throws Exception {
        Map<String, String> body = Map.of("playerColor", params[0], "gameID", params[1]);
        HttpRequest request = buildRequestWithHeader("PUT", "/game", authToken, body);
        HttpResponse<String> response = sendRequest(request);

        return handleResponse(response, Map.class);
    }

    public Map<String, Object> leave(String authToken, String[] params) throws Exception {
        Map<String, String> body = Map.of("playerColor", params[0], "gameID", params[1]);
        HttpRequest request = buildRequestWithHeader("PUT", "/leaveGame", authToken, body);
        HttpResponse<String> response = sendRequest(request);

        return handleResponse(response, Map.class);
    }

    public void resign(String authToken, int gameID, TeamColor resigningTeam) throws Exception {
        Map<String, Object> body = Map.of("gameID", String.valueOf(gameID), "resigningTeam", resigningTeam);
        HttpRequest request = buildRequestWithHeader("PUT", "/endGame", authToken, body);
        HttpResponse<String> response = sendRequest(request);
        handleResponse(response, Map.class);
    }

    public void clear() throws Exception {
        HttpRequest request = buildRequest("DELETE", "/db", null);
        HttpResponse<String> response = sendRequest(request);
        handleResponse(response, null);
    }

    private ChessGame getChessGame(String authToken, String gameID) throws Exception {
        Map<String, String> body = Map.of("gameID", gameID);
        HttpRequest request = buildRequestWithHeader("GET", "/image", authToken, body);
        HttpResponse<String> response = sendRequest(request);
        ChessGame game = handleResponse(response, ChessGame.class);

        assert game != null;
        return game;
    }

    // Process Requests

    private HttpRequest buildRequest(String method, String path, Object body) {
        return buildRequestWithHeader(method, path, "", body);
    }

    private HttpRequest buildRequestWithHeader(String method, String path, String authToken, Object body) {
        Builder request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if (body != null) {
            request.setHeader("Content-type", "application/json");
        }
        if (!authToken.isEmpty()) {
            request.header("Authorization", authToken);
        }
        return request.build();
    }

    private BodyPublisher makeRequestBody(Object body) {
        if (body != null) {
            return BodyPublishers.ofString(new Gson().toJson(body));
        } else {
            return BodyPublishers.noBody();
        }
    }

    private HttpResponse<String> sendRequest(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private boolean errorStatus(int status) {
        return status / 100 != 2;
    }

    private <T> T handleResponse(HttpResponse<String> response, Class<T> returnType) throws Exception {
        int status = response.statusCode();
        String body = response.body();

        if (errorStatus(status)) {
            if (body != null) {
                throw ResponseException.fromJson(body, status);
            }
        }

        if (returnType == null) {
            return null;
        }
        if (returnType == ChessGame.class) {
            ChessPieceGson chessPieceGson = new ChessPieceGson();
            return chessPieceGson.fromJson(body, returnType);
        }
        return new Gson().fromJson(body, returnType);
    }

    private Collection<ChessMove> getPieceMoves(ChessBoard board, ChessPosition position) {
        ChessPiece piece = board.getPiece(position);

        if (piece == null) {
            return null;
        } else {
            return piece.pieceMoves(board, position);
        }
    }
}

