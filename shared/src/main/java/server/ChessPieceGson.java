package server;

import chess.*;
import com.google.gson.*;

public class ChessPieceGson {
    private Gson gson;

    public ChessPieceGson() {
        gson = new GsonBuilder()
                .registerTypeAdapter(ChessPiece.class, (JsonDeserializer<ChessPiece>)
                        (json, type, context) -> {
                            JsonObject object = json.getAsJsonObject();

                            String pieceType = object.get("type").getAsString();
                            return switch (pieceType) {
                                case "PAWN" -> context.deserialize(json, Pawn.class);
                                case "ROOK" -> context.deserialize(json, Rook.class);
                                case "KNIGHT" -> context.deserialize(json, Knight.class);
                                case "BISHOP" -> context.deserialize(json, Bishop.class);
                                case "KING" -> context.deserialize(json, King.class);
                                case "QUEEN" -> context.deserialize(json, Queen.class);
                                default -> throw new JsonParseException("Error in data conversion.");
                            };
                        }).create();
    }

    public <T> T fromJson(String body, Class<T> returnType) {
        return gson.fromJson(body, returnType);
    }
}
