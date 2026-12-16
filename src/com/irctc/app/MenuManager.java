package com.irctc.app;
public class MenuManager {
    public static void printWelcomeBanner() {
        System.out.println("==========================================================================");
        System.out.println("   IIII   RRRRR    CCCC   TTTTT   CCCC       IIII  RRRRR    CCCC   TTTTT  ");
        System.out.println("    II    R    R  C         T    C            II   R    R  C         T    ");
        System.out.println("    II    RRRRR   C         T    C            II   RRRRR   C         T    ");
        System.out.println("    II    R  R    C         T    C            II   R  R    C         T    ");
        System.out.println("   IIII   R   R    CCCC     T     CCCC       IIII  R   R    CCCC     T    ");
        System.out.println("==========================================================================");
        System.out.println("             IRCTC TATKAL RAILWAY RESERVATION SIMULATOR                   ");
        System.out.println("              Console Core Java Edition (Lectures 1 to 60)                ");
        System.out.println("==========================================================================");
    }
    public static void printMainMenu(String activeUser) {
        System.out.println("\n-------------------------- [ MAIN MENU ] ---------------------------------");
        System.out.println("Active Session: " + (activeUser != null ? "[" + activeUser + "]" : "[GUEST - Not Logged In]"));
        System.out.println(" 1. Register New Passenger");
        System.out.println(" 2. Login Passenger");
        System.out.println(" 3. Search Trains by Route & Fare");
        System.out.println(" 4. Check Train Seat Availability");
        System.out.println(" 5. Book Tatkal / General Ticket");
        System.out.println(" 6. View Ticket Using PNR");
        System.out.println(" 7. View Booking History");
        System.out.println(" 8. Cancel Ticket");
        System.out.println(" 9. View Waiting List");
        System.out.println("10. Admin Login & Operations");
        System.out.println("11. Run Concurrent Tatkal Booking Rush Simulation");
        System.out.println("12. File Import / Export & Ticket Backup (Receipts & CSV)");
        System.out.println("13. Exit System");
        System.out.println("--------------------------------------------------------------------------");
    }
    public static void printAdminMenu(String adminName) {
        System.out.println("\n-------------------------- [ ADMIN MENU ] --------------------------------");
        System.out.println("Logged in as Admin: [" + adminName + "]");
        System.out.println(" 1. Add New Train Service");
        System.out.println(" 2. View All Trains (Sorted)");
        System.out.println(" 3. Update Train Information");
        System.out.println(" 4. View All Booking Records");
        System.out.println(" 5. View Train Waiting List");
        System.out.println(" 6. View Visual Seat Availability Matrix");
        System.out.println(" 7. Purge Empty Waiting Lists (Housekeeping)");
        System.out.println(" 8. Exit Admin Menu (Return to Main Menu)");
        System.out.println("--------------------------------------------------------------------------");
    }
}