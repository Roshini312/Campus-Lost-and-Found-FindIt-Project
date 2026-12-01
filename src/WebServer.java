
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;

public class WebServer {

    private static final Path WEB_FOLDER =
        Path.of("web").toAbsolutePath().normalize();

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

       server.createContext("/api/report", WebServer::handleReport);
server.createContext("/api/items", WebServer::handleItems);
server.createContext("/api/return", WebServer::handleReturn);

server.createContext("/uploads", WebServer::serveUploads);
server.createContext("/", WebServer::serveWebsite);

        server.start();

        System.out.println(
            "FindIt website running at http://localhost:8080"
        );
    }

    private static void handleReport(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestMethod().equals("POST")) {
            sendJson(exchange, 405, false, "POST method required.");
            return;
        }

        try {
            String contentType = exchange.getRequestHeaders()
        .getFirst("Content-Type");

if (contentType == null ||
    !contentType.toLowerCase().startsWith("multipart/form-data")) {
    sendJson(exchange, 400, false, "Invalid form format.");
    return;
}

byte[] body;

try (InputStream input = exchange.getRequestBody()) {
    body = input.readAllBytes();
}

           Map<String, String> data = new HashMap<>();

byte[] imageBytes = null;
String imageFileName = "";

String boundary = contentType.substring(
    contentType.indexOf("boundary=") + 9
).trim();

if (boundary.startsWith("\"") && boundary.endsWith("\"")) {
    boundary = boundary.substring(1, boundary.length() - 1);
}

String rawBody = new String(body, StandardCharsets.ISO_8859_1);

String[] parts = rawBody.split(Pattern.quote("--" + boundary));

for (String part : parts) {

    int headerEnd = part.indexOf("\r\n\r\n");

    if (headerEnd < 0) {
        continue;
    }

    String headers = part.substring(0, headerEnd);
    String value = part.substring(headerEnd + 4);

    if (value.endsWith("\r\n")) {
        value = value.substring(0, value.length() - 2);
    }

    Matcher nameMatcher =
        Pattern.compile("name=\"([^\"]+)\"").matcher(headers);

    if (!nameMatcher.find()) {
        continue;
    }

    String fieldName = nameMatcher.group(1);

    Matcher fileMatcher =
        Pattern.compile("filename=\"([^\"]*)\"").matcher(headers);

    if (fileMatcher.find() && !fileMatcher.group(1).isEmpty()) {

        imageFileName = fileMatcher.group(1);

        imageBytes = value.getBytes(StandardCharsets.ISO_8859_1);

    } else {

        byte[] fieldBytes =
            value.getBytes(StandardCharsets.ISO_8859_1);

        data.put(fieldName,
            new String(fieldBytes, StandardCharsets.UTF_8).trim());
    }
}

String name = data.getOrDefault("reporterName", "");
String email = data.getOrDefault("reporterEmail", "");
String phone = data.getOrDefault("reporterPhone", "");
String itemName = data.getOrDefault("itemName", "");
String type = data.getOrDefault("itemType", "").toUpperCase();
String category = data.getOrDefault("itemCategory", "");
String location = data.getOrDefault("itemLocation", "");
String date = data.getOrDefault("itemDate", "");
String description = data.getOrDefault("itemDescription", "");  
            if (name.isEmpty() || email.isEmpty() ||
                phone.isEmpty() || itemName.isEmpty() ||
                category.isEmpty() || location.isEmpty() ||
                date.isEmpty() || description.isEmpty()) {

                sendJson(exchange, 400, false,
                    "Please fill in all required fields.");
                return;
            }

            if (!phone.matches("[0-9]{10}") ||
                !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") ||
                !(type.equals("LOST") || type.equals("FOUND"))) {

                sendJson(exchange, 400, false,
                    "Please check your details and try again.");
                return;
            }

            String imagePath = "";

if (imageBytes != null) {

    if (imageBytes.length > 5 * 1024 * 1024) {
        sendJson(exchange, 400, false, "Image must be smaller than 5 MB.");
        return;
    }

    String extension;

    if (imageBytes.length >= 8 &&
        imageBytes[0] == (byte) 0x89 &&
        imageBytes[1] == 0x50 &&
        imageBytes[2] == 0x4E &&
        imageBytes[3] == 0x47) {

        extension = ".png";

    } else if (imageBytes.length >= 3 &&
        imageBytes[0] == (byte) 0xFF &&
        imageBytes[1] == (byte) 0xD8 &&
        imageBytes[2] == (byte) 0xFF) {

        extension = ".jpg";

    } else if (imageBytes.length >= 6 &&
        new String(imageBytes, 0, 3, StandardCharsets.US_ASCII)
            .equals("GIF")) {

        extension = ".gif";

    } else {
        sendJson(exchange, 400, false, "Only JPG, PNG and GIF images are supported.");
        return;
    }

    if (ImageIO.read(new ByteArrayInputStream(imageBytes)) == null) {
        sendJson(exchange, 400, false, "Invalid image file.");
        return;
    }

    Files.createDirectories(Paths.get("uploads"));

    String savedFileName = UUID.randomUUID() + extension;

    Path savedPath = Paths.get("uploads", savedFileName);

    Files.write(savedPath, imageBytes);

    imagePath = "uploads/" + savedFileName;
}

            Date reportDate = Date.valueOf(date);
            boolean possibleMatchFound = false;

            try (Connection con = DB.getConnection()) {

                int userId;

                String findUser =
                    "SELECT user_id FROM users WHERE email = ?";

                try (PreparedStatement ps =
                        con.prepareStatement(findUser)) {

                    ps.setString(1, email);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            userId = rs.getInt("user_id");
                        } else {
                            String addUser =
                                "INSERT INTO users " +
                                "(name, department, email, phone) " +
                                "VALUES (?, ?, ?, ?)";

                            try (PreparedStatement insert =
                                    con.prepareStatement(
                                        addUser,
                                        Statement.RETURN_GENERATED_KEYS
                                    )) {

                                insert.setString(1, name);
                                insert.setString(2, "Not specified");
                                insert.setString(3, email);
                                insert.setString(4, phone);

                                insert.executeUpdate();

                                try (ResultSet keys =
                                        insert.getGeneratedKeys()) {
                                    keys.next();
                                    userId = keys.getInt(1);
                                }
                            }
                        }
                    }
                }

                String addItem =
    "INSERT INTO items " +
    "(user_id, item_name, category, description, " +
    "location, report_date, type, image_path) " +
    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

                try (PreparedStatement ps =
        con.prepareStatement(
            addItem,
            Statement.RETURN_GENERATED_KEYS
        )) {

                    ps.setInt(1, userId);
                    ps.setString(2, itemName);
                    ps.setString(3, category);
                    ps.setString(4, description);
                    ps.setString(5, location);
                    ps.setDate(6, reportDate);
                    ps.setString(7, type);
ps.setString(8, imagePath);

ps.executeUpdate();

int newItemId = 0;

try (ResultSet keys = ps.getGeneratedKeys()) {
    if (keys.next()) {
        newItemId = keys.getInt(1);
    }
}
String oppositeType = type.equals("LOST") ? "FOUND" : "LOST";

String matchSql =
    "SELECT item_id " +
    "FROM items " +
    "WHERE type = ? " +
    "AND status = 'OPEN' " +
    "AND item_id <> ? " +
    "AND LOWER(TRIM(item_name)) = LOWER(TRIM(?)) " +
    "AND LOWER(TRIM(category)) = LOWER(TRIM(?))";

try (PreparedStatement matchPs = con.prepareStatement(matchSql)) {

    matchPs.setString(1, oppositeType);
    matchPs.setInt(2, newItemId);
    matchPs.setString(3, itemName);
    matchPs.setString(4, category);

    try (ResultSet matches = matchPs.executeQuery()) {

     while (matches.next()) {
    possibleMatchFound = true;

    int matchedItemId = matches.getInt("item_id");

    String updateSql =
        "UPDATE items SET status = 'RETURNED' " +
        "WHERE item_id IN (?, ?)";

    try (PreparedStatement updatePs =
            con.prepareStatement(updateSql)) {
        updatePs.setInt(1, newItemId);
        updatePs.setInt(2, matchedItemId);
        updatePs.executeUpdate();
    }
}
    }
}
                }
            }

            String message;

