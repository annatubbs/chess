package dataobject;

import chess.ChessBoard;
import chess.ChessGame;
import chess.InvalidMoveException;

import java.io.*;


public class GameData {
    private final int gameID;
    private String blackUsername;
    private String whiteUsername;
    private final String gameName;
    private ChessGame game;
    private ChessGame.TeamColor winner;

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
            this.winner = ChessGame.TeamColor.fromString(winnerStr);
        }
    }

    public int getGameID() {
        return gameID;
    }

    public String getBlackUsername() {
        return blackUsername;
    }

    public String getWhiteUsername() {
        return whiteUsername;
    }

    public String getGameName() {
        return gameName;
    }

    public ChessGame getChessGame() {
        return game;
    }

    public ChessGame.TeamColor getWinner() {
        return winner;
    }

    public String getWinnerTeamStr() {
        if (winner == null) {
            return "";
        } else {
            return winner.toString();
        }
    }

    public void setGameBoard(ChessBoard board) {
        game.setBoard(board);
    }

    public void switchTeamTurn() {
        game.setTeamTurn(game.getTeamTurn().opposite());
    }

    public void setGameWinner(ChessGame.TeamColor winner) throws InvalidMoveException {
        if (this.winner != null) {
            throw new InvalidMoveException("Game is already over.");
        }
        this.winner = winner;
    }


    public boolean isTaken(ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.BLACK) {
            return blackUsername != null;
        } else { // wants white team
            return whiteUsername != null;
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
}
