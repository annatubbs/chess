package requestandresultobjects;

import chess.ChessBoard;
import chess.ChessMove;

public class MakeMoveRequest {
    private final String authToken;
    private final int gameID;
    private final ChessMove move;

    public MakeMoveRequest(String authToken, MakeMoveHelperInfo helperInfo) {
        this.authToken = authToken;
        this.gameID = helperInfo.gameID;
        this.move = helperInfo.move;
    }

    public String getAuthToken() {
        return authToken;
    }

    public int getGameID() {
        return gameID;
    }

    public ChessMove getMove() {
        return move;
    }

    public static class MakeMoveHelperInfo {
        private final int gameID;
        private final ChessMove move;

        public MakeMoveHelperInfo(int gameID, ChessMove move) {
            this.gameID = gameID;
            this.move = move;
        }
    }
}
