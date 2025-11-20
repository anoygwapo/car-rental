package main;

import config.config;
import java.util.Scanner;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class main {

    public static void viewCars(config db) {
        String qry = "SELECT * FROM car_table";
        String[] headers = {"Car ID", "Model", "Type", "Year", "Status", "Price/Day"};
        String[] cols = {"car_id", "car_model", "car_type", "car_year", "car_status", "car_price"};
        db.viewRecords(qry, headers, cols);
    }

    public static void viewAvailableCars(config db) {
        String qry = "SELECT car_id, car_model, car_type, car_year, car_price " +
                     "FROM car_table WHERE car_status = 'Available'";
        String[] headers = {"Car ID", "Model", "Type", "Year", "Price/Day"};
        String[] cols = {"car_id", "car_model", "car_type", "car_year", "car_price"};
        db.viewRecords(qry, headers, cols);
    }

    public static void viewRentals(config db) {
        String qry = "SELECT r.rental_id, r.customer_id, r.car_id, c.car_model, " +
                     "r.start_date, r.end_date, r.total_cost, r.rental_status " +
                     "FROM rental_table r " +
                     "JOIN car_table c ON r.car_id = c.car_id " +
                     "ORDER BY r.start_date DESC";
        String[] headers = {"Rental ID", "Customer ID", "Car ID", "Model", "Start", "End", "Total Cost", "Status"};
        String[] cols = {"rental_id", "customer_id", "car_id", "car_model", "start_date", "end_date", "total_cost", "rental_status"};
        db.viewRecords(qry, headers, cols);
    }

    public static void main(String[] args) {
        Scanner scan = new Scanner(System.in);
        config db = new config();
        db.connectDB();

        int choice;
        char cont;

        do {
            System.out.println("\n===== CAR RENTAL SYSTEM =====");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.print("Enter choice: ");
            choice = scan.nextInt();
            scan.nextLine(); // Clear buffer

            switch (choice) {
                case 1:
                    System.out.print("Enter Email: ");
                    String em = scan.nextLine().trim();
                    System.out.print("Enter Password: ");
                    String pw = scan.nextLine().trim();
                    String hashed = db.hashPassword(pw);

                    String qry = "SELECT * FROM tbl_user WHERE u_email = ? AND u_pass = ?";
                    List<Map<String, Object>> res = db.fetchRecords(qry, em, hashed);

                    if (res.isEmpty()) {
                        System.out.println("❌ Invalid Credentials");
                    } else {
                        Map<String, Object> user = res.get(0);
                        String status = user.get("u_status").toString();
                        String type = user.get("u_type").toString();

                        if (status.equals("Pending")) {
                            System.out.println("⚠️ Account is still pending for Admin approval.");
                        } else {
                            System.out.println("✅ Login Successful! Welcome, " + user.get("u_name"));
                            if (type.equals("Admin")) {
                                adminMenu(scan, db);
                            } else if (type.equals("Staff")) {
                                staffMenu(scan, db, user);
                            } else if (type.equals("Customer")) {
                                customerMenu(scan, db, user);
                            }
                        }
                    }
                    break;

                case 2:
                    System.out.print("Enter Name: ");
                    String name = scan.nextLine().trim();
                    if (name.isEmpty()) {
                        System.out.println("❌ Name cannot be empty.");
                        break;
                    }

                    System.out.print("Enter Email: ");
                    String email = scan.nextLine().trim();

                    String checkQry = "SELECT * FROM tbl_user WHERE u_email = ?";
                    List<Map<String, Object>> chk = db.fetchRecords(checkQry, email);
                    if (!chk.isEmpty()) {
                        System.out.println("❌ Email already exists.");
                        break;
                    }

                    System.out.println("Select User Type: ");
                    System.out.println("1. Admin");
                    System.out.println("2. Staff");
                    System.out.println("3. Customer");
                    System.out.print("Choice: ");
                    int t = scan.nextInt();
                    scan.nextLine();

                    String type = (t == 1) ? "Admin" : (t == 2) ? "Staff" : "Customer";
                    String status = (type.equals("Admin")) ? "Approved" : "Pending";

                    System.out.print("Enter Password: ");
                    String pass = scan.nextLine().trim();
                    String hashPassed = db.hashPassword(pass);

                    String sql = "INSERT INTO tbl_user (u_name, u_email, u_type, u_status, u_pass) VALUES (?, ?, ?, ?, ?)";
                    db.addRecord(sql, name, email, type, status, hashPassed);

                    System.out.println("✅ Registration Successful. " +
                            (status.equals("Pending") ? "Wait for Admin Approval." : "You may now log in."));
                    break;

                case 3:
                    System.out.println("Thank you for using Car Rental System. Goodbye!");
                    db.closeConnection();
                    System.exit(0);
                    break;

                default:
                    System.out.println("Invalid choice!");
            }

            System.out.print("\nDo you want to continue? (Y/N): ");
            String input = scan.nextLine().trim();
            cont = input.isEmpty() ? 'N' : input.charAt(0);

        } while (cont == 'Y' || cont == 'y');

        db.closeConnection();
    }

    // ================= ADMIN DASHBOARD =================
    public static void adminMenu(Scanner scan, config db) {
        int choice;
        do {
            System.out.println("\n===== ADMIN DASHBOARD =====");
            System.out.println("1. Approve User Accounts");
            System.out.println("2. View All Cars");
            System.out.println("3. Add Car");
            System.out.println("4. Delete Car");
            System.out.println("5. View All Rentals");
            System.out.println("6. Logout");
            System.out.print("Enter choice: ");
            choice = scan.nextInt();
            scan.nextLine();

            switch (choice) {
                case 1:
                    System.out.println("\n=== PENDING ACCOUNTS ===");
                    String qry = "SELECT u_id, u_name, u_email, u_type FROM tbl_user WHERE u_status = 'Pending'";
                    String[] hdr = {"User ID", "Name", "Email", "Type"};
                    String[] col = {"u_id", "u_name", "u_email", "u_type"};
                    db.viewRecords(qry, hdr, col);

                    System.out.print("Enter User ID to Approve (0 to cancel): ");
                    int id = scan.nextInt();
                    scan.nextLine();
                    if (id != 0) {
                        String upd = "UPDATE tbl_user SET u_status = 'Approved' WHERE u_id = ?";
                        db.updateRecord(upd, id);
                        System.out.println("✅ Account Approved Successfully!");
                    }
                    break;

                case 2:
                    viewCars(db);
                    break;

                case 3:
                    System.out.println("=== ADD NEW CAR ===");
                    System.out.print("Car Model: ");
                    String model = scan.nextLine();
                    System.out.print("Type (e.g., Sedan, SUV, Truck): ");
                    String type = scan.nextLine();
                    System.out.print("Year: ");
                    int year = scan.nextInt();
                    System.out.print("Price per Day: ");
                    double price = scan.nextDouble();
                    scan.nextLine();

                    String sql = "INSERT INTO car_table (car_model, car_type, car_year, car_status, car_price) VALUES (?, ?, ?, 'Available', ?)";
                    db.addRecord(sql, model, type, year, price);
                    System.out.println("✅ Car added successfully! Status: Available");
                    break;

                case 4:
                    viewCars(db);
                    System.out.print("Enter Car ID to Delete: ");
                    int carId = scan.nextInt();
                    scan.nextLine();
                    String del = "DELETE FROM car_table WHERE car_id = ?";
                    db.deleteRecord(del, carId);
                    System.out.println("✅ Car Deleted!");
                    break;

                case 5:
                    viewRentals(db);
                    break;

                case 6:
                    System.out.println("Logging out...");
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        } while (true);
    }

    // ================= STAFF DASHBOARD =================
    public static void staffMenu(Scanner scan, config db, Map<String, Object> user) {
        int choice;
        do {
            System.out.println("\n===== STAFF DASHBOARD =====");
            System.out.println("1. View All Cars");
            System.out.println("2. Update Car Status");
            System.out.println("3. View All Rentals");
            System.out.println("4. Logout");
            System.out.print("Enter choice: ");
            choice = scan.nextInt();
            scan.nextLine();

            switch (choice) {
                case 1:
                    viewCars(db);
                    break;

                case 2:
                    viewCars(db);
                    System.out.print("Enter Car ID to Update: ");
                    int carId = scan.nextInt();
                    scan.nextLine();
                    System.out.print("New Status (Available/Rented/Maintenance): ");
                    String newStatus = scan.nextLine().trim();

                    String sql = "UPDATE car_table SET car_status = ? WHERE car_id = ?";
                    db.updateRecord(sql, newStatus, carId);
                    System.out.println("✅ Car Status Updated to: " + newStatus);
                    break;

                case 3:
                    viewRentals(db);
                    break;

                case 4:
                    System.out.println("Logging out...");
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        } while (true);
    }

    // ============== CUSTOMER DASHBOARD ==============
    public static void customerMenu(Scanner scan, config db, Map<String, Object> user) {
        int choice;
        Object customerId = user.get("u_id");

        do {
            System.out.println("\n===== CUSTOMER DASHBOARD =====");
            System.out.println("1. View Available Cars");
            System.out.println("2. Rent a Car");
            System.out.println("3. View My Rentals");
            System.out.println("4. Logout");
            System.out.print("Enter choice: ");
            choice = scan.nextInt();
            scan.nextLine();

            switch (choice) {
                case 1:
                    System.out.println("=== AVAILABLE CARS FOR RENT ===");
                    viewAvailableCars(db);
                    break;

                case 2:
                    System.out.println("=== RENT A CAR ===");
                    viewAvailableCars(db);

                    System.out.print("Enter Car ID to Rent: ");
                    int carId = scan.nextInt();
                    scan.nextLine();

                    LocalDate startDate = null;
                    LocalDate endDate = null;
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

                    try {
                        System.out.print("Enter Start Date (YYYY-MM-DD): ");
                        startDate = LocalDate.parse(scan.nextLine().trim(), formatter);
                        System.out.print("Enter End Date (YYYY-MM-DD): ");
                        endDate = LocalDate.parse(scan.nextLine().trim(), formatter);

                        if (endDate.isBefore(startDate)) {
                            System.out.println("❌ End date cannot be before start date!");
                            break;
                        }
                    } catch (DateTimeParseException e) {
                        System.out.println("❌ Invalid date format! Use YYYY-MM-DD");
                        break;
                    }

                    // Get car price
                    String priceQry = "SELECT car_price FROM car_table WHERE car_id = ? AND car_status = 'Available'";
                    List<Map<String, Object>> priceRes = db.fetchRecords(priceQry, carId);

                    if (priceRes.isEmpty()) {
                        System.out.println("❌ Car not available or invalid ID!");
                        break;
                    }

                    double pricePerDay = Double.parseDouble(priceRes.get(0).get("car_price").toString());
                    long days = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
                    double totalCost = pricePerDay * days;

                    // Create rental
                    String rentSql = "INSERT INTO rental_table (customer_id, car_id, start_date, end_date, total_cost, rental_status) " +
                                     "VALUES (?, ?, ?, ?, ?, 'Active')";
                    db.addRecord(rentSql, customerId, carId, startDate.toString(), endDate.toString(), totalCost);

                    // Update car status
                    String updateCar = "UPDATE car_table SET car_status = 'Rented' WHERE car_id = ?";
                    db.updateRecord(updateCar, carId);

                    System.out.println("✅ Car rented successfully!");
                    System.out.println("   Total Cost: $" + totalCost + " for " + days + " day(s)");
                    break;

                case 3:
                    System.out.println("=== MY RENTALS ===");
                    String rentalQry = "SELECT r.rental_id, r.car_id, c.car_model, c.car_type, " +
                                       "r.start_date, r.end_date, r.total_cost, r.rental_status " +
                                       "FROM rental_table r " +
                                       "JOIN car_table c ON r.car_id = c.car_id " +
                                       "WHERE r.customer_id = ? " +
                                       "ORDER BY r.start_date DESC";

                    String[] headers = {"Rental ID", "Car ID", "Model", "Type", "Start", "End", "Total Cost", "Status"};
                    String[] cols = {"rental_id", "car_id", "car_model", "car_type", "start_date", "end_date", "total_cost", "rental_status"};

                    db.viewRecords(rentalQry, headers, cols, customerId);  // ← FIXED: parameter passed!
                    break;

                case 4:
                    System.out.println("Logging out... Have a great day!");
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        } while (true);
    }
}