package com.labsystem.server;

import com.labsystem.model.LabResource;
import java.util.concurrent.ConcurrentHashMap;

public class ResourceRegistry {

    private static final ConcurrentHashMap<String, LabResource>
            resources = new ConcurrentHashMap<>();

    public static void addResource(LabResource resource) {
        resources.put(resource.getId(), resource);
    }

    public static LabResource getResource(String resourceId) {
        return resources.get(resourceId);
    }

    public static void removeResource(String resourceId) {
        resources.remove(resourceId);
    }
}
