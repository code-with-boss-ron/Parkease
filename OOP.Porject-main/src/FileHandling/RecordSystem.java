package FileHandling;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

public class RecordSystem {
    private static final String FILE_NAME = "parking_records.txt";

    public static void createFile() {
        File file = new File(FILE_NAME);
        try {
            if (file.createNewFile()) {
                System.out.println("Record file created: " + file.getName());
            }
        } catch (IOException e) {
            System.out.println("Could not create file: " + e.getMessage());
        }
    }

    public static void printReceipt(String ownerName, String plateNum, String brand,
                                    String vehicleType, String timeIn, String timeOut,
                                    int minutes, int hours, int rate, int total) {
        System.out.println("\n==========================================");
        System.out.println("            RON PARKING COMPANY");
        System.out.println("                 RECEIPT");
        System.out.println("==========================================");
        System.out.printf("%-20s %s%n", "Customer:", ownerName);
        System.out.printf("%-20s %s%n", "Plate Number:", plateNum);
        System.out.printf("%-20s %s%n", "Vehicle Brand:", brand);
        System.out.printf("%-20s %s%n", "Vehicle Type:", vehicleType);
        System.out.println("------------------------------------------");
        System.out.printf("%-20s %s%n", "Time In:", timeIn);
        System.out.printf("%-20s %s%n", "Time Out:", timeOut);
        System.out.printf("%-20s %d min%n", "Duration:", minutes);
        System.out.printf("%-20s %d hr(s)%n", "Billed Hours:", hours);
        System.out.println("------------------------------------------");
        System.out.printf("%-20s %d per hour%n", "Rate:", rate);
        System.out.printf("%-20s %d x %d%n", "Computation:", rate, hours);
        System.out.println("==========================================");
        System.out.printf("%-20s %d%n", "TOTAL PAYMENT:", total);
        System.out.println("==========================================");
        System.out.println("     Thank you for parking with us!");
    }

    public static void saveRecord(String owner, String plate, String brand,
    String vehicleType, int hours, int total) {
        createFile();
        try (FileWriter writer = new FileWriter(FILE_NAME, true)) { 
            writer.write(owner + "|" + plate + "|" + brand + "|"
                    + vehicleType + "|" + hours + "|" + total + "\n");
        } catch (IOException e) {
            System.out.println("Could not save record: " + e.getMessage());
        }
    }

    public static void showRecords() {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            System.out.println("No records yet.");
            return;
        }

        int earnings = 0;
        System.out.println("\n===== PARKING RECORDS =====");
        try (Scanner reader = new Scanner(file)) {
            while (reader.hasNextLine()) {
                String[] parts = reader.nextLine().split("\\|");
                if (parts.length == 6) {
                    System.out.println("Owner: " + parts[0]
                            + " | Plate: " + parts[1]
                            + " | " + parts[3] + " (" + parts[2] + ")"
                            + " | Hours: " + parts[4]
                            + " | Paid: " + parts[5]);
                    earnings += Integer.parseInt(parts[5]);
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read records: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("A record has an invalid payment value.");
        }
        System.out.println("Total earnings: " + earnings);
    }

    public static void deleteRecords() {
        File file = new File(FILE_NAME);
        if (file.delete()) {
            System.out.println("All records deleted.");
        } else {
            System.out.println("No record file to delete.");
        }
    }
    
        public static void saveRecord(String owner, String plate, String brand,
            String vehicleType, int hours, int total, String timeIn, String timeOut) {
        createFile();
        try (FileWriter writer = new FileWriter(FILE_NAME, true)) {
            writer.write(owner + "|" + plate + "|" + brand + "|" + vehicleType + "|"
                    + hours + "|" + total + "|" + timeIn + "|" + timeOut + "\n");
        } catch (IOException e) {
            System.out.println("Could not save record: " + e.getMessage());
        }
    }
        public static String[] getLastRecord(String plate) {
        File file = new File(FILE_NAME);
        if (!file.exists()) return null;
        String[] last = null;
        try (Scanner reader = new Scanner(file)) {
            while (reader.hasNextLine()) {
                String[] parts = reader.nextLine().split("\\|");
                if (parts.length >= 6 && parts[1].equalsIgnoreCase(plate)) last = parts;
            }
        } catch (IOException e) {
            return null;
        }
        return last;
    }
}