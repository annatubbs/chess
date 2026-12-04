package handlers;

import requestandresultobjects.*;
import chess.ChessGame;
import com.google.gson.Gson;
import server.ChessPieceGson;
import services.*;
import requestandresultobjects.CreateGameRequest.GameName;
import requestandresultobjects.PlayerGameRequest.PlayerGameHelperInfo;
import requestandresultobjects.MakeMoveRequest.MakeMoveHelperInfo;
import requestandresultobjects.EndGameRequest;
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
        PlayerGameHelperInfo colorAndID = new Gson().fromJson(json, PlayerGameHelperInfo.class);
        PlayerGameRequest playerGameRequest = new PlayerGameRequest(authToken, colorAndID);

        PlayerGameResult playerGameResult = gameService.joinGame(playerGameRequest);

        return new HashMap<>(Map.of("playerColor", playerGameResult.getPlayerColor(),
                "gameID", playerGameResult.getGameID()));
    }

    public HashMap<String, Object> makeMove(String authToken, String json) throws Exception {
        ChessPieceGson chessGson = new ChessPieceGson();
        MakeMoveHelperInfo makeMoveHelperInfo = chessGson.fromJson(json, MakeMoveHelperInfo.class);
        MakeMoveRequest makeMoveRequest = new MakeMoveRequest(authToken, makeMoveHelperInfo);

        ChessGame game = gameService.makeMove(makeMoveRequest);
        return new HashMap<>(Map.of("game", game));
    }

    public HashMap<String, Object> leaveGame(String authToken, String json) throws Exception {
        PlayerGameHelperInfo colorAndID = new Gson().fromJson(json, PlayerGameHelperInfo.class);
        PlayerGameRequest playerGameRequest = new PlayerGameRequest(authToken, colorAndID);

        PlayerGameResult playerGameResult = gameService.leaveGame(playerGameRequest);

        return new HashMap<>(Map.of("playerColor", playerGameResult.getPlayerColor(),
                "gameID", playerGameResult.getGameID()));
    }

    public void endGame(String authToken, String json) throws Exception {
        EndGameRequest.EndGameHelperInfo endGameHelperInfo = new Gson().fromJson(json,
                EndGameRequest.EndGameHelperInfo.class);
        EndGameRequest endGameRequest = new EndGameRequest(authToken, endGameHelperInfo);
        gameService.endGame(endGameRequest);
    }

    public void clear() throws Exception {
        gameService.clear();
    }
}
