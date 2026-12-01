import java.io.FileInputStream;
import java.io.IOException;
import java.sql.*;
import java.util.Properties;

public final class DB {
    private static final Properties P = new Properties();
    static {
        try (FileInputStream in = new FileInputStream("db.properties")) { P.load(in); }
        catch (IOException e) { throw new RuntimeException("Cannot read db.properties", e); }
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) { throw new RuntimeException("MySQL Connector/J missing."); }
    }
    private DB() {}
    public static Connection getConnection() throws SQLException {
        String url = "jdbc:mysql://" + P.getProperty("host") + ":" + P.getProperty("port") +
                     "/" + P.getProperty("database") + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        return DriverManager.getConnection(url, P.getProperty("user"), P.getProperty("password"));
    }
}
