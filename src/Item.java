import java.time.LocalDate;
public class Item {
    private int itemId, userId;
    private String itemName, category, description, location, type, status;
    private LocalDate reportDate;
    public Item(int itemId,int userId,String itemName,String category,String description,
                String location,LocalDate reportDate,String type,String status) {
        this.itemId=itemId; this.userId=userId; this.itemName=itemName; this.category=category;
        this.description=description; this.location=location; this.reportDate=reportDate;
        this.type=type; this.status=status;
    }
    public int getItemId(){return itemId;}
    public int getUserId(){return userId;}
    public String getItemName(){return itemName;}
    public String getCategory(){return category;}
    public String getDescription(){return description;}
    public String getLocation(){return location;}
    public LocalDate getReportDate(){return reportDate;}
    public String getType(){return type;}
    public String getStatus(){return status;}
}
