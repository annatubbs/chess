package datatransfer;

import chess.ChessGame;
import dataaccess.DataAccessException;
import dataobject.GameData;
import dataobject.AuthData;
import dataobject.UserData;

import java.util.HashMap;
import java.util.TreeSet;

public class MemoryDataTransfer implements DataTransfer {
    private HashMap<String, AuthData> authDataMap; // authToken: username
    private HashMap<String, UserData> userDataMap; // Username: password, email
    private HashMap<Integer, GameData> gameDataMap;
    private HashMap<Integer, ChessGame> gameMap;

    public MemoryDataTransfer() {
        authDataMap = new HashMap<>();
        userDataMap = new HashMap<>();
        gameDataMap = new HashMap<>();
        gameMap = new HashMap<>();
    }

    // Authorization Methods
    public boolean containsAuth(String authToken) throws DataAccessException {
        try {
            return authDataMap.containsKey(authToken);
        } catch (Exception e) {
            throw new DataAccessException("Error: " + e.getMessage());
        }
    }

    public AuthData getAuth(String authToken) throws DataAccessException {
        try {
            return authDataMap.get(authToken);
        } catch (Exception e) {
            throw new DataAccessException("Error: " + e.getMessage());
        }
    }

    public void addAuth(AuthData authData) throws DataAccessException {
        try {
            authDataMap.put(authData.getAuthToken(), authData);
        } catch (Exception e) {
            throw new DataAccessException("Error: " + e.getMessage());
        }
    }

    public void removeAuth(String authToken) throws DataAccessException {
        try {
            authDataMap.remove(authToken);
        } catch (Exception e) {
            throw new DataAccessException("Error: " + e.getMessage());
        }
    }

    // User Methods
    public boolean containsUsername(String username) throws DataAccessException {
        try {
            return userDataMap.containsKey(username);
        } catch (Exception e) {
            throw new DataAccessException("Error: " + e.getMessage());
        }
    }

    public UserData getUser(String username) throws DataAccessException {
        try {
            return userDataMap.get(username);
        } catch (Exception e) {
            throw new DataAccessException("Error: " + e.getMessage());
        }
    }

    public void addUser(UserData userData) throws DataAccessException {
        try {
            userDataMap.put(userData.getUsername(), userData);
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }

    // Data Methods
    public void clearData() throws DataAccessException {
        try {
            authDataMap = new HashMap<>();
            userDataMap = new HashMap<>();
            gameDataMap = new HashMap<>();
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }

    public boolean containsGameID(int gameID) throws DataAccessException {
        try {
            return gameDataMap.containsKey(gameID);
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }

    public TreeSet<Integer> getGameIDKeySet() throws DataAccessException {
        try {
            return new TreeSet<>(gameDataMap.keySet());
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }

    public GameData getGameData(int gameID) throws DataAccessException {
        try {
            return gameDataMap.get(gameID);
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }

    public ChessGame getGame(int gameID) throws DataAccessException {
        return gameMap.get(gameID);
    }

    public void addGameData(GameData gameData) throws DataAccessException {
        try {
            gameDataMap.put(gameData.getGameID(), gameData);
            gameMap.put(gameData.getGameID(), gameData.getChessGame());
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }

    public void updateGameData(GameData gameData) throws DataAccessException {
        try {
            gameDataMap.put(gameData.getGameID(), gameData);
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage());
        }
    }
}
