package com.labsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


public class ResourceDAO {

    private final Connection connection;

    public ResourceDAO(Connection connection) {
        this.connection = connection;
    }

    public String getResourceStatus(String resourceId) throws SQLException {
        String sql = "SELECT status FROM lab_resources WHERE resource_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, resourceId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("status");
                }
            }
        }

        return null;
    }

    public java.util.List<java.util.Map<String, String>> getAllResources()
            throws SQLException {

        String sql =
                "SELECT resource_id, name, type, status, location " +
                "FROM lab_resources";

        java.util.List<java.util.Map<String, String>> resources =
                new java.util.ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                java.util.Map<String, String> resource =
                        new java.util.LinkedHashMap<>();

                resource.put("resourceId", rs.getString("resource_id"));
                resource.put("name", rs.getString("name"));
                resource.put("type", rs.getString("type"));
                resource.put("status", rs.getString("status"));
                resource.put("location", rs.getString("location"));

                resources.add(resource);
            }
        }

        return resources;
    }
}