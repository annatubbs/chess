package websocket.messages;

import chess.ChessGame;
import com.google.gson.Gson;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {
    ServerMessageType serverMessageType;
    String message;
    ChessGame game;
    String errorMessage;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION
    }

    public ServerMessage(ServerMessageType serverMessageType, String message) {
        this.serverMessageType = serverMessageType;
        this.game = null;

        if (serverMessageType == ServerMessageType.ERROR) {
            this.message = null;
            this.errorMessage = message;
        } else {
            this.message = message;
            this.errorMessage = null;
        }
    }

    public ServerMessage(ServerMessageType serverMessageType, ChessGame game) {
        this.serverMessageType = serverMessageType;
        this.message = null;
        this.game = game;
        this.errorMessage = null;
    }

    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    public String getMessage() {
        String msg = new Gson().toJson(message).replace("\"", "");
        if (msg.equals("null")) {
            return "";
        }
        return msg;
    }

    public String getErrorMessage() {
        return this.errorMessage;
    }

    public ChessGame getGame() {
        return game;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }

    @Override
    public String toString() {
        return new Gson().toJson(this);
    }
}
