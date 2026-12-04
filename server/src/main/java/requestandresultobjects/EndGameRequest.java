package requestandresultobjects;

import chess.ChessGame.TeamColor;
import dataobject.GameData.WinningTeam;


public class EndGameRequest {
    private final String authToken;
    private final int gameID;
    private final WinningTeam winningTeam;

    public EndGameRequest(String authToken, EndGameHelperInfo helperInfo) {
        this.authToken = authToken;
        this.gameID = helperInfo.gameID;
        this.winningTeam = helperInfo.winningTeam;
    }

    public String getAuthToken() {
        return authToken;
    }

    public int getGameID() {
        return gameID;
    }

    public WinningTeam getWinningTeam() {
        return winningTeam;
    }

    public static class EndGameHelperInfo {
        private final int gameID;
        private final WinningTeam winningTeam;

        public EndGameHelperInfo(int gameID, String winningTeamStr) {
            this.gameID = gameID;
            this.winningTeam = WinningTeam.fromString(winningTeamStr);
        }
    }
}
