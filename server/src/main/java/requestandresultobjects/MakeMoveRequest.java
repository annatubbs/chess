package requestandresultobjects;

import chess.ChessBoard;

public class MakeMoveRequest {
    private final String authToken;
    private final int gameID;
    private final ChessBoard chessBoard;

    public MakeMoveRequest(String authToken, MakeMoveHelperInfo helperInfo) {
        this.authToken = authToken;
        this.gameID = helperInfo.gameID;
        this.chessBoard = helperInfo.chessBoard;
    }

    public String getAuthToken() {
        return authToken;
    }

    public int getGameID() {
        return gameID;
    }

    public ChessBoard getChessBoard() {
        return chessBoard;
    }

    public static class MakeMoveHelperInfo {
        private final int gameID;
        private final ChessBoard chessBoard;

        public MakeMoveHelperInfo(int gameID, ChessBoard chessBoard) {
            this.gameID = gameID;
            this.chessBoard = chessBoard;
        }
    }
}
