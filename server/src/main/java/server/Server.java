package server;

import chess.*;
import com.google.gson.*;
import dataaccess.*;
import datatransfer.DataTransfer;
import datatransfer.SQLDataTransfer;
import handlers.GameHandler;
import handlers.UserHandler;
import io.javalin.*;
import io.javalin.http.Context;
import server.websocket.WebSocketHandler;
import services.*;

import handlers.Handler;

import java.util.HashMap;
import java.util.Map;


public class Server {

    private final UserHandler userHandler;
    private final GameHandler gameHandler;
    private final WebSocketHandler webSocketHandler;
    private final Javalin javalin;

    public Server() throws RuntimeException {
        try {
            DataTransfer dataTransfer = new SQLDataTransfer();
            DataAccess dataAccess = new DataAccess(dataTransfer);
            Service service = new Service(dataAccess);
            Handler handler = new Handler(service);
            userHandler = handler.getUserHandler();
            gameHandler = handler.getGameHandler();
            webSocketHandler = new WebSocketHandler(dataAccess, service);

            javalin = Javalin.create(config -> config.staticFiles.add("web"));

            // each request takes url path and handler
            javalin.post("/user", this::register);
            javalin.post("/session", this::login);
            javalin.delete("/session", this::logout);
            javalin.get("/game", this::listGames);
            javalin.post("/game", this::createGame);
            javalin.get("/image", this::getGame);
            javalin.put("/game", this::joinGame);
            javalin.put("/gamePlay", this::makeMove);
            javalin.put("/leaveGame", this::leaveGame);
            javalin.put("/endGame", this::endGame);
            javalin.delete("/db", this::clearDb);
            javalin.ws("/ws", ws -> {
                ws.onConnect(webSocketHandler);
                ws.onMessage(webSocketHandler);
                ws.onClose(webSocketHandler);
            });

        } catch (Exception e) {
            throw new RuntimeException("Error starting server: " + e.getMessage());
        }
    }


    private void register(Context ctx) throws Exception { // username, password, email
        try {
            HashMap<String, Object> resultMap = userHandler.register(ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (AlreadyTakenException e) {
            ctx.status(403);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void login(Context ctx) throws Exception { // username, password
        try {
            HashMap<String, Object> resultMap = userHandler.login(ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void logout(Context ctx) throws Exception { // authToken
        try {
            HashMap<String, String> resultMap = userHandler.logout(ctx.header("Authorization"));

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void listGames(Context ctx) throws Exception { // authToken
        try {
            HashMap<String, Object> resultMap = gameHandler.listGames(ctx.header("Authorization"));

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void createGame(Context ctx) throws Exception { // authToken, gameName
        try {
            HashMap<String, Object> resultMap = gameHandler.createGame(ctx.header("Authorization"), ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void getGame(Context ctx) throws Exception { // authToken, playerColor, gameID // make classes here
        try {
            ChessGame game = gameHandler.getGame(ctx.header("Authorization"), ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(game));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", e.getMessage())));
        } catch (AlreadyTakenException e) {
            ctx.status(403);
            ctx.json(new Gson().toJson(Map.of("message", e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void joinGame(Context ctx) throws Exception { // authToken, playerColor, gameID // make classes here
        try {
            HashMap<String, Object> resultMap = gameHandler.joinGame(ctx.header("Authorization"), ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (AlreadyTakenException e) {
            ctx.status(403);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void makeMove(Context ctx) throws Exception {
        try {
            ChessGame resultGame = gameHandler.makeMove(ctx.header("Authorization"), ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultGame));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void leaveGame(Context ctx) throws Exception {
        try {
            HashMap<String, Object> resultMap = gameHandler.leaveGame(ctx.header("Authorization"), ctx.body());

            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(resultMap));
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error leaving game: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error leaving game: " + e.getMessage())));
        } catch (AlreadyTakenException e) {
            ctx.status(403);
            ctx.json(new Gson().toJson(Map.of("message", "Error leaving game: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void endGame(Context ctx) throws Exception {
        try {
            gameHandler.endGame(ctx.header("Authorization"), ctx.body());

            ctx.status(200);
        } catch (BadRequestException e) {
            ctx.status(400);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (UnauthorizedException e) {
            ctx.status(401);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (AlreadyTakenException e) {
            ctx.status(403);
            ctx.json(new Gson().toJson(Map.of("message", "Error: " + e.getMessage())));
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    private void clearDb(Context ctx) throws Exception {
        try {
            gameHandler.clear();
            ctx.status(200);
        } catch (DataAccessException e) {
            ctx.status(500);
            ctx.json(new Gson().toJson(Map.of("message", "Error: Data access error.")));
        }
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
