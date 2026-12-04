package client;

import chess.ChessGame.TeamColor;
import client.clientprograminfo.*;
import client.server.ServerFacade;
import client.websocket.NotificationHandler;
import client.websocket.WebSocketFacade;
import websocket.messages.ServerMessage;

import java.util.*;

import chess.ChessPiece.PieceType;

import static ui.EscapeSequences.*;

public class ChessClient implements NotificationHandler {
    private final ServerFacade server;
    private final WebSocketFacade ws;
    private ClientInfo clientInfo;
    private ClientGameInfo gameInfo;
    private boolean stopProg;

    public ChessClient(String serverUrl) {
        server = new ServerFacade(serverUrl);
        ws = new WebSocketFacade(serverUrl, this);

        clientInfo = new ClientInfo();
        gameInfo = new ClientGameInfo();
        stopProg = false;
    }

    private String printPrompt() {
        String prompt = "\n";
        prompt += switch (clientInfo.getState()) {
            case LOGGED_OUT -> "";
            case LOGGED_IN -> "[LOGGED_IN]";
            case PLAYING -> "[PLAYING-" + gameInfo.getGameName() + "]";
            case OBSERVING -> "[OBSERVING-" + gameInfo.getGameName() + "]";
        };
        return prompt + ">>";
    }

    public void run() {
        try {
            System.out.println("\n" + WHITE_KING + SET_TEXT_BOLD + "Welcome to Chess:" +
                    SET_TEXT_FAINT + WHITE_QUEEN + "\n");
            System.out.println(help());

            Scanner scanner = new Scanner(System.in);
            String resultMsg;
            while (!stopProg) {
                System.out.print(printPrompt());
                String line = scanner.nextLine();

                resultMsg = eval(line);
                System.out.println(resultMsg);
            }
            System.out.println();
        } catch (Exception e) {
            System.out.println("Server Error - quitting program..");
            stopProg = true;
        }
    }

    public void notify(ServerMessage serverMessage) {
        try {
            switch (serverMessage.getServerMessageType()) {
                case NOTIFICATION -> System.out.println("\nNotification: " + serverMessage.getMessage());
                case LOAD_GAME -> System.out.println("\n" + redrawBoard() + "\n" + serverMessage.getMessage());
            }
        } catch (Exception e) {
            System.out.println("Error printing chessboard");
        }
        System.out.print(printPrompt());
    }

    private String eval(String input) throws Exception {
        String[] tokens = input.split(" ");
        String cmd = (tokens.length > 0) ? tokens[0] : "help";
        String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);

