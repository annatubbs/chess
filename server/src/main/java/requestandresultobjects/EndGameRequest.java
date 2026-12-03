package requestandresultobjects;

import chess.ChessBoard;
import chess.ChessGame.TeamColor;

public class EndGameRequest {
    private final String authToken;
    private final int gameID;
    private final TeamColor resigningTeam;

    public EndGameRequest(String authToken, EndGameHelperInfo helperInfo) {
        this.authToken = authToken;
        this.gameID = helperInfo.gameID;
        this.resigningTeam = helperInfo.resigningTeam;
    }

    public String getAuthToken() {
        return authToken;
    }

    public int getGameID() {
        return gameID;
    }

    public TeamColor getResigningTeam() {
        return resigningTeam;
    }

    public TeamColor getWinningTeam() {
        return resigningTeam.opposite();
    }

    public static class EndGameHelperInfo {
        private final int gameID;
        private final TeamColor resigningTeam;

        public EndGameHelperInfo(int gameID, TeamColor resigningTeam) {
            this.gameID = gameID;
            this.resigningTeam = resigningTeam;
        }
    }
}
