package dataobject;

import chess.ChessBoard;
import chess.ChessGame;

import java.io.*;


public class GameData {
    private final int gameID;
    private String blackUsername;
    private String whiteUsername;
    private final String gameName;
    private ChessGame game;

    public GameData(int gameID, String blackUsername, String whiteUsername, String gameName) {
        this.gameID = gameID;
        this.blackUsername = blackUsername;
        this.whiteUsername = whiteUsername;
        this.gameName = gameName;
        this.game = new ChessGame();
    }

    public GameData(int gameID, String blackUsername, String whiteUsername, String gameName, ChessGame game) {
        this.gameID = gameID;
        this.blackUsername = blackUsername;
        this.whiteUsername = whiteUsername;
        this.gameName = gameName;
        this.game = game;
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

    public void setGameBoard(ChessBoard board) {
        game.setBoard(board);
    }

    public void switchTeamTurn() {
        game.setTeamTurn(game.getTeamTurn().opposite());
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
        return new GameData(gameID, blackUsername, whiteUsername, gameName, game);
    }
}
