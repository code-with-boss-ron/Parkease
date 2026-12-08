package UI;

import FileHandling.RecordSystem;
import MODELS.Car;
import MODELS.Motorcycle;
import MODELS.Truck;
import SYSTEM.ParkingSystem;

import java.util.Scanner;
import Calculations.AdditionClass;

// SCANNER (INPUT/OUTPUT HANDLING)
public class Main {
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);

        System.out.print("Enter your name: ");
        String ownerName = input.nextLine();

        System.out.print("Enter your car brand: ");
        String brand = input.nextLine();

        System.out.print("Enter vehicle type (Car / Motorcycle / Truck): ");
        String vehicleType = input.nextLine();

        System.out.print("Enter your plate number: ");
        String plateNum = input.nextLine();

        // SWITCH STATEMENT
        Car myCar;
        switch (vehicleType.trim().toLowerCase()) {
            case "motorcycle":
                myCar = new Motorcycle(brand);
                break;
            case "truck":
                myCar = new Truck(brand);
                break;
            default:
                myCar = new Car(brand, "Car");
                break;
        }

        // GETTER/SETTER
        vehicleType = myCar.getVehicleType();
        int rate = myCar.getRate();

        // TIME INPUT
        System.out.print("Enter the time you parked (24-hr, e.g. 12:00): ");
        String timeIn = input.nextLine();

        System.out.print("Enter the time you left (24-hr, e.g. 14:30): ");
        String timeOut = input.nextLine();

        int minutes = toMinutes(timeOut) - toMinutes(timeIn);
        if (minutes < 0) minutes += 24 * 60;          // handles parking past midnight
        int hours = (int) Math.ceil(minutes / 60.0);  // partial hours count as a full hour

        AdditionClass calc = new AdditionClass();
        int total = calc.GetTotalRate(rate, hours);

        // RECEIPT (built once, printed and saved)
        String receipt = buildReceipt(ownerName, plateNum, brand, vehicleType, timeIn, timeOut, minutes, hours, rate, total);
        System.out.println(receipt);

        // FILE HANDLING
        ParkingSystem.saveReceipt(receipt);
        // same record file the ParkEase screens read
        RecordSystem.saveRecord(ownerName, plateNum, brand, vehicleType, hours, total, timeIn, timeOut);

        System.out.print("\nView all saved records? (yes/no): ");
        String choice = input.nextLine();
        if (choice.trim().equalsIgnoreCase("yes")) {
            RecordSystem.showRecords();
        }

        input.close();
    }

    // Builds the receipt text so it can be printed AND saved identically
    public static String buildReceipt(String ownerName, String plateNum, String brand,
                                      String vehicleType, String timeIn, String timeOut,
                                      int minutes, int hours, int rate, int total) {
        StringBuilder sb = new StringBuilder();
        String line1 = "==========================================";
        String line2 = "------------------------------------------";

        sb.append("\n").append(line1).append("\n");
        sb.append("            RON PARKING COMPANY\n");
        sb.append("                 RECEIPT\n");
        sb.append(line1).append("\n");
        sb.append(String.format("%-20s %s%n", "Customer:", ownerName));
        sb.append(String.format("%-20s %s%n", "Plate Number:", plateNum));
        sb.append(String.format("%-20s %s%n", "Vehicle Brand:", brand));
        sb.append(String.format("%-20s %s%n", "Vehicle Type:", vehicleType));
        sb.append(line2).append("\n");
        sb.append(String.format("%-20s %s%n", "Time In:", timeIn));
        sb.append(String.format("%-20s %s%n", "Time Out:", timeOut));
        sb.append(String.format("%-20s %d min%n", "Duration:", minutes));
        sb.append(String.format("%-20s %d hr(s)%n", "Billed Hours:", hours));
        sb.append(line2).append("\n");
        sb.append(String.format("%-20s %d per hour%n", "Rate:", rate));
        sb.append(String.format("%-20s %d x %d%n", "Computation:", rate, hours));
        sb.append(line1).append("\n");
        sb.append(String.format("%-20s %d%n", "TOTAL PAYMENT:", total));
        sb.append(line1).append("\n");
        sb.append("     Thank you for parking with us!\n");
        return sb.toString();
    }

    // Converts "HH:MM" into total minutes
    public static int toMinutes(String time) {
        String[] parts = time.trim().split(":");
        int h = Integer.parseInt(parts[0]);
        int m = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        return h * 60 + m;
    }
}