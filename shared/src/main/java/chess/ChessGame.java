package chess;

import java.io.*;
import java.util.*;

/**
 * A class that can manage a chess game, making moves on a board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessGame implements Serializable {
    private TeamColor teamTurn;
    private ChessBoard board;
    private GameState gameState;
    private ArrayList<ChessMove> moveHistory;

    public ChessGame() {
        teamTurn = TeamColor.WHITE;
        board = new ChessBoard();
        board.resetBoard();
        gameState = GameState.CONTINUING;
        moveHistory = new ArrayList<>();
        moveHistory.add(new ChessMove(new ChessPosition(0, 0), new ChessPosition(0, 0),
                null));
    }

    public ChessGame(ChessBoard board) throws Exception {
        this.teamTurn = TeamColor.WHITE;
        this.board = board;
        setGameState();
        this.moveHistory = new ArrayList<>();
    }

    public ChessGame(byte[] byteArray) throws Exception {
        try (ObjectInputStream objInStrm = new ObjectInputStream(new ByteArrayInputStream(byteArray))) {
            ChessGame restoredGame = (ChessGame) objInStrm.readObject();

            this.teamTurn = restoredGame.teamTurn;
            this.board = restoredGame.board;
            this.gameState = restoredGame.gameState;
            this.moveHistory = restoredGame.moveHistory;
        }
    }

    /**
     * @return Which team's turn it is
     */
    public TeamColor getTeamTurn() {
        return teamTurn;
    }

    public GameState getGameState() {
        return gameState;
    }

    public ChessMove getLastMove() {
        if (!moveHistory.isEmpty()) {
            return moveHistory.getLast();
        } else {
            return null;
        }
    }

    /**
     * Sets which teams turn it is
     *
     * @param team the team whose turn it is
     */
    public void setTeamTurn(TeamColor team) {
        teamTurn = team;
    }

    /**
     * Enum identifying the 2 possible teams in a chess game
     */
    public enum TeamColor {
        WHITE("White"),
        BLACK("Black");

        private final String label;

        TeamColor(String label) {
            this.label = label;
        }

        // return opposite team color
        public TeamColor opposite() {
            return this == WHITE ? BLACK : WHITE;
        }

        public static TeamColor fromString(String colorStr) {
            for (TeamColor teamColor : values()) {
                if (teamColor.toString().equalsIgnoreCase(colorStr)) {
                    return teamColor;
                }
            }
            throw new IllegalArgumentException("TeamColor " + colorStr + " unknown.");
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // Functions:
    // get team positions (get board positions of all players of one color )

    /**
     * Gets all valid moves for a piece at the given location
     *
     * @param startPosition the piece to get valid moves for
     * @return Set of valid moves for requested piece, or null if no piece at
     * startPosition
     */
    public Collection<ChessMove> validMoves(ChessPosition startPosition) {

        ChessPiece piece = board.getPiece(startPosition);
        if (piece == null) {
            return null; // if no piece there, no valid moves
        }

        // get potential pieceMoves()
        Collection<ChessMove> possibleMoves = piece.pieceMoves(board, startPosition);
        TeamColor color = piece.getTeamColor();

        // see if moves put king in check
        // because board isInCheck can only use board of curr chessGame, have to change board
        ChessBoard ogBoard = board.deepCopy();
        Collection<ChessMove> validMoves = new ArrayList<>();

        for (ChessMove move : possibleMoves) {
            try {
                board = board.movePiece(move); // set board to that move

                if (!isInCheck(color)) { // check if move puts king in check
                    validMoves.add(move);
                }

                board = (ogBoard.deepCopy()); // reset board to original board
            } catch (Exception e) {
            }
        }

        return validMoves;
    }

    private boolean isValidPieceMove(ChessMove move) throws InvalidMoveException {
        // check if move valid for piece
        Collection<ChessMove> pieceMoves = validMoves(move.getStartPosition());

        for (ChessMove validMove : pieceMoves) {
            if (validMove.equals(move)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Makes a move in the chess game
     *
     * @param move chess move to perform
     * @throws InvalidMoveException if move is invalid
     */
    public void makeMove(ChessMove move) throws Exception {
        ChessPiece currPiece = board.getPiece(move.getStartPosition());

        // check if there is a piece at start position
        if (currPiece == null) {
            throw new InvalidMoveException("ChessBoard, validMove(): no piece here " + move);
        }
        // check if this team's turn
        if (teamTurn != currPiece.getTeamColor()) {
            throw new InvalidMoveException("ChessGame, makeMove(): not team's turn " + move);
        }
        if (!this.isValidPieceMove(move)) {
            throw new InvalidMoveException("ChessGame, makeMove(): invalid piece move" + move);
        }

        board = board.movePiece(move); // throws InvalidMoveException
        setGameState();
        moveHistory.add(move);
        teamTurn = teamTurn.opposite();
    }

    /**
     * Determines if the given team is in check
     *
     * @param teamColor which team to check for check
     * @return True if the specified team is in check
     */
    public boolean isInCheck(TeamColor teamColor) {
        // get all enemy team positions
        LinkedHashSet<ChessPosition> enemyPositions = board.getTeamPositions(teamColor.opposite());

        for (ChessPosition pos : enemyPositions) {
            ChessPiece currPiece = board.getPiece(pos);

            Collection<ChessMove> potentialMoves = currPiece.pieceMoves(board, pos); // get potential moves of all enemy pieces
            for (ChessMove move : potentialMoves) {
                if (move.putsOtherTeamInCheck()) {
                    return true; // if move captures king, is in check
                }
            }
        }
        // king safe
        return false;
    }

    /**
     * Determines if the given team is in checkmate
     *
     * @param teamColor which team to check for checkmate
     * @return True if the specified team is in checkmate
     */
    public boolean isInCheckmate(TeamColor teamColor) {

        if (!isInCheck(teamColor)) {
            return false; // if king not in check, not checkmate
        }

        // check all team piece's moves to see if one can rescue king
        LinkedHashSet<ChessPosition> teamPositions = board.getTeamPositions(teamColor);

        for (ChessPosition piecePosition : teamPositions) {
            Collection<ChessMove> validPieceMoves = validMoves(piecePosition);

            if (!validPieceMoves.isEmpty()) {
                return false; // if any valid moves, not checkmate
            }
        }

        return true; // if no valid moves, is checkmate
    }

    /**
     * Determines if the given team is in stalemate, which here is defined as having
     * no valid moves while not in check.
     *
     * @param teamColor which team to check for stalemate
     * @return True if the specified team is in stalemate, otherwise false
     */
    public boolean isInStalemate(TeamColor teamColor) {

        if (isInCheck(teamColor)) {
            return false; // if king in check, not stalemate
        }

        // check all team piece's moves to see if any valid moves
        LinkedHashSet<ChessPosition> teamPositions = board.getTeamPositions(teamColor);

        for (ChessPosition piecePosition : teamPositions) {
            Collection<ChessMove> validPieceMoves = validMoves(piecePosition);

            if (!validPieceMoves.isEmpty()) {
                return false; // if valid moves, not stalemate
            }
        }

        return true; // if no valid moves, is stalemate
    }

    private void setGameState() throws Exception {
        // boards in checkmate will also register as in check, so put that case first
        if (isInStalemate(TeamColor.WHITE) || isInStalemate(TeamColor.BLACK)) {
            gameState = GameState.STALEMATE;
        } else if (isInCheckmate(TeamColor.WHITE)) {
            gameState = GameState.WHITE_IN_CHECKMATE;
        } else if (isInCheckmate(TeamColor.BLACK)) {
            gameState = GameState.BLACK_IN_CHECKMATE;
        } else if (isInCheck(TeamColor.WHITE)) {
            gameState = GameState.WHITE_IN_CHECK;
        } else if (isInCheck(TeamColor.BLACK)) {
            gameState = GameState.BLACK_IN_CHECK;
        } else {
            gameState = GameState.CONTINUING;
        }
    }

    /**
     * Sets this game's chessboard to a given board
     *
     * @param board the new board to use
     */
    public void setBoard(ChessBoard updateBoard) {
        board = updateBoard;
    }

    /**
     * Gets the current chessboard
     *
     * @return the chessboard
     */
    public ChessBoard getBoard() {
        return board.deepCopy();
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChessGame chessGame = (ChessGame) o;
        return teamTurn == chessGame.teamTurn && Objects.equals(board, chessGame.board);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teamTurn, board, moveHistory);
    }


    public byte[] getGameSerialized() throws Exception {
        ByteArrayOutputStream arrayOutStrm = new ByteArrayOutputStream();

        try (ObjectOutputStream objectOutStrm = new ObjectOutputStream(arrayOutStrm)) {
            objectOutStrm.writeObject(this);
        }

        byte[] byteArray = arrayOutStrm.toByteArray();

        return byteArray;
    }
}