if (possibleMatchFound) {
    message = "Report saved! A possible matching item was found. Please check it.";
} else {
    message = "Your report has been saved successfully!";
}

sendJson(exchange, 200, true, message);

        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, false, "Invalid date or form data.");
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, false,
                "Could not save the report. Please try again.");
        }
    }

    private static void sendJson(
            HttpExchange exchange, int status,
            boolean success, String message) throws IOException {

        String safeMessage = message.replace("\\", "\\\\")
                                    .replace("\"", "\\\"");

        String response = "{\"success\":" + success +
            ",\"message\":\"" + safeMessage + "\"}";

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static void serveWebsite(HttpExchange exchange)
            throws IOException {

        String requestedPath = exchange.getRequestURI().getPath();

        if (requestedPath.equals("/")) {
            requestedPath = "/index.html";
        }

        Path file = WEB_FOLDER.resolve(
            requestedPath.substring(1)
        ).normalize();

        if (!file.startsWith(WEB_FOLDER) ||
            !Files.exists(file) || Files.isDirectory(file)) {

            byte[] message = "404 - File not found"
                .getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(404, message.length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(message);
            }
            return;
        }

        String contentType = "text/plain";

        if (requestedPath.endsWith(".html")) {
            contentType = "text/html";
        } else if (requestedPath.endsWith(".css")) {
            contentType = "text/css";
        } else if (requestedPath.endsWith(".js")) {
            contentType = "application/javascript";
        }

        byte[] content = Files.readAllBytes(file);

        exchange.getResponseHeaders().set(
            "Content-Type", contentType + "; charset=UTF-8"
        );

        exchange.sendResponseHeaders(200, content.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(content);
        }
    }


private static void handleItems(HttpExchange exchange)
        throws IOException {

    if (!exchange.getRequestMethod().equals("GET")) {
        sendJson(exchange, 405, false, "GET method required.");
        return;
    }

    StringBuilder json = new StringBuilder();
    json.append("{\"success\":true,\"items\":[");

    String sql =
    "SELECT item_id, item_name, type, category, " +
    "location, report_date, description, image_path " +
    "FROM items WHERE status <> 'RETURNED' " +
    "ORDER BY item_id DESC";    

    try (Connection con = DB.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        boolean first = true;

        while (rs.next()) {

            if (!first) {
                json.append(",");
            }

            first = false;

            json.append("{")
                .append("\"id\":").append(rs.getInt("item_id")).append(",")
                .append("\"name\":\"").append(escapeJson(rs.getString("item_name"))).append("\",")
                .append("\"type\":\"").append(escapeJson(rs.getString("type"))).append("\",")
                .append("\"category\":\"").append(escapeJson(rs.getString("category"))).append("\",")
                .append("\"location\":\"").append(escapeJson(rs.getString("location"))).append("\",")
                .append("\"date\":\"").append(rs.getDate("report_date")).append("\",")
                .append("\"description\":\"").append(escapeJson(rs.getString("description"))).append("\",")
.append("\"image\":\"").append(escapeJson(
    rs.getString("image_path") == null ? "" : rs.getString("image_path")
)).append("\"")
.append("}");
        }

        json.append("]}");

        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(200, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }

    } catch (Exception e) {
        e.printStackTrace();
        sendJson(exchange, 500, false, "Could not load items.");
    }
}

private static String escapeJson(String value) {
    if (value == null) return "";
    return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
}

private static void handleReturn(HttpExchange exchange)
        throws IOException {

    if (!exchange.getRequestMethod().equals("POST")) {
        sendJson(exchange, 405, false, "Method not allowed.");
        return;
    }

    String requestBody;

    try (InputStream input = exchange.getRequestBody()) {
        requestBody = new String(
            input.readAllBytes(),
            StandardCharsets.UTF_8
        ).trim();
    }

    int itemId;

    try {
        itemId = Integer.parseInt(requestBody);
    } catch (NumberFormatException e) {
        sendJson(exchange, 400, false, "Invalid item ID.");
        return;
    }

    String sql =
        "UPDATE items SET status = 'RETURNED' " +
        "WHERE item_id = ? AND status <> 'RETURNED'";

    try (Connection conn = DB.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

        ps.setInt(1, itemId);

        int rows = ps.executeUpdate();

        if (rows == 1) {
            sendJson(exchange, 200, true, "Item marked as returned.");
        } else {
            sendJson(exchange, 404, false,
                "Item not found or already returned.");
        }

    } catch (SQLException e) {
        sendJson(exchange, 500, false, "Database error.");
        e.printStackTrace();
    }
}


private static void serveUploads(HttpExchange exchange)
        throws IOException {

    if (!exchange.getRequestMethod().equals("GET")) {
        exchange.sendResponseHeaders(405, -1);
        return;
    }

    String fileName = exchange.getRequestURI().getPath()
            .substring("/uploads/".length());

    if (fileName.isEmpty() ||
        !fileName.matches("[a-fA-F0-9-]+\\.(jpg|png|gif)")) {
        exchange.sendResponseHeaders(400, -1);
        return;
    }

    Path filePath = Paths.get("uploads", fileName)
            .toAbsolutePath().normalize();

    Path uploadFolder = Paths.get("uploads")
            .toAbsolutePath().normalize();

    if (!filePath.startsWith(uploadFolder) ||
        !Files.exists(filePath)) {
        exchange.sendResponseHeaders(404, -1);
        return;
    }

    String contentType = Files.probeContentType(filePath);

    if (contentType == null) {
        contentType = "application/octet-stream";
    }

    byte[] image = Files.readAllBytes(filePath);

    exchange.getResponseHeaders().set("Content-Type", contentType);
    exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");

    exchange.sendResponseHeaders(200, image.length);

    try (OutputStream output = exchange.getResponseBody()) {
        output.write(image);
    }
}
}
