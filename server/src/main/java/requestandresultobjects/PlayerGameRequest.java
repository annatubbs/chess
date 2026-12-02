package requestandresultobjects;

import chess.ChessGame;
import chess.ChessGame.TeamColor;
import services.BadRequestException;


public class PlayerGameRequest {

    private final String authToken;
    private final TeamColor playerColor;
    private final int gameID;

    public PlayerGameRequest(String authToken, PlayerGameHelperInfo playerGameHelperInfo) {
        try {
            this.authToken = authToken;
            this.playerColor = ChessGame.TeamColor.fromString(playerGameHelperInfo.playerColor);
            this.gameID = playerGameHelperInfo.gameID;
        } catch (Exception e) {
            throw new BadRequestException(e);
        }
    }

    public String getAuthToken() {
        return authToken;
    }

    public TeamColor getPlayerColor() {
        return playerColor;
    }

    public int getGameID() {
        return gameID;
    }

    public static class PlayerGameHelperInfo {
        private final String playerColor;
        private final int gameID;

        public PlayerGameHelperInfo(String playerColorStr, int gameID) {
            this.playerColor = playerColorStr;
            this.gameID = gameID;
        }
    }
}
