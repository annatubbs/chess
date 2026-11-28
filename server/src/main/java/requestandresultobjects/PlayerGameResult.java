package requestandresultobjects;

import chess.ChessGame.TeamColor;

public class PlayerGameResult {
    private final TeamColor playerColor;
    private final int gameID;

    public PlayerGameResult(TeamColor playerColor, int gameID) {
        this.playerColor = playerColor;
        this.gameID = gameID;
    }

    public TeamColor getPlayerColor() {
        return playerColor;
    }

    public int getGameID() {
        return gameID;
    }
}
