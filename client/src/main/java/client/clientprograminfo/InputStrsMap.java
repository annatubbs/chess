package client.clientprograminfo;

import java.util.Map;

public class InputStrsMap {
    private InputStrsMap() {
    }

    public static final Map<String, String> USER_COMMAND_MAP = Map.ofEntries(
            Map.entry("login", "Login as an existing user: \"login\" <USERNAME> <PASSWORD>"),
            Map.entry("register", "Register as a new user: \"register\" <USERNAME> <PASSWORD> <EMAIL>"),
            Map.entry("logout", "Logout: \"logout\""),
            Map.entry("create", "Create game: \"create\" <GAMENAME>"),
            Map.entry("list", "List all games: \"list\""),
            Map.entry("play", "Play game: \"play\" <PLAYERCOLOR:black/white> <GAMEID> "),
            Map.entry("observe", "Observe a game: \"observe\" <GAMEID>"),
            Map.entry("board", "Render chess board: \"board\""),
            Map.entry("options", "See the valid move options: \"options\" <PIECESQUARE>"),
            Map.entry("move", "Make a move: \"move\" <STARTSQUARE> <ENDSQUARE>"),
            Map.entry("pause", "Pause game: \"pause\""),
            Map.entry("leave", "Leave game: \"leave\""),
            Map.entry("resign", "Resign game: \"resign\""),
            Map.entry("quit", "Quit: \"quit\""),
            Map.entry("help", "Help: \"help\""));

    public static final Map<Character, Integer> ROW_CHAR_TO_INT_MAP = Map.of('a', 1, 'b', 2, 'c', 3,
            'd', 4, 'e', 5, 'f', 6, 'g', 7, 'h', 8);

}
