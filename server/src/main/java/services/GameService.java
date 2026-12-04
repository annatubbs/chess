package services;

import requestandresultobjects.*;
import chess.ChessGame;
import dataobject.*;
import dataaccess.*;
import requestandresultobjects.CreateGameRequest;
import server.websocket.WebSocketHandler;

import java.util.ArrayList;

public class GameService {

    private final AuthDataAccess authDataAccess;
    private final GameDataAccess gameDataAccess;

    public GameService(AuthDataAccess authDataAccess, GameDataAccess gameDataAccess) {
        this.gameDataAccess = gameDataAccess;
        this.authDataAccess = authDataAccess;
    }

    public ListGamesResult listGames(String authToken) throws Exception {
        AuthData authData = authDataAccess.getAuth(authToken);

        if (authData == null) {
            throw new UnauthorizedException();
        }

        ArrayList<GameData> gameList = gameDataAccess.listGames();

        return new ListGamesResult(gameList);
    }

    public CreateGameResult createGame(CreateGameRequest createGameRequest) throws Exception {
        AuthData authData = authDataAccess.getAuth(createGameRequest.getAuthToken());
        if (authData == null) {
            throw new UnauthorizedException();
        }

        GameData gameData = gameDataAccess.createGame(createGameRequest.getGameName());

        return new CreateGameResult(gameData.getGameID());
    }

    public ChessGame getGame(GetGameRequest getGameRequest) throws Exception {
        AuthData authData = authDataAccess.getAuth(getGameRequest.getAuthToken());
        if (authData == null) {
            throw new UnauthorizedException();
        }

        ChessGame game = gameDataAccess.getGame(getGameRequest.getGameID());
        if (game == null) {
            throw new BadRequestException();
        }

        return game;
    }

    public PlayerGameResult joinGame(PlayerGameRequest playerGameRequest) throws Exception {
        AuthData authData = authDataAccess.getAuth(playerGameRequest.getAuthToken());
        if (authData == null) {
            throw new UnauthorizedException();
        }

        int gameID = playerGameRequest.getGameID();
        GameData gameData = gameDataAccess.getGameData(gameID);
        if (gameData == null) {
            throw new BadRequestException("Game not found.");
        }

        // check if color available
        ChessGame.TeamColor playerColor = playerGameRequest.getPlayerColor();

        if (gameData.isTaken(playerColor)) {
            throw new AlreadyTakenException();
        }
        String username = authData.getUsername();
        gameData.fillTeamColor(playerColor, username);

        gameDataAccess.updateGame(gameData);

        return new PlayerGameResult(playerColor, playerGameRequest.getGameID());
    }

    public ChessGame makeMove(MakeMoveRequest makeMoveRequest) throws Exception {
        AuthData authData = authDataAccess.getAuth(makeMoveRequest.getAuthToken());
        if (authData == null) {
            throw new UnauthorizedException();
        }

        GameData gameData = gameDataAccess.getGameData(makeMoveRequest.getGameID());
        if (gameData == null) {
            throw new BadRequestException("Game not found");
        }
        if (gameData.getWinner() != null) {
            throw new BadRequestException("This game is already over.");
        }
        gameData.setGameBoard(makeMoveRequest.getChessBoard());
        gameData.switchTeamTurn();

        gameDataAccess.updateGame(gameData);
        return gameDataAccess.getGameData(makeMoveRequest.getGameID()).getChessGame();
    }

    public PlayerGameResult leaveGame(PlayerGameRequest playerGameRequest) throws Exception {
        AuthData authData = authDataAccess.getAuth(playerGameRequest.getAuthToken());
        if (authData == null) {
            throw new UnauthorizedException();
        }

        int gameID = playerGameRequest.getGameID();
        GameData gameData = gameDataAccess.getGameData(gameID);
        if (gameData == null) {
            throw new BadRequestException();
        }

        // check if color available
        ChessGame.TeamColor playerColor = playerGameRequest.getPlayerColor();

        if (!gameData.isTaken(playerColor)) {
            throw new BadRequestException();
        }
        gameData.emptyTeamColor(playerColor);
        gameDataAccess.updateGame(gameData);

        return new PlayerGameResult(playerColor, playerGameRequest.getGameID());
    }

    public void endGame(EndGameRequest endGameRequest) throws Exception {
        AuthData authData = authDataAccess.getAuth(endGameRequest.getAuthToken());
        if (authData == null) {
            throw new UnauthorizedException();
        }

        int gameID = endGameRequest.getGameID();
        GameData gameData = gameDataAccess.getGameData(gameID);
        if (gameData == null) {
            throw new BadRequestException();
        }

        // check if color available
        if (!gameData.isTaken(endGameRequest.getResigningTeam())) {
            throw new BadRequestException();
        }
        try {
            gameData.setGameWinner(endGameRequest.getWinningTeam());
        } catch (Exception e) {
            throw new BadRequestException(e);
        }
        gameDataAccess.updateGame(gameData);
    }


    public void clear() throws Exception {
        gameDataAccess.clearData();
    }
}
