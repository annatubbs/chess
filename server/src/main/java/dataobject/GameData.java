package dataobject;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;

import java.io.*;


public class GameData {
    private final int gameID;
    private String blackUsername = null;
    private String whiteUsername = null;
    private final String gameName;
    private ChessGame game;
    private WinningTeam winner;

    public GameData(int gameID, String blackUsername, String whiteUsername, String gameName) {
        this.gameID = gameID;
        this.blackUsername = blackUsername;
        this.whiteUsername = whiteUsername;
        this.gameName = gameName;
        this.game = new ChessGame();
        this.winner = null;
    }

    public GameData(int gameID, String blackUsername, String whiteUsername, String gameName, ChessGame game) {
        this.gameID = gameID;
        this.blackUsername = blackUsername;
        this.whiteUsername = whiteUsername;
        this.gameName = gameName;
        this.game = game;
        this.winner = null;
    }

    public GameData(int gameID, String blackUsername, String whiteUsername, String gameName, ChessGame game,
                    String winnerStr) {
        this.gameID = gameID;
        this.blackUsername = blackUsername;
        this.whiteUsername = whiteUsername;
        this.gameName = gameName;
        this.game = game;

        if (winnerStr.isEmpty()) {
            this.winner = null;
        } else {
            this.winner = WinningTeam.fromString(winnerStr);
        }
    }

    public int getGameID() {
        return gameID;
    }

    public String getBlackUsername() {
        if (blackUsername == null) {
            return "";
        } else {
            return blackUsername;
        }
    }

    public String getWhiteUsername() {
        if (whiteUsername == null) {
            return "";
        } else {
            return whiteUsername;
        }
    }

    public String getGameName() {
        return gameName;
    }

    public ChessGame getChessGame() {
        return game;
    }

    public WinningTeam getWinner() {
        return winner;
    }

    public String getWinnerTeamStr() {
        if (winner == null) {
            return "";
        } else {
            return winner.toString();
        }
    }

    public void makeMove(ChessMove move) throws Exception {
        game.makeMove(move);
    }

    public void setGameWinner(WinningTeam winningTeam) throws InvalidMoveException {
        if (this.winner != null) {
            throw new InvalidMoveException("Game is already over.");
        }
        this.winner = winningTeam;
    }

    public boolean isTaken(ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.BLACK) {
            return !blackUsername.isEmpty();
        } else { // wants white team
            return !whiteUsername.isEmpty();
        }
    }

    public void fillTeamColor(ChessGame.TeamColor color, String username) {
        if (color == ChessGame.TeamColor.BLACK) {
            blackUsername = username;
        } else { // wants white team
            whiteUsername = username;
        }
    }

    public void emptyTeamColor(ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.BLACK) {
            blackUsername = null;
        } else { // wants white team
            whiteUsername = null;
        }
    }

    public GameData deepCopy() {
        if (winner == null) {
            return new GameData(gameID, blackUsername, whiteUsername, gameName, game);
        } else {
            return new GameData(gameID, blackUsername, whiteUsername, gameName, game, winner.toString());

        }
    }

    public enum WinningTeam {
        WHITE("White"),
        BLACK("Black"),
        TIE("Tie");

        private final String label;

        WinningTeam(String label) {
            this.label = label;
        }

        public static WinningTeam fromString(String winnerStr) {
            for (WinningTeam winningTeam : values()) {
                if (winningTeam.toString().equalsIgnoreCase(winnerStr)) {
                    return winningTeam;
                }
            }
            throw new IllegalArgumentException("WinningTeam " + winnerStr + " unknown.");
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
