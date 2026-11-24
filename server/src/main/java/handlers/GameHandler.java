package handlers;

import requestandresultobjects.*;
import chess.ChessGame;
import com.google.gson.Gson;
import server.ChessPieceGson;
import services.*;
import requestandresultobjects.CreateGameRequest.GameName;
import requestandresultobjects.JoinGameRequest.JoinGameHelperInfo;
import requestandresultobjects.MakeMoveRequest.MakeMoveHelperInfo;
import chess.ChessGame.TeamColor;

import java.util.HashMap;
import java.util.Map;

public class GameHandler {

    private final GameService gameService;

    public GameHandler(GameService gameService) {
        this.gameService = gameService;
    }

    public HashMap<String, Object> listGames(String authToken) throws Exception {
        ListGamesResult listGamesResult = gameService.listGames(authToken);

        return new HashMap<>(Map.of("games", listGamesResult.getGameList())); // might throw error b/c GameData objs
    }

    public HashMap<String, Object> createGame(String authToken, String json) throws Exception {
        GameName gameName = new Gson().fromJson(json, GameName.class);
        CreateGameRequest createGameRequest = new CreateGameRequest(authToken, gameName);

        if (createGameRequest.getGameName() == null) {
            throw new BadRequestException();
        }

        CreateGameResult createGameResult = gameService.createGame(createGameRequest);

        return new HashMap<>(Map.of("gameID", createGameResult.getGameID()));
    }

    public ChessGame getGame(String authToken, String json) throws Exception {
        GetGameRequest getGameRequest = new Gson().fromJson(json, GetGameRequest.class);
        getGameRequest.setAuthToken(authToken);
        return gameService.getGame(getGameRequest);
    }

    public HashMap<String, Object> joinGame(String authToken, String json) throws Exception {
        JoinGameHelperInfo colorAndID = new Gson().fromJson(json, JoinGameHelperInfo.class);
        JoinGameRequest joinGameRequest = new JoinGameRequest(authToken, colorAndID);

        JoinGameResult joinGameResult = gameService.joinGame(joinGameRequest);

        return new HashMap<>(Map.of("playerColor", joinGameResult.getPlayerColor(),
                "gameID", joinGameResult.getGameID()));
    }

    public void makeMove(String authToken, String json) throws Exception {
        ChessPieceGson chessGson = new ChessPieceGson();
        MakeMoveHelperInfo makeMoveHelperInfo = chessGson.fromJson(json, MakeMoveHelperInfo.class);
        MakeMoveRequest makeMoveRequest = new MakeMoveRequest(authToken, makeMoveHelperInfo);

        gameService.makeMove(makeMoveRequest);
    }

    public void clear() throws Exception {
        gameService.clear();
    }
}
