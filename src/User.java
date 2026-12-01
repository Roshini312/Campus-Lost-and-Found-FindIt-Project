public class User {
    private int userId;
    private String name, department, email, phone;
    public User(int userId, String name, String department, String email, String phone) {
        this.userId=userId; this.name=name; this.department=department;
        this.email=email; this.phone=phone;
    }
    public User(String name, String department, String email, String phone) {
        this(0,name,department,email,phone);
    }
    public int getUserId(){return userId;}
    public String getName(){return name;}
    public String getDepartment(){return department;}
    public String getEmail(){return email;}
    public String getPhone(){return phone;}
}