        return switch (cmd) {
            case "login" -> login(params);
            case "register" -> register(params);
            case "logout" -> logout();
            case "create" -> create(params);
            case "list" -> list();
            case "play" -> play(params);
            case "observe" -> observe(params);
            case "board" -> redrawBoard();
            case "options" -> validMoveOptions(params);
            case "move" -> makeMove(params);
            case "pause" -> pause();
            case "leave" -> leaveGame();
            case "resign" -> resign();
            case "quit" -> quit();
            case "clear" -> clear();
            default -> help();
        };
    }

    private String register(String[] params) throws Exception { // unauthorized create game***
        if (clientInfo.getState() != ClientState.LOGGED_OUT) {
            return "Already logged in.";
        }
        if (params.length != 3) {
            return "Incorrect format\n " + InputStrsMap.userCommandMap.get("register");
        }

        try {
            Map<String, String> result = server.register(params);
            clientInfo = new ClientInfo(result.get("username"), result.get("authToken"), ClientState.LOGGED_IN);

            return "Welcome " + clientInfo.getUsername() + "!";
        } catch (ResponseException e) {
            return e.getMessage();
        }
    }

    private String login(String[] params) throws Exception {
        if (clientInfo.getState() != ClientState.LOGGED_OUT) {
            return "Already logged in.";
        }

        if (params.length != 2) {
            return "Incorrect format\n " + InputStrsMap.userCommandMap.get("login");
        }

        try {
            Map<String, String> result = server.login(params);
            clientInfo = new ClientInfo(result.get("username"), result.get("authToken"), ClientState.LOGGED_IN);
            return "Welcome " + clientInfo.getUsername() + "!";

        } catch (ResponseException e) {
            return e.getMessage();
        }
    }

    private String logout() throws Exception {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Not logged in.";
        }

        try {
            Map<String, String> result = server.logout(clientInfo.getAuthToken());
            clientInfo = new ClientInfo();
            return "Logged out " + result.get("username") + ".";
        } catch (ResponseException e) {
            return e.getMessage();
        }
    }

    private String create(String[] params) throws Exception {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Please log in to create games.";
        }
        if (clientInfo.getState() != ClientState.LOGGED_IN) {
            return "Please pause current name to create another";
        }
        if (params.length != 1) {
            return "Incorrect format \n " + InputStrsMap.userCommandMap.get("create");
        }

        try {
            Map<String, String> result = server.create(clientInfo.getAuthToken(), params);
            return "Created " + formatGameDataStr(params[0], "", "", "");
        } catch (ResponseException e) {
            return e.getMessage();
        }

    }

    private String list() throws Exception {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Please log in to view games.";
        }

        try {
            ArrayList<Map<String, Object>> gameList = server.list(clientInfo.getAuthToken());
            return "Games:\n" + gameListToString(gameList);
        } catch (ResponseException e) {
            return e.getMessage();
        }
    }

    private String play(String[] params) throws Exception {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Please log in to play games.";
        }
        if (params.length != 2) {
            return "Incorrect format \n " + InputStrsMap.userCommandMap.get("play");
        }
        try {
            TeamColor playerColor = TeamColor.fromString(params[0]);
            String gameIndex = params[1]; // use index to get game's data
            Map<String, Object> gameDataMap = server.getGameDataByIndex(clientInfo.getAuthToken(), gameIndex);

            if (gameDataMap.get("winner") != null) {
                return "This game is already over.";
            }

            if (!alreadyPlayer(gameDataMap, playerColor)) {
                String gameID = gameDataMap.get("gameID").toString();
                params[1] = gameID;
                Map<String, Object> result = server.play(clientInfo.getAuthToken(), params);

                gameDataMap = server.getGameDataByIndex(clientInfo.getAuthToken(), gameIndex); // get most recent game data
            }
            clientInfo.setState(ClientState.PLAYING);
            gameInfo = new ClientGameInfo(((Double) gameDataMap.get("gameID")).intValue(),
                    gameDataMap.get("gameName").toString(), ClientGameInfo.Role.PLAYER,
                    TeamColor.fromString(params[0]));

            // websocket
            ws.joinGame(clientInfo.getAuthToken(), ((Double) gameDataMap.get("gameID")).intValue(), clientInfo.getUsername(),
                    gameInfo.getPlayerColor());

            String msg = "Playing " + formatGameDataStr(gameDataMap.get("gameName").toString(),
                    switchNullToEmptyObj(gameDataMap.get("whiteUsername")),
                    switchNullToEmptyObj(gameDataMap.get("blackUsername")), "") + "\n";
            return msg.replaceFirst("\\R$", "") + "\n" + redrawBoard();

        } catch (Exception e) {
            return e.getMessage(); // **** Can't give cs jargon!!
        }
    }

    private String observe(String[] params) {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Please log in to observe games.";
        }
        if (clientInfo.getState() != ClientState.LOGGED_IN) {
            return "Please pause current game to observe a different game.";
        }
        if (params.length != 1) {
            return "Incorrect format \n " + InputStrsMap.userCommandMap.get("observe");
        }
        try {
            String gameIndex = params[0]; // use index to get game's data
            Map<String, Object> gameDataMap = server.getGameDataByIndex(clientInfo.getAuthToken(), gameIndex);
            int gameID = (int) Double.parseDouble(gameDataMap.get("gameID").toString());
            String gameName = gameDataMap.get("gameName").toString();

            clientInfo.setState(ClientState.OBSERVING);
            gameInfo = new ClientGameInfo(gameID, gameName, ClientGameInfo.Role.OBSERVER);

            // websocket
            ws.joinGame(clientInfo.getAuthToken(), ((Double) gameDataMap.get("gameID")).intValue(),
                    clientInfo.getUsername(), null);

            return "Observing " + redrawBoard();
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String redrawBoard() throws Exception {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Please log in to view chess boards.";
        } else if (clientInfo.getState() == ClientState.LOGGED_IN) {
            return "Please join a game to view the board.";
        }
        String boardStr = server.getGameBoard(clientInfo.getAuthToken(), String.valueOf(gameInfo.getGameID()),
                gameInfo.getPlayerColor());

        return "Game: " + gameInfo.getGameName() + "\n" + boardStr;
    }

    public String makeMove(String[] params) throws Exception {
        if (clientInfo.getState() != ClientState.PLAYING) {
            return "You are not in a game";
        }
        if (params.length != 2) {
            return "Incorrect format \n " + InputStrsMap.userCommandMap.get("move");
        }

        int[][] indexes = new int[][]{getPieceIndex(params[0]), getPieceIndex(params[1])};

        assert indexes[1] != null;
        GameState gameState = GameState.CONTINUING;
        switch (server.checkMove(clientInfo.getAuthToken(), String.valueOf(gameInfo.getGameID()), gameInfo.getPlayerColor(), indexes)) {
            case GAME_OVER:
                return "This game is already over.";
            case WRONG_TURN:
                return "It's not your turn.";
            case WRONG_TEAM:
                return "Please move one of your team's pieces.";
            case INVALID:
                return "Invalid move.";
            case VALID_PROMOTION:
                PieceType promotionPiece = getPromotionPiece();
                // redundant????
                gameState = server.makePromotionMove(clientInfo.getAuthToken(), String.valueOf(gameInfo.getGameID()),
                        gameInfo.getPlayerColor(), indexes, promotionPiece);
                break;
            case VALID:
                gameState = server.makeNormalMove(clientInfo.getAuthToken(), String.valueOf(gameInfo.getGameID()),
                        gameInfo.getPlayerColor(), indexes);
        }

        switch (gameState) {
            case CONTINUING:
                ws.madeMove(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(),
                        gameInfo.getPlayerColor());
                break;
            case WHITE_IN_CHECK:
                ws.inCheck(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(), TeamColor.WHITE);
                break;
            case BLACK_IN_CHECK:
                ws.inCheck(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(), TeamColor.BLACK);
                break;
            case WHITE_IN_CHECKMATE:
                // end game in db back in server workings
                ws.inCheckMate(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(),
                        TeamColor.WHITE);
                break;
            case BLACK_IN_CHECKMATE:
                // end game in db back in server workings
                ws.inCheckMate(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(),
                        TeamColor.BLACK);
                ;
                break;
            case STALEMATE:
                ws.stalemate(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(),
                    TeamColor.BLACK);
                break;
        }
        return "";
    }


    public String validMoveOptions(String[] params) throws Exception {
        if (clientInfo.getState() != ClientState.PLAYING) {
            return "You are not in a game";
        }
        if (params.length != 1) {
            return "Incorrect format \n " + InputStrsMap.userCommandMap.get("options");
        }

        int[] pieceIndex = getPieceIndex(params[0]);
        String highlightBoardStr = server.getValidMoveBoard(clientInfo.getAuthToken(),
                String.valueOf(gameInfo.getGameID()), gameInfo.getPlayerColor(), pieceIndex);

        return "Options:\n" + highlightBoardStr;
    }

    public String pause() {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Not logged in.";
        } else if (clientInfo.getState() != ClientState.PLAYING) {
            return "You are not playing a game.";
        }
        clientInfo.setState(ClientState.LOGGED_IN);
        gameInfo = new ClientGameInfo();

        ws.pause(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername());

        return "Pausing game...";
    }

    public String leaveGame() {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Not logged in.";
        } else if (clientInfo.getState() == ClientState.LOGGED_IN) {
            return "You are not in a game.";
        }

        if (!wantsToDo("leave the game")) {
            return "Did not leave the game.";
        }

        try {
            String resultMsg;
            if (clientInfo.getState() == ClientState.OBSERVING) {
                clientInfo.setState(ClientState.LOGGED_IN);
                gameInfo = new ClientGameInfo();

                resultMsg = "You left the game";
            } else {
                int gameID = gameInfo.getGameID();
                Map<String, Object> result = server.leave(clientInfo.getAuthToken(),
                        new String[]{gameInfo.getPlayerColor().toString(), String.valueOf(gameID)});

                resultMsg = "Left game " + gameInfo.getGameName();
            }
            ws.leave(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername());
            clientInfo.setState(ClientState.LOGGED_IN);
            gameInfo = new ClientGameInfo();

            return resultMsg;
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    public String resign() {
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            return "Not logged in.";
        } else if (clientInfo.getState() != ClientState.PLAYING) {
            return "You are not playing a game.";
        }

        if (!wantsToDo("resign")) {
            return "Did not resign.";
        }

        try {
            server.resign(clientInfo.getAuthToken(), gameInfo.getGameID(), gameInfo.getPlayerColor());
            String msg = "Resigned from game " + gameInfo.getGameName();

            // websocket
            ws.resign(clientInfo.getAuthToken(), gameInfo.getGameID(), clientInfo.getUsername(),
                    gameInfo.getPlayerColor());

            clientInfo.setState(ClientState.LOGGED_IN);
            gameInfo = new ClientGameInfo();

            return msg;
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String quit() {
        stopProg = true;
        return "\nHave a great day!";
    }

    private String clear() throws Exception {
        if (wantsToDo("clear the database")) {
            logout();
            server.clear();
            return "Cleared database.";
        } else {
            return "Did NOT clear the database.";
        }
    }

    private String help() {
        String msg = SET_TEXT_BOLD + "Options:" + SET_TEXT_FAINT + "\n";
        if (clientInfo.getState() == ClientState.LOGGED_OUT) {
            for (String option : new String[]{"login", "register", "list", "quit", "help"}) {
                msg += InputStrsMap.userCommandMap.get(option) + "\n";
            }
        } else if (clientInfo.getState() == ClientState.LOGGED_IN) {
            for (String option : new String[]{"logout", "create", "list", "play", "quit", "help"}) {
                msg += InputStrsMap.userCommandMap.get(option) + "\n";
            }
        } else if (clientInfo.getState() == ClientState.PLAYING) {
            for (String option : new String[]{"board", "options", "move", "pause", "resign", "quit", "help"}) {
                msg += InputStrsMap.userCommandMap.get(option) + "\n";
            }
        } else { // OBSERVING
            for (String option : new String[]{"logout", "board", "leave", "quit", "help"}) {
                msg += InputStrsMap.userCommandMap.get(option) + "\n";
            }
        }

        return msg.replaceFirst("\\R$", "");
    }

    // Helper functions

    private String switchNullToEmptyStr(String str) {
        if (str == null || str.equals("null")) {
            return "";
        } else {
            return str;
        }
    }

    private String switchNullToEmptyObj(Object str) {
        if (str == null) {
            return "";
        } else {
            return str.toString();
        }
    }

    private String formatGameDataStr(String gameName, String whiteUserName, String blackUserName, String winner) {
        String str = "game: " + gameName + "\n" +
                "\tWHITE_PLAYER: " + switchNullToEmptyStr(whiteUserName) + "\n" +
                "\tBLACK_PLAYER: " + switchNullToEmptyStr(blackUserName) + "\n";

        if (!winner.isEmpty()) {
            return str += "\t  winner: " + winner + "\n";
        }

        return str;
    }

    private String gameListToString(ArrayList<Map<String, Object>> gameList) {
        String gameListStr = "";
        int index = 1;
        for (Map<String, Object> gameDataMap : gameList) {
            gameListStr += String.valueOf(index) + ". " +
                    formatGameDataStr(String.valueOf(gameDataMap.get("gameName")),
                            switchNullToEmptyObj(gameDataMap.get("whiteUsername")),
                            switchNullToEmptyObj(gameDataMap.get("blackUsername")),
                            switchNullToEmptyObj(gameDataMap.get("winner"))
                    );
            index++;
        }
        return gameListStr.replaceFirst("\\R$", "");
    }

    private boolean alreadyPlayer(Map<String, Object> gameDataMap, TeamColor playerColor) {
        String username = clientInfo.getUsername();
        return (playerColor == TeamColor.WHITE && username.equals(gameDataMap.get("whiteUsername"))) ||
                (playerColor == TeamColor.BLACK && username.equals(gameDataMap.get("blackUsername")));
    }

    private boolean wantsToDo(String action) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Are you sure you want to " + action + "? (y/n)");

        String line = scanner.nextLine();
        if (line.equalsIgnoreCase("y")) {
            return true;
        } else if (line.equalsIgnoreCase("n")) {
            return false;
        } else { // bad input
            return wantsToDo(action);
        }
    }

    private PieceType getPromotionPiece() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Your pawn is being promoted!\nWhat piece do you want to promote to?\n(Queen - \"q\", Bishop - \"b\", " +
                "Knight - \"k\", Rook - \"r\" >");

        String line = scanner.nextLine();
        if (line.equalsIgnoreCase("q")) {
            return PieceType.QUEEN;
        } else if (line.equalsIgnoreCase("b")) {
            return PieceType.BISHOP;
        } else if (line.equalsIgnoreCase("k")) {
            return PieceType.KNIGHT;
        } else if (line.equalsIgnoreCase("r")) {
            return PieceType.ROOK;
        } else { // bad input
            return getPromotionPiece();
        }
    }

    private int[] getPieceIndex(String positionName) {
        positionName = positionName.toLowerCase(Locale.ROOT);
        String regex = "^[a-h][1-8]$";
        if (!positionName.matches(regex)) {
            return null;
        }

        char[] posChars = positionName.toCharArray();
        int rowIndex = posChars[1] - '0';
        int colIndex = InputStrsMap.rowCharToIntMap.get(posChars[0]);

        return new int[]{rowIndex, colIndex};
    }
}
