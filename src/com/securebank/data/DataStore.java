package com.securebank.data;

import com.securebank.model.Transaction;
import com.securebank.model.User;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DataStore implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final String DATA_FILE = "securebank_data.dat";

    private static DataStore instance;

    private Map<String, User> users;
    private List<Transaction> transactions;
    private List<String> securityLogs;

    private DataStore() {
        this.users = new LinkedHashMap<>();
        this.transactions = new ArrayList<>();
        this.securityLogs = new ArrayList<>();
    }

    public static synchronized DataStore getInstance() {
        if (instance == null) {
            DataStore loaded = loadFromDisk();
            if (loaded != null) {
                instance = loaded;
                if (instance.users == null) instance.users = new LinkedHashMap<>();
                if (instance.transactions == null) instance.transactions = new ArrayList<>();
                if (instance.securityLogs == null) instance.securityLogs = new ArrayList<>();
            } else {
                instance = new DataStore();
                instance.seedDefaultData();
                instance.saveToDisk();
            }
        }
        return instance;
    }

    public synchronized void saveToDisk() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(this);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static DataStore loadFromDisk() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            return null;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (DataStore) ois.readObject();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void seedDefaultData() {
        User s1 = new User("2026-0001", "scholar123", "Juan Dela Cruz", User.Role.SCHOLAR, true);
        s1.setLivingAllowance(8000.00);
        s1.setBookAllowance(5000.00);
        s1.setTuitionCoreFee(15000.00);
        s1.setTuitionMiscFee(5000.00);

        User s2 = new User("2026-0002", "scholar123", "Maria Clara Santos", User.Role.SCHOLAR, true);
        s2.setLivingAllowance(8000.00);
        s2.setBookAllowance(5000.00);
        s2.setTuitionCoreFee(15000.00);
        s2.setTuitionMiscFee(5000.00);

        User s3 = new User("2026-0003", "scholar123", "Pedro Penduko", User.Role.SCHOLAR, false);

        User finance = new User("FIN-01", "finance123", "Elena Reyes", User.Role.FINANCE_OFFICER, true);
        User coord = new User("SFAU-01", "coord123", "Dr. Ramon Mendoza", User.Role.SCHOLARSHIP_COORDINATOR, true);
        User admin = new User("ADMIN-01", "admin123", "System Administrator", User.Role.SYSTEM_ADMIN, true);

        users.put(s1.getUserId(), s1);
        users.put(s2.getUserId(), s2);
        users.put(s3.getUserId(), s3);
        users.put(finance.getUserId(), finance);
        users.put(coord.getUserId(), coord);
        users.put(admin.getUserId(), admin);

        String nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        transactions.add(new Transaction(
                "TXN-1001", "2026-0001", "DISBURSEMENT", "Living Allowance",
                "AY 2026-2027", nowStr, 8000.00, "Initial monthly stipend release"
        ));
        transactions.add(new Transaction(
                "TXN-1002", "2026-0001", "DISBURSEMENT", "Book Allowance",
                "AY 2026-2027", nowStr, 5000.00, "Semestral book allowance"
        ));
        transactions.add(new Transaction(
                "TXN-1003", "2026-0001", "DISBURSEMENT", "Tuition",
                "AY 2026-2027", nowStr, 20000.00, "Tuition allocation (Core + Misc)"
        ));

        logSecurityWithoutSave("SYSTEM", "Offline SecureBank database initialized.");
    }

    private void logSecurityWithoutSave(String actor, String message) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        securityLogs.add(0, "[" + ts + "] [" + actor + "] " + message);
    }

    public void logSecurity(String actor, String message) {
        logSecurityWithoutSave(actor, message);
        saveToDisk();
    }

    public Map<String, User> getUsers() {
        return users;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public List<String> getSecurityLogs() {
        return securityLogs;
    }
}
