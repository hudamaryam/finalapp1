package restockalertsystem3;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {
    
    public boolean addSupplier(Supplier supplier) {
        String sql = "INSERT INTO suppliers (name, phone, email, address, reliability_rating, is_active, total_orders, orders_on_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                
                pstmt.setString(1, supplier.getName());
                pstmt.setString(2, supplier.getPhone());
                pstmt.setString(3, supplier.getEmail());
                pstmt.setString(4, supplier.getAddress());
                pstmt.setDouble(5, supplier.getReliabilityRating());
                pstmt.setBoolean(6, supplier.isActive());
                pstmt.setInt(7, supplier.getTotalOrdersPlaced());
                pstmt.setInt(8, supplier.getOrdersDeliveredOnTime());
                
                int rowsAffected = pstmt.executeUpdate();
                
                if (rowsAffected > 0) {
                    try (ResultSet rs = pstmt.getGeneratedKeys()) {
                        if (rs.next()) {
                            int dbId = rs.getInt(1);
                            supplier.setId(dbId);
                            
                            // Add specialties if any (loop skips if empty)
                            for (String specialty : supplier.getSpecialties()) {
                                addSupplierSpecialty(conn, dbId, specialty);
                            }
                            
                            conn.commit();
                            return true;
                        }
                    }
                }
                
                // If we reach here, rollback and return false
                conn.rollback();
                return false;
            }
            
        } catch (SQLException e) {
            System.err.println("--- SUPPLIER DAO INSERT FAILED ---");
            System.err.println("SQL Error Code: " + e.getErrorCode());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Database Error Message: " + e.getMessage());
            e.printStackTrace();
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            return false;
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }
    
    private void addSupplierSpecialty(Connection conn, int id, String specialty) throws SQLException {
        String sql = "INSERT INTO supplier_specialties (supplier_id, specialty) VALUES (?, ?)";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setString(2, specialty);
            pstmt.executeUpdate();
        }
    }
    
    // REPLACE the existing getAllSuppliers() method in SupplierDAO.java
    public List<Supplier> getAllSuppliers() {
        List<Supplier> suppliers = new ArrayList<>();
        String sql = "SELECT * FROM suppliers ORDER BY name";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                // FIX: Use the new constructor to fully hydrate the object
                Supplier supplier = new Supplier(
                    rs.getInt("id"), // New: Set the database ID
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("email"),
                    rs.getString("address"),
                    rs.getDouble("reliability_rating"), // New: Load rating
                    rs.getBoolean("is_active"),         // New: Load status
                    rs.getInt("total_orders"),          // New: Load total orders
                    rs.getInt("orders_on_time")         // New: Load on-time orders
                );
                
                // Load specialties (as this still requires a separate call)
                List<String> specialties = getSupplierSpecialties(supplier.getId()); 
                for (String specialty : specialties) {
                    supplier.addSpecialty(specialty);
                }
                
                suppliers.add(supplier);
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return suppliers;
    }
    
    private List<String> getSupplierSpecialties(int id) {
        List<String> specialties = new ArrayList<>();
        String sql = "SELECT specialty FROM supplier_specialties WHERE supplier_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                specialties.add(rs.getString("specialty"));
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return specialties;
    }
    
    public boolean updateSupplier(Supplier supplier) {
        String sql = "UPDATE suppliers SET name = ?, phone = ?, email = ?, address = ?, reliability_rating = ?, is_active = ?, total_orders = ?, orders_on_time = ? WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, supplier.getName());
            pstmt.setString(2, supplier.getPhone());
            pstmt.setString(3, supplier.getEmail());
            pstmt.setString(4, supplier.getAddress());
            pstmt.setDouble(5, supplier.getReliabilityRating());
            pstmt.setBoolean(6, supplier.isActive());
            pstmt.setInt(7, supplier.getTotalOrdersPlaced());
            pstmt.setInt(8, supplier.getOrdersDeliveredOnTime());
            pstmt.setInt(9, supplier.getId());
            
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
            
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
   public Supplier getSupplierByName(String name) {
        String sql = "SELECT * FROM suppliers WHERE name = ?";
       
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
           
            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();
           
            if (rs.next()) {
                Supplier supplier = new Supplier(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("email"),
                    rs.getString("address"),
                    rs.getDouble("reliability_rating"),
                    rs.getBoolean("is_active"),
                    rs.getInt("total_orders"),
                    rs.getInt("orders_on_time")
                );
                List<String> specialties = getSupplierSpecialties(supplier.getId());
                for (String specialty : specialties) {
                    supplier.addSpecialty(specialty);
                }
                return supplier;
            }
           
        } catch (SQLException e) {
            System.err.println("Error fetching supplier by name: " + e.getMessage());
            e.printStackTrace();
        }
       
        return null;
    }
}