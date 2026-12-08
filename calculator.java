import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class calculator {
    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                calculate(exchange);
            } else {
                sendHtml(exchange, null);
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("Calculator is running at http://localhost:" + port);
    }

    private static void calculate(HttpExchange exchange) throws IOException {
        Map<String, String> values = parseForm(readBody(exchange));
        String number1Text = values.getOrDefault("number1", "");
        String number2Text = values.getOrDefault("number2", "");
        String operation = values.getOrDefault("operation", "");
        String result;

        try {
            double number1 = Double.parseDouble(number1Text);
            double number2 = Double.parseDouble(number2Text);
            double answer;

            switch (operation) {
                case "+":
                    answer = number1 + number2;
                    break;
                case "-":
                    answer = number1 - number2;
                    break;
                case "*":
                    answer = number1 * number2;
                    break;
                case "/":
                    if (number2 == 0) {
                        throw new ArithmeticException();
                    }
                    answer = number1 / number2;
                    break;
                default:
                    result = "Please choose an operation.";
                    sendHtml(exchange, result);
                    return;
            }

            result = formatAnswer(answer);
        } catch (NumberFormatException exception) {
            result = "Please enter valid numbers.";
        } catch (ArithmeticException exception) {
            result = "Cannot divide by zero.";
        }

        sendHtml(exchange, result);
    }

    private static String formatAnswer(double answer) {
        if (answer == Math.rint(answer)) {
            return String.format("%.0f", answer);
        }
        return String.format("%.10g", answer);
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> values = new HashMap<>();

        for (String part : body.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2) {
                String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
                String value = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
                values.put(key, value);
            }
        }
        return values;
    }

    private static void sendHtml(HttpExchange exchange, String result) throws IOException {
        String resultHtml = result == null
                ? ""
                : "<div class=\"result\"><strong>Result:</strong> " + escapeHtml(result) + "</div>";

        String html = "<!DOCTYPE html>"
                + "<html lang=\"en\">"
                + "<head>"
                + "<meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>Java Calculator</title>"
                + "<style>"
                + "body{font-family:Arial,sans-serif;background:#eef2ff;margin:0;min-height:100vh;"
                + "display:grid;place-items:center}"
                + ".calculator{width:min(360px,calc(100% - 40px));background:white;padding:28px;"
                + "border-radius:16px;box-shadow:0 10px 30px rgba(0,0,0,.12)}"
                + "h1{text-align:center;margin-top:0;color:#312e81}"
                + ".row{display:flex;gap:10px;margin:12px 0}"
                + "input,select,button{box-sizing:border-box;font-size:16px;padding:12px;border-radius:8px;"
                + "border:1px solid #cbd5e1}"
                + "input{width:100%}select{width:100px}button{width:100%;background:#4f46e5;"
                + "color:white;border:none;font-weight:bold;cursor:pointer}"
                + "button:hover{background:#3730a3}.result{margin-top:16px;padding:12px;"
                + "background:#ecfdf5;border:1px solid #a7f3d0;border-radius:8px;color:#065f46}"
                + "</style>"
                + "</head>"
                + "<body>"
                + "<main class=\"calculator\">"
                + "<h1>Calculator</h1>"
                + "<form method=\"post\">"
                + "<div class=\"row\"><input type=\"number\" name=\"number1\" step=\"any\" placeholder=\"First number\" required></div>"
                + "<div class=\"row\"><select name=\"operation\" required>"
                + "<option value=\"+\">+</option><option value=\"-\">-</option>"
                + "<option value=\"*\">*</option><option value=\"/\">/</option>"
                + "</select></div>"
                + "<div class=\"row\"><input type=\"number\" name=\"number2\" step=\"any\" placeholder=\"Second number\" required></div>"
                + "<button type=\"submit\">Calculate</button>"
                + "</form>"
                + resultHtml
                + "</main>"
                + "</body>"
                + "</html>";

        byte[] response = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, response.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}