import java.sql.*;
import java.time.LocalDate;
import java.util.Scanner;

public class Main {
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("\n========================================");
        System.out.println("       CAMPUS LOST & FOUND");
        System.out.println("========================================");
        try (Connection c = DB.getConnection()) {
            System.out.println("Database connection successful.");
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
            System.out.println("Run setup.sql and check db.properties.");
            return;
        }

        while (true) {
            System.out.println("\n1. Register User");
            System.out.println("2. Report Lost Item");
            System.out.println("3. Report Found Item");
            System.out.println("4. View Lost Items");
            System.out.println("5. View Found Items");
            System.out.println("6. Search Items");
            System.out.println("7. Find Possible Matches");
            System.out.println("8. Claim Item");
            System.out.println("9. Update Item Status");
            System.out.println("10. Delete Item");
            System.out.println("0. Exit");
            System.out.print("Choose: ");
            String choice=sc.nextLine().trim();
            try {
                switch(choice) {
                    case "1" -> registerUser();
                    case "2" -> reportItem("LOST");
                    case "3" -> reportItem("FOUND");
                    case "4" -> listItems("LOST");
                    case "5" -> listItems("FOUND");
                    case "6" -> search();
                    case "7" -> matches();
                    case "8" -> claim();
                    case "9" -> updateStatus();
                    case "10" -> deleteItem();
                    case "0" -> { System.out.println("Goodbye!"); return; }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (SQLException | RuntimeException e) {
                System.out.println("Operation failed: " + e.getMessage());
            }
        }
    }

    static void registerUser() throws SQLException {
        System.out.print("Name: "); String n=sc.nextLine();
        System.out.print("Department: "); String d=sc.nextLine();
        System.out.print("Email: "); String e=sc.nextLine();
        System.out.print("Phone: "); String p=sc.nextLine();
        String sql="INSERT INTO users(name,department,email,phone) VALUES(?,?,?,?)";
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1,n); ps.setString(2,d); ps.setString(3,e); ps.setString(4,p); ps.executeUpdate();
            try(ResultSet r=ps.getGeneratedKeys()) { if(r.next()) System.out.println("User ID: "+r.getInt(1)); }
        }
    }

    static int ensureUser() throws SQLException {
        System.out.print("User ID (enter 0 to register): ");
        int id=Integer.parseInt(sc.nextLine());
        if(id!=0) return id;
        registerUser();
        System.out.print("Enter the new User ID: ");
        return Integer.parseInt(sc.nextLine());
    }

    static void reportItem(String type) throws SQLException {
        int uid=ensureUser();
        System.out.print("Item name: "); String name=sc.nextLine();
        System.out.print("Category: "); String cat=sc.nextLine();
        System.out.print("Description: "); String desc=sc.nextLine();
        System.out.print("Location: "); String loc=sc.nextLine();
        System.out.print("Date YYYY-MM-DD (blank=today): "); String ds=sc.nextLine();
        LocalDate date=ds.isBlank()?LocalDate.now():LocalDate.parse(ds);

        String sql="INSERT INTO items(user_id,item_name,category,description,location,report_date,type) VALUES(?,?,?,?,?,?,?)";
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1,uid); ps.setString(2,name); ps.setString(3,cat); ps.setString(4,desc);
            ps.setString(5,loc); ps.setDate(6,Date.valueOf(date)); ps.setString(7,type); ps.executeUpdate();
            try(ResultSet r=ps.getGeneratedKeys()) { if(r.next()) System.out.println("Report created. Item ID: "+r.getInt(1)); }
        }
    }

    static void listItems(String type) throws SQLException {
        String sql="SELECT i.item_id,i.item_name,i.category,i.location,i.report_date,i.status,u.name " +
                   "FROM items i JOIN users u ON i.user_id=u.user_id WHERE i.type=? ORDER BY i.item_id DESC";
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1,type);
            try(ResultSet r=ps.executeQuery()) {
                System.out.println("\nID | Item | Category | Location | Date | Status | Reporter");
                boolean any=false;
                while(r.next()) {
                    any=true;
                    System.out.printf("%d | %s | %s | %s | %s | %s | %s%n",
                      r.getInt(1),r.getString(2),r.getString(3),r.getString(4),
                      r.getDate(5),r.getString(6),r.getString(7));
                }
                if(!any) System.out.println("No records.");
            }
        }
    }

    static void search() throws SQLException {
        System.out.print("Keyword: "); String q=sc.nextLine();
        String sql="SELECT item_id,item_name,category,location,type,status FROM items " +
                   "WHERE item_name LIKE ? OR category LIKE ? OR location LIKE ? OR description LIKE ?";
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            String x="%"+q+"%";
            for(int i=1;i<=4;i++) ps.setString(i,x);
            try(ResultSet r=ps.executeQuery()) {
                boolean any=false;
                while(r.next()) {
                    any=true;
                    System.out.printf("#%d | %s | %s | %s | %s | %s%n",
                      r.getInt(1),r.getString(2),r.getString(3),r.getString(4),
                      r.getString(5),r.getString(6));
                }
                if(!any) System.out.println("No matching items.");
            }
        }
    }

    static void matches() throws SQLException {
        String sql="SELECT l.item_id,l.item_name,f.item_id,f.item_name FROM items l " +
                   "JOIN items f ON l.type='LOST' AND f.type='FOUND' " +
                   "AND LOWER(l.item_name)=LOWER(f.item_name) " +
                   "AND LOWER(l.category)=LOWER(f.category) " +
                   "AND LOWER(l.location)=LOWER(f.location) " +
                   "WHERE l.status='OPEN' AND f.status='OPEN'";
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement(sql); ResultSet r=ps.executeQuery()) {
            boolean any=false;
            while(r.next()) {
                any=true;
                System.out.printf("Possible match: Lost #%d (%s) <-> Found #%d (%s)%n",
                  r.getInt(1),r.getString(2),r.getInt(3),r.getString(4));
            }
            if(!any) System.out.println("No exact matches found.");
        }
    }

    static void claim() throws SQLException {
        System.out.print("Item ID: "); int item=Integer.parseInt(sc.nextLine());
        System.out.print("Claimant User ID: "); int user=Integer.parseInt(sc.nextLine());
        String sql="INSERT INTO claims(item_id,claimant_id,claim_date) VALUES(?,?,?)";
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setInt(1,item); ps.setInt(2,user); ps.setDate(3,Date.valueOf(LocalDate.now()));
            ps.executeUpdate(); System.out.println("Claim submitted.");
        }
    }

    static void updateStatus() throws SQLException {
        System.out.print("Item ID: "); int id=Integer.parseInt(sc.nextLine());
        System.out.print("Status (OPEN/MATCHED/RETURNED): "); String s=sc.nextLine().toUpperCase();
        if(!s.equals("OPEN")&&!s.equals("MATCHED")&&!s.equals("RETURNED")) {
            System.out.println("Invalid status."); return;
        }
        try(Connection c=DB.getConnection(); PreparedStatement ps=c.prepareStatement("UPDATE items SET status=? WHERE item_id=?")) {
            ps.setString(1,s); ps.setInt(2,id);
            System.out.println(ps.executeUpdate()>0?"Updated.":"Item not found.");
        }
    }

    static void deleteItem() throws SQLException {
        System.out.print("Item ID: "); int id=Integer.parseInt(sc.nextLine());
        try(Connection c=DB.getConnection()) {
            try(PreparedStatement p=c.prepareStatement("DELETE FROM claims WHERE item_id=?")) {
                p.setInt(1,id); p.executeUpdate();
            }
            try(PreparedStatement p=c.prepareStatement("DELETE FROM items WHERE item_id=?")) {
                p.setInt(1,id);
                System.out.println(p.executeUpdate()>0?"Deleted.":"Item not found.");
            }
        }
    }
}
