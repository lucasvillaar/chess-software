package es.ulpgc.is2.chess.backend.infrastructure.web;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record Route(String method, Pattern path, int successStatus, Handler handler) {

    interface Handler {
        Object handle(HttpExchange exchange, String roomId) throws IOException;
    }

    /** The template may contain a single {roomId} placeholder. */
    static Route of(String method, String template, int successStatus, Handler handler) {
        return new Route(method, Pattern.compile(template.replace("{roomId}", "([^/]+)")), successStatus, handler);
    }

    boolean matchesPath(String requestPath) {
        return path.matcher(requestPath).matches();
    }

    boolean matchesMethod(String requestMethod) {
        return method.equalsIgnoreCase(requestMethod);
    }

    Object invoke(HttpExchange exchange, String requestPath) throws IOException {
        Matcher matcher = path.matcher(requestPath);
        String roomId = matcher.matches() && matcher.groupCount() > 0 ? matcher.group(1) : null;
        return handler.handle(exchange, roomId);
    }
}
